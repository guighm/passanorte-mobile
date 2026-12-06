package br.edu.uea.passanorte.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.edu.uea.passanorte.PassaNorteApplication
import br.edu.uea.passanorte.data.BalanceResponse
import br.edu.uea.passanorte.data.CategoryOut
import br.edu.uea.passanorte.data.EventOut
import br.edu.uea.passanorte.data.TouristSpot
import br.edu.uea.passanorte.ui.ApiError
import br.edu.uea.passanorte.ui.apiCall
import br.edu.uea.passanorte.ui.location.GpsLocator
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = false,
    val errorMessage: String? = null,
    val loadingSpots: Boolean = true,
    val spots: List<TouristSpot> = emptyList(),
    val categories: List<CategoryOut> = emptyList(),
    val events: List<EventOut> = emptyList(),
    val balance: BalanceResponse? = null,
    val stampCount: Int = 0,
    val routesCompleted: Int = 0,
    val query: String = "",
    val selectedCategoryId: String? = null,
    val distances: Map<String, String> = emptyMap(),
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as PassaNorteApplication).container

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state

    private var spotsJob: Job? = null

    fun refresh() {
        reloadSpots()
        if (_state.value.loading) return
        _state.value = _state.value.copy(loading = true, errorMessage = null)
        viewModelScope.launch {
            val categories = apiCall { container.catalogApi.categories() }
            val events = apiCall { container.catalogApi.events() }
            val balance = apiCall { container.benefitsApi.balance() }
            val visits = apiCall { container.gamificationApi.visits() }
            val enrollments = apiCall { container.gamificationApi.enrollments() }
            _state.value = _state.value.copy(
                loading = false,
                categories = categories.getOrNull()?.items ?: _state.value.categories,
                events = events.getOrNull()?.items ?: _state.value.events,
                balance = balance.getOrNull() ?: _state.value.balance,
                stampCount = visits.getOrNull()?.items?.size ?: _state.value.stampCount,
                routesCompleted = enrollments.getOrNull()?.items?.count { it.status == "completed" }
                    ?: _state.value.routesCompleted,
            )
        }
    }

    private fun formatDistance(distance: Double): String = when {
        distance >= 1000.0 -> "A %.1f km".format(distance / 1000)
        else -> "A ${distance.toInt()} m"
    }

    private fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    fun onQueryChange(value: String) {
        _state.value = _state.value.copy(query = value)
        reloadSpots(debounce = true)
    }

    fun onSelectCategory(categoryId: String?) {
        _state.value = _state.value.copy(selectedCategoryId = categoryId)
        reloadSpots()
    }

    fun reloadSpots(debounce: Boolean = false) {
        spotsJob?.cancel()
        _state.value = _state.value.copy(loadingSpots = true, errorMessage = null)
        spotsJob = viewModelScope.launch {
            if (debounce) delay(300)
            val s = _state.value
            val position = apiCall {
                withTimeoutOrNull(2_000) { GpsLocator.current(getApplication()) }
            }.getOrNull()
            val result = apiCall {
                container.catalogApi.spots(
                    query = s.query.trim().takeIf { it.isNotEmpty() },
                    categoryId = s.selectedCategoryId,
                    lat = position?.latitude,
                    lng = position?.longitude,
                )
            }
            val spots = result.getOrNull()?.items
            val distances = if (spots != null && position != null) {
                spots.associate { spot ->
                    spot.id to formatDistance(haversine(position.latitude, position.longitude, spot.latitude, spot.longitude))
                }
            } else {
                emptyMap()
            }
            _state.value = _state.value.copy(
                loadingSpots = false,
                spots = spots.orEmpty(),
                distances = distances,
                errorMessage = errorText(result),
            )
        }
    }

    fun refreshSession() {
        viewModelScope.launch {
            apiCall { container.authApi.me() }
        }
    }

    private fun errorText(result: Result<*>): String? =
        result.exceptionOrNull()?.let { (it as? ApiError)?.message }
}
