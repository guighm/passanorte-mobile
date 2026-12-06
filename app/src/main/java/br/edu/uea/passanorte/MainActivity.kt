package br.edu.uea.passanorte

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import br.edu.uea.passanorte.ui.apiCall
import br.edu.uea.passanorte.data.PushCoordinator
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.edu.uea.passanorte.ui.screens.CadastroScreen
import br.edu.uea.passanorte.ui.screens.CheckinScreen
import br.edu.uea.passanorte.ui.screens.ConclusaoRotaScreen
import br.edu.uea.passanorte.ui.screens.CouponsScreen
import br.edu.uea.passanorte.ui.screens.DetalhePontoScreen
import br.edu.uea.passanorte.ui.screens.GuiaIaScreen
import br.edu.uea.passanorte.ui.screens.HomeScreen
import br.edu.uea.passanorte.ui.screens.LoginScreen
import br.edu.uea.passanorte.ui.screens.MinhasRotasScreen
import br.edu.uea.passanorte.ui.screens.PerfilScreen
import br.edu.uea.passanorte.ui.screens.NotificationsScreen
import br.edu.uea.passanorte.ui.theme.PassaNorteTheme

object Routes {
    const val LOGIN = "login"
    const val CADASTRO = "cadastro"
    const val HOME = "home"
    const val DETALHE = "detalhe/{spotId}"
    const val MINHAS_ROTAS = "minhas_rotas"
    const val GUIA_IA = "guia_ia"
    const val PERFIL = "perfil"
    const val CUPONS = "cupons"
    const val NOTIFICATIONS = "notifications"
    const val NOTIFICATION_OPEN = "notifications/open/{notificationId}"
    fun notification(id: String) = "notifications/open/${Uri.encode(id)}"
    const val CONCLUSAO_ROTA = "conclusao_rota/{routeId}"
    const val CHECKIN = "checkin/{spotId}"

    const val ARG_SPOT_ID = "spotId"
    const val ARG_ROUTE_ID = "routeId"

    fun detalhe(spotId: String) = "detalhe/$spotId"
    fun checkin(spotId: String) = "checkin/$spotId"
    fun conclusao(routeId: String) = "conclusao_rota/$routeId"
}

class MainActivity : ComponentActivity() {
    private var pushIntent by mutableStateOf<Intent?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pushIntent = intent.takeIf { it.action == PushCoordinator.OPEN }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pushIntent = intent.takeIf { it.action == PushCoordinator.OPEN }
        enableEdgeToEdge()
        setContent {
            PassaNorteTheme {
                PassaNorteApp(pushIntent) {
                    pushIntent = null
                    setIntent(Intent(this, MainActivity::class.java))
                }
            }
        }
    }
}

@Composable
fun PassaNorteApp(pushIntent: Intent? = null, onPushHandled: () -> Unit = {}) {
    val container = (LocalContext.current.applicationContext as PassaNorteApplication).container
    val sessionId by container.tokenStore.sessionIds.collectAsStateWithLifecycle(initialValue = "")
    if (sessionId == "") return

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(sessionId, lifecycle) {
        if (sessionId != null) lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var userId: String? = null
            while (isActive) {
                val account = userId ?: apiCall { container.authApi.me().id }.getOrNull()
                if (account != null) {
                    userId = account
                    for (id in container.pendingRewards.ids(account)) {
                        apiCall {
                            val operation = container.gamificationApi.rewardOperation(id)
                            if (operation.rewardStatus == "confirmed") {
                                container.pendingRewards.record(account, id, operation.rewardStatus)
                            }
                        }
                    }
                }
                delay(5_000)
            }
        }
    }

    LaunchedEffect(sessionId, lifecycle) {
        if (sessionId != null && container.push.enabled) lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                container.push.sync()
                delay(30_000)
            }
        }
    }

    key(sessionId) {
        val nav = rememberNavController()
        LaunchedEffect(pushIntent) {
            val intent = pushIntent ?: return@LaunchedEffect
            val id = intent.data?.lastPathSegment
            if (sessionId != null && sessionId == intent.getStringExtra(PushCoordinator.SESSION) &&
                id != null && id.length in 1..64) {
                nav.navigate(Routes.notification(id)) { launchSingleTop = true }
            }
            onPushHandled()
        }
        PassaNorteNavigation(
            navController = nav,
            destination = if (sessionId == null) Routes.LOGIN else Routes.HOME,
        )
    }
}

@Composable
private fun PassaNorteNavigation(navController: NavHostController, destination: String) {
    NavHost(
        navController = navController,
        startDestination = destination
    ) {
        composable(Routes.LOGIN) { LoginScreen(navController) }
        composable(Routes.CADASTRO) { CadastroScreen(navController) }
        composable(Routes.HOME) { HomeScreen(navController) }
        composable(
            Routes.DETALHE,
            arguments = listOf(navArgument(Routes.ARG_SPOT_ID) { type = NavType.StringType }),
        ) { entry -> DetalhePontoScreen(navController, entry.arguments?.getString(Routes.ARG_SPOT_ID)) }
        composable(Routes.MINHAS_ROTAS) { MinhasRotasScreen(navController) }
        composable(Routes.GUIA_IA) { GuiaIaScreen(navController) }
        composable(Routes.CUPONS) { CouponsScreen(navController) }
        composable(Routes.NOTIFICATIONS) { NotificationsScreen(navController, null) }
        composable(
            Routes.NOTIFICATION_OPEN,
            arguments = listOf(navArgument("notificationId") { type = NavType.StringType }),
        ) { entry -> NotificationsScreen(navController, entry.arguments?.getString("notificationId")) }
        composable(Routes.PERFIL) { PerfilScreen(navController) }
        composable(
            Routes.CONCLUSAO_ROTA,
            arguments = listOf(navArgument(Routes.ARG_ROUTE_ID) { type = NavType.StringType }),
        ) { entry -> ConclusaoRotaScreen(navController, entry.arguments?.getString(Routes.ARG_ROUTE_ID)) }
        composable(
            Routes.CHECKIN,
            arguments = listOf(navArgument(Routes.ARG_SPOT_ID) { type = NavType.StringType }),
        ) { entry -> CheckinScreen(navController, entry.arguments?.getString(Routes.ARG_SPOT_ID)) }
    }
}
