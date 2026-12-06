package br.edu.uea.passanorte.ui.viewmodels

import br.edu.uea.passanorte.R
import br.edu.uea.passanorte.AppLanguage
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.edu.uea.passanorte.PassaNorteApplication
import br.edu.uea.passanorte.data.Enrollment
import br.edu.uea.passanorte.data.RouteOut
import br.edu.uea.passanorte.ui.ApiError
import br.edu.uea.passanorte.ui.apiCall
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class RouteStage(val spotId: String, val name: String, val visited: Boolean)

data class ConclusaoUiState(
    val loading: Boolean = false,
    val errorMessage: String? = null,
    val route: RouteOut? = null,
    val enrollment: Enrollment? = null,
    val stages: List<RouteStage> = emptyList(),
    val rewardName: String? = null,
    val guaranasGained: Int = 0,
    val balance: Long = 0,
)

/**
 * Resumo da rota concluída. O voucher/cupom (PN-XXXX) ainda não existe no backend —
 * o que existe hoje é o crédito de guaranás (reward_amount da rota) e o
 * status completed da inscrição. Estatísticas turísticas de `/insights` são
 * administrativas e não entram aqui.
 */
class ConclusaoViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as PassaNorteApplication).container

    private val _state = MutableStateFlow(ConclusaoUiState())
    val state: StateFlow<ConclusaoUiState> = _state

    fun load(routeId: String) {
        _state.value = _state.value.copy(loading = true, errorMessage = null)
        viewModelScope.launch {
            val routeR = apiCall { container.catalogApi.route(routeId) }
            val enrollmentR = apiCall { container.gamificationApi.enrollment(routeId) }
            val balanceR = apiCall { container.benefitsApi.balance() }
            val route = routeR.getOrNull()
            val enrollment = enrollmentR.getOrNull()
            var stages: List<RouteStage> = emptyList()
            if (route != null) {
                // Nomes dos pontos: um GET por spot (lista pequena, caminho simples).
                stages = route.points.map { spotId ->
                    val spot = apiCall { container.catalogApi.spot(spotId) }.getOrNull()
                    RouteStage(
                        spotId = spotId,
                        name = spot?.name ?: AppLanguage.text(R.string.ui_ponto, spotId.take(6)),
                        visited = enrollment?.visited?.contains(spotId) == true,
                    )
                }
            }
            _state.value = _state.value.copy(
                loading = false,
                route = route,
                enrollment = enrollment,
                stages = stages,
                rewardName = route?.let { AppLanguage.text(R.string.ui_recompensa_da_rota, it.name) },
                guaranasGained = route?.rewardAmount ?: 0,
                balance = balanceR.getOrNull()?.balance ?: _state.value.balance,
                errorMessage = errorText(routeR) ?: errorText(enrollmentR),
            )
        }
    }

    private fun errorText(result: Result<*>): String? =
        result.exceptionOrNull()?.let { (it as? ApiError)?.message }
}
