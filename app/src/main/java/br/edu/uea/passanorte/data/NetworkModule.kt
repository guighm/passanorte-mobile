package br.edu.uea.passanorte.data

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/** Erro de API normalizado para a UI. */
class ApiError(
    val code: String,
    override val message: String,
    val httpStatus: Int,
    val invalidFields: List<String> = emptyList(),
) : Exception(message) {
    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /**
         * Converte falha HTTP no envelope do backend:
         * - app:      {"error":{"code","message","details"}}
         * - gateway:  {"message":"Unauthorized"} (Kong sem JWT válido)
         */
        fun from(e: HttpException): ApiError {
            val bodyText = e.response()?.errorBody()?.string()
            val parsed = parse(bodyText)
            val code = parsed?.error?.code ?: parsed?.message?.let { "unauthorized" }
            val message = parsed?.error?.message ?: parsed?.message
            return ApiError(
                code = code ?: if (e.code() == 401) "unauthorized" else "internal_error",
                message = message ?: when (e.code()) {
                    401 -> "Credenciais inválidas ou sessão expirada."
                    403 -> "Você não tem permissão para isso."
                    404 -> "Recurso não encontrado."
                    409 -> when (code) {
                        "already_enrolled" -> "Você já está inscrito nesta rota."
                        "duplicate_identity" -> "E-mail ou documento já cadastrado."
                        else -> "Conflito com o estado atual."
                    }
                    429 -> "Muitas requisições. Aguarde alguns segundos."
                    in 500..599 -> "Serviço indisponível. Tente novamente."
                    else -> "Falha na requisição (${e.code()})."
                },
                httpStatus = e.code(),
                invalidFields = (parsed?.error?.details?.get("fields") as? JsonArray).orEmpty().mapNotNull {
                    val path = (it as? JsonObject)?.get("loc") as? JsonArray
                    (path?.lastOrNull { part -> part is JsonPrimitive && part.isString } as? JsonPrimitive)?.contentOrNull
                },
            )
        }

        fun from(@Suppress("UNUSED_PARAMETER") e: Throwable? = null): ApiError =
            ApiError("network", "Sem conexão com o servidor. Verifique sua internet.", 0)

        private fun parse(body: String?): AppErrorEnvelope? =
            body?.let { runCatching { json.decodeFromString(AppErrorEnvelope.serializer(), it) }.getOrNull() }

    }
}

object NetworkModule {

    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
        // backend FastAPI usa snake_case em todos os contratos turista
        namingStrategy = kotlinx.serialization.json.JsonNamingStrategy.SnakeCase
    }

    /** Cliente puro para login/refresh — nunca passa pelo interceptor de sessão. */
    fun bareClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS) // POST /conversations/{id}/messages roda RAG + LLM
        .build()

    fun retrofit(baseUrl: String, client: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
}

/**
 * Anexa o access token e, em 401, faz um único refresh com serialização
 * (o backend revoga a família de tokens se o refresh for reutilizado,
 * então renovações concorrentes devem acontecer uma por vez).
 */
class SessionInterceptor(private val container: AppContainer) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val original = runBlocking { container.tokenStore.load() }
        val token = original.accessToken ?: return verifySession(chain.proceed(request), original)

        val authenticated = request.newBuilder().header("Authorization", "Bearer $token").build()
        val response = chain.proceed(authenticated)
        if (response.code != 401) return verifySession(response, original)

        val renewed = try {
            runBlocking {
                container.sessionMutex.withLock {
                    val current = container.tokenStore.load()
                    when {
                        current.id != original.id -> null
                        current.accessToken != token -> current.accessToken
                        else -> refresh(current)
                    }
                }
            }
        } catch (e: Exception) {
            response.close()
            if (e is IOException) throw e
            throw IOException("Falha ao renovar a sessão.", e)
        }

        if (renewed == null) return verifySession(response, original)
        response.close()
        val retry = authenticated.newBuilder().header("Authorization", "Bearer $renewed").build()
        return verifySession(chain.proceed(retry), original)
    }

    private fun verifySession(response: Response, original: TokenStore.Session): Response {
        if (runBlocking { container.tokenStore.load().id } == original.id) return response
        response.close()
        throw IOException("A sessão mudou durante a requisição.")
    }

    private suspend fun refresh(current: TokenStore.Session): String? {
        val token = current.refreshToken ?: return null
        return try {
            val renewed = container.publicAuthApi.refresh(RefreshRequest(token))
            renewed.accessToken.takeIf { container.tokenStore.rotate(current, renewed) }
        } catch (e: HttpException) {
            if (e.code() == 401 || e.code() == 403) {
                container.tokenStore.clear(current)
                null
            } else {
                throw IOException("Servidor indisponível para renovar a sessão.", e)
            }
        }
    }
}
