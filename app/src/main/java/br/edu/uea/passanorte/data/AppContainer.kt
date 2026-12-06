package br.edu.uea.passanorte.data

import android.content.Context
import br.edu.uea.passanorte.BuildConfig

/**
 * Contexto de rede da aplicação (sem DI externa).
 * O Retrofit base aponta para a edge Kong: BuildConfig.API_BASE_URL.
 */
class AppContainer(context: Context) {

    val baseUrl: String = BuildConfig.API_BASE_URL.trimEnd('/') + "/"

    internal val couponAttempts = CouponAttempts(context.applicationContext)

    internal val pendingRewards = PendingRewards(context.applicationContext)

    internal val push by lazy { PushCoordinator(context.applicationContext, this) }

    val tokenStore: TokenStore = TokenStore(context.applicationContext)

    internal val publicAuthApi: AuthApi by lazy {
        val client = NetworkModule.bareClient().newBuilder().retryOnConnectionFailure(false).build()
        NetworkModule.retrofit(baseUrl, client).create(AuthApi::class.java)
    }
    internal val sessionMutex = kotlinx.coroutines.sync.Mutex()

    private val sessionClient: okhttp3.OkHttpClient by lazy {
        NetworkModule.bareClient().newBuilder()
            .addInterceptor(SessionInterceptor(this))
            .build()
    }

    val sessionRetrofit: retrofit2.Retrofit by lazy {
        NetworkModule.retrofit(baseUrl, sessionClient)
    }

    val authApi: AuthApi by lazy { sessionRetrofit.create(AuthApi::class.java) }
    val catalogApi: CatalogApi by lazy { sessionRetrofit.create(CatalogApi::class.java) }
    val gamificationApi: GamificationApi by lazy { sessionRetrofit.create(GamificationApi::class.java) }
    val benefitsApi: BenefitsApi by lazy { sessionRetrofit.create(BenefitsApi::class.java) }
    val chatApi: ChatApi by lazy { sessionRetrofit.create(ChatApi::class.java) }
    val notificationsApi: NotificationsApi by lazy { sessionRetrofit.create(NotificationsApi::class.java) }
}
