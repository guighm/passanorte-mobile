package br.edu.uea.passanorte.data

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.serialization.json.Json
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
            val (code, message) = parse(bodyText)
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
            )
        }

        fun from(@Suppress("UNUSED_PARAMETER") e: Throwable? = null): ApiError =
            ApiError("network", "Sem conexão com o servidor. Verifique sua internet.", 0)

        private fun parse(body: String?): Pair<String?, String?> {
            if (body.isNullOrBlank()) return null to null
            return try {
                val parsed = json.decodeFromString(AppErrorEnvelope.serializer(), body)
                val err = parsed.error
                val gatewayMessage = parsed.message
                when {
                    err != null -> err.code to err.message
                    gatewayMessage != null -> "unauthorized" to gatewayMessage
                    else -> null to null
                }
            } catch (_: Exception) {
                null to null
            }
        }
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

    private val refreshMutex = Mutex()

    override fun intercept(chain: Interceptor.Chain): Response {
        var request = chain.request()

        val staleRequest = request.header("X-Stale-Token") != null
        if (staleRequest) {
            // Chamadas de refresh/login nunca devem levar o bearer antigo.
            request = request.newBuilder().removeHeader("X-Stale-Token").build()
            return chain.proceed(request)
        }

        val token = runBlocking { container.tokenStore.load().accessToken }
        if (token != null) {
            request = request.newBuilder().header("Authorization", "Bearer $token").build()
        }

        val response = chain.proceed(request)
        if (response.code != 401 || token == null) return response

        response.close()

        val newToken = runBlocking {
            refreshMutex.lock()
            try {
                // Outra coroutine pode já ter renovado enquanto esperava a mutex.
                val current = container.tokenStore.load()
                if (current.accessToken != null && current.accessToken != token) {
                    current.accessToken
                } else {
                    doRefresh(current.refreshToken)
                }
            } finally {
                refreshMutex.unlock()
            }
        }

        if (newToken == null) {
            throw HttpException(retrofit2.Response.error<Unit>(401, okhttp3.ResponseBody.create(null, "")))
        }

        val retry = request.newBuilder().header("Authorization", "Bearer $newToken").build()
        return chain.proceed(retry)
    }

    /** Chamada dentro da mutex. Retorna o novo access token ou null (sessão limpa). */
    private fun doRefresh(refreshToken: String?): String? {
        val rt = refreshToken ?: return null
        return try {
            val api = NetworkModule.retrofit(
                container.baseUrl, NetworkModule.bareClient(),
            ).create(AuthApi::class.java)
            val refreshed = runBlocking { api.refresh(RefreshRequest(refreshToken)) }
            runBlocking { container.tokenStore.save(refreshed) }
            refreshed.accessToken
        } catch (_: Exception) {
            // refresh inválido (p. ex. família revogada por replay): derruba a sessão
            runBlocking { container.tokenStore.clear() }
            null
        }
    }
}
