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
        get() = route?.points?.size ?: (enrollment?.visited?.size ?: 0) + (enrollment?.pending?.size ?: 0)
    val visitedCount: Int
        get() = route?.let { route ->
            enrollment?.visited?.count { visited -> visited in route.points } ?: 0
        } ?: (enrollment?.visited?.size ?: 0)
    val isEnrolled: Boolean
        get() = enrollment != null && enrollment.status == "in_progress"
    val completed: Boolean
        get() = enrollment?.status == "completed" || (totalPoints > 0 && visitedCount >= totalPoints && isEnrolled)
}

data class RoutesUiState(
    val loading: Boolean = false,
    val errorMessage: String? = null,
    val routes: List<RouteWithProgress> = emptyList(),
    val savedPoints: List<SavedRoutePoint> = emptyList(),
    val validatedSpotIds: Set<String>? = null,
    val balance: Long = 0,
)

class RoutesViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as PassaNorteApplication).container

    private val _state = MutableStateFlow(RoutesUiState())
    val state: StateFlow<RoutesUiState> = _state

    fun refresh() {
        if (_state.value.loading) return
        _state.value = _state.value.copy(loading = true, errorMessage = null)
        viewModelScope.launch {
            val savedPoints = apiCall {
                val userId = container.authApi.me().id
                withContext(Dispatchers.IO) { SavedRoutePoints(getApplication()).list(userId) }
            }
            val validated = if (savedPoints.getOrNull().orEmpty().isNotEmpty()) {
                apiCall { container.gamificationApi.visits() }.getOrNull()?.items
                    ?.filter { it.status == "validated" }
                    ?.mapNotNull { it.touristSpotId }
                    ?.toSet()
            } else {
                emptySet()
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
                routes = merged,
                savedPoints = savedPoints.getOrNull().orEmpty(),
                validatedSpotIds = validated,
                balance = balanceR.getOrNull()?.balance ?: _state.value.balance,
                errorMessage = errorText(savedPoints) ?: errorText(routesR) ?: errorText(enrollmentsR),
            )
        }
    }

    fun enroll(routeId: String) {
        viewModelScope.launch {
            apiCall { container.gamificationApi.enroll(routeId) }
                .onSuccess { refresh() }
                .onFailure { e ->
                    _state.value = _state.value.copy(errorMessage = (e as? ApiError)?.message)
                }
        }
    }

    private fun errorText(result: Result<*>): String? =
        result.exceptionOrNull()?.let { (it as? ApiError)?.message }
}
