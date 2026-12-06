package br.edu.uea.passanorte.ui.viewmodels

import br.edu.uea.passanorte.data.SavedRoutePoint
import br.edu.uea.passanorte.data.SavedRoutePoints
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.edu.uea.passanorte.PassaNorteApplication
import br.edu.uea.passanorte.data.Enrollment
import br.edu.uea.passanorte.data.RouteOut
import br.edu.uea.passanorte.data.VisitResult
import br.edu.uea.passanorte.ui.ApiError
import br.edu.uea.passanorte.ui.apiCall
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Rota + inscrição correspondente (null quando o turista não está inscrito). */
data class RouteWithProgress(
    val route: RouteOut?,
    val enrollment: Enrollment?,
) {
    val totalPoints: Int
        get() = enrollment?.let { it.visited.size + it.pending.size } ?: route?.points?.size ?: 0
    val visitedCount: Int
        get() = enrollment?.visited?.size ?: 0
    val completed: Boolean
        get() = enrollment?.status == "completed"
}

data class RoutesUiState(
    val loading: Boolean = false,
    val errorMessage: String? = null,
    val routes: List<RouteWithProgress> = emptyList(),
    val savedPoints: List<SavedRoutePoint> = emptyList(),
    val validatedSpotIds: Set<String>? = null,
    val balance: Long? = null,
    val history: List<VisitResult> = emptyList(),
    val spotNames: Map<String, String> = emptyMap(),
    val pendingRewards: List<String> = emptyList(),
    val working: Boolean = false,
    val feedback: String? = null,
)

class RoutesViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as PassaNorteApplication).container

    val rewardRevision = container.pendingRewards.revision

    private val _state = MutableStateFlow(RoutesUiState())
    val state: StateFlow<RoutesUiState> = _state

    private var loadedRevision: Long? = null

    fun refreshForRevision(revision: Long) {
        if (loadedRevision != revision) refresh()
    }

    fun refresh() {
        if (_state.value.loading) return
        loadedRevision = rewardRevision.value
        _state.value = _state.value.copy(loading = true, errorMessage = null)
        viewModelScope.launch {
            val account = apiCall { container.authApi.me().id }
            val savedPoints = account.map { userId ->
                withContext(Dispatchers.IO) { SavedRoutePoints(getApplication()).list(userId) }
            }
            val pending = account.getOrNull()?.let { container.pendingRewards.ids(it) }.orEmpty()
            val visits = apiCall { container.gamificationApi.visits().items }
            val history = visits.getOrNull().orEmpty()
            val names = if (history.isEmpty()) emptyMap() else {
                apiCall { container.catalogApi.spots().items.associate { it.id to it.name } }
                    .getOrNull().orEmpty()
            }
            val routesR = apiCall { container.catalogApi.routes() }
            val enrollmentsR = apiCall { container.gamificationApi.enrollments() }
            val balanceR = apiCall { container.benefitsApi.balance() }
            val routes = routesR.getOrNull()?.items ?: emptyList()
            val enrollments = enrollmentsR.getOrNull()?.items ?: emptyList()
            val byRoute = enrollments.associateBy { it.routeId }
            val merged =
                routes.map { route -> RouteWithProgress(route, byRoute[route.id]) } +
                enrollments.filter { enr -> routes.none { r -> r.id == enr.routeId } }
                    .map { RouteWithProgress(null, it) }
            _state.value = _state.value.copy(
                loading = false,
                routes = if (enrollmentsR.isSuccess) merged else _state.value.routes,
                savedPoints = savedPoints.getOrNull().orEmpty(),
                validatedSpotIds = visits.getOrNull()?.mapNotNull { it.touristSpotId }?.toSet(),
                history = visits.getOrNull() ?: _state.value.history,
                spotNames = names,
                pendingRewards = pending,
                balance = balanceR.getOrNull()?.balance ?: _state.value.balance,
                errorMessage = errorText(savedPoints) ?: errorText(routesR) ?: errorText(enrollmentsR) ?: errorText(visits) ?: errorText(balanceR),
            )
        }
    }

    fun enroll(routeId: String) = mutate { userId ->
        val enrollment = container.gamificationApi.enroll(routeId)
        container.pendingRewards.record(userId, enrollment.operationId, enrollment.rewardStatus)
        when {
            enrollment.rewardStatus == "pending" -> "Rota concluída. Crédito pendente."
            enrollment.status == "completed" -> "Rota concluída com as visitas já registradas."
            else -> "Inscrição realizada."
        }
    }

    fun withdraw(routeId: String) = mutate {
        container.gamificationApi.withdraw(routeId)
        "Inscrição encerrada. Suas visitas seguem no histórico."
    }

    fun retryReward(operationId: String) = mutate { userId ->
        val operation = container.gamificationApi.retryReward(operationId)
        container.pendingRewards.record(userId, operationId, operation.rewardStatus)
        if (operation.rewardStatus == "confirmed") "Crédito confirmado." else "Crédito ainda pendente."
    }

    private fun mutate(action: suspend (String) -> String) {
        if (_state.value.loading || _state.value.working) return
        _state.value = _state.value.copy(working = true, feedback = null, errorMessage = null)
        viewModelScope.launch {
            val result = apiCall { action(container.authApi.me().id) }
            _state.value = _state.value.copy(
                working = false,
                feedback = result.getOrNull() ?: errorText(result),
            )
            refresh()
        }
    }

    private fun errorText(result: Result<*>): String? =
        result.exceptionOrNull()?.let { (it as? ApiError)?.message }
}
