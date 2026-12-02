package br.edu.uea.passanorte

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.edu.uea.passanorte.ui.screens.CadastroScreen
import br.edu.uea.passanorte.ui.screens.CheckinScreen
import br.edu.uea.passanorte.ui.screens.ConclusaoRotaScreen
import br.edu.uea.passanorte.ui.screens.DetalhePontoScreen
import br.edu.uea.passanorte.ui.screens.GuiaIaScreen
import br.edu.uea.passanorte.ui.screens.HomeScreen
import br.edu.uea.passanorte.ui.screens.LoginScreen
import br.edu.uea.passanorte.ui.screens.MinhasRotasScreen
import br.edu.uea.passanorte.ui.screens.PerfilScreen
import br.edu.uea.passanorte.ui.theme.PassaNorteTheme

object Routes {
    const val LOGIN = "login"
    const val CADASTRO = "cadastro"
    const val HOME = "home"
    const val DETALHE = "detalhe/{spotId}"
    const val MINHAS_ROTAS = "minhas_rotas"
    const val GUIA_IA = "guia_ia"
    const val PERFIL = "perfil"
    const val CONCLUSAO_ROTA = "conclusao_rota/{routeId}"
    const val CHECKIN = "checkin/{spotId}"

    const val ARG_SPOT_ID = "spotId"
    const val ARG_ROUTE_ID = "routeId"

    fun detalhe(spotId: String) = "detalhe/$spotId"
    fun checkin(spotId: String) = "checkin/$spotId"
    fun conclusao(routeId: String) = "conclusao_rota/$routeId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PassaNorteTheme {
                PassaNorteApp()
            }
        }
    }
}

@Composable
fun PassaNorteApp(navController: NavHostController = rememberNavController()) {
    // Sessão persistida (JWT no DataStore): abre direto na Home se válido.
    val container = (navController.context.applicationContext as PassaNorteApplication).container
    var startDestination by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val loggedIn = container.tokenStore.loggedIn()
        if (loggedIn) {
            // valida silenciosamente (refresh acontece no interceptor em 401)
            container.authApi.me()
        }
        startDestination = if (container.tokenStore.loggedIn()) Routes.HOME else Routes.LOGIN
    }

    val dest = startDestination
    if (dest == null) return // splash mínimo enquanto restaura a sessão

    NavHost(
        navController = navController,
        startDestination = dest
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
