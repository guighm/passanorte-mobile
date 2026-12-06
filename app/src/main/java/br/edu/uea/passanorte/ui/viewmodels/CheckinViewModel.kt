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
import br.edu.uea.passanorte.data.NetworkModule
import br.edu.uea.passanorte.data.TouristSpotDetail
import br.edu.uea.passanorte.data.VisitCreate
import br.edu.uea.passanorte.data.VisitResult
import br.edu.uea.passanorte.ui.ApiError
import br.edu.uea.passanorte.ui.apiCall
import br.edu.uea.passanorte.ui.location.FixedPosition
import br.edu.uea.passanorte.ui.location.GpsLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class CheckinUiState(
    val loading: Boolean = false,
    val submitting: Boolean = false,
    val savingPoint: Boolean = false,
    val errorMessage: String? = null,
    val spot: TouristSpotDetail? = null,
    val position: FixedPosition? = null,
    val distanceM: Double? = null,
    val inside: Boolean = false,
    val result: VisitResult? = null,
    val rejectedMessage: String? = null,
    val enrolledRoute: Enrollment? = null,
)

class CheckinViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as PassaNorteApplication).container

    private val _state = MutableStateFlow(CheckinUiState())
    val state: StateFlow<CheckinUiState> = _state

    fun load(spotId: String) {
        _state.value = _state.value.copy(loading = true, errorMessage = null)
        viewModelScope.launch {
            val spot = apiCall { container.catalogApi.spot(spotId) }
            val enrollments = apiCall { container.gamificationApi.enrollments() }
            spot.getOrNull()?.let { updatePosition(it) }
            val inProgress = enrollments.getOrNull()?.items?.firstOrNull { it.status == "in_progress" }
            _state.value = _state.value.copy(
                loading = false,
                spot = spot.getOrNull(),
                enrolledRoute = inProgress,
                errorMessage = errorText(spot),
            )
        }
    }

    fun savePointToRoutes(onSaved: () -> Unit) {
        val spot = _state.value.spot ?: return
        if (_state.value.savingPoint) return
        _state.value = _state.value.copy(savingPoint = true, errorMessage = null)
        viewModelScope.launch {
            val result = apiCall {
                val userId = container.authApi.me().id
                withContext(Dispatchers.IO) {
                    SavedRoutePoints(getApplication()).save(userId, SavedRoutePoint(spot.id, spot.name))
                }
            }
            val saved = result.getOrNull() == true
            _state.value = _state.value.copy(
                savingPoint = false,
                errorMessage = if (saved) null else errorText(result) ?: "Não foi possível salvar o ponto.",
            )
            if (saved) onSaved()
        }
    }

    fun submitCheckin(onComplete: (Boolean) -> Unit) {
        val spot = _state.value.spot ?: return
        val pos = _state.value.position
        if (_state.value.submitting) return
        if (pos == null) {
            _state.value = _state.value.copy(errorMessage = "Sem posição GPS. Ative o GPS e aguarde um fix.")
            return
        }
        _state.value = _state.value.copy(submitting = true, rejectedMessage = null, errorMessage = null)
        viewModelScope.launch {
            try {
                val body = container.gamificationApi.checkin(
                    VisitCreate(
                        touristSpotId = spot.id,
                        latitude = pos.latitude,
                        longitude = pos.longitude,
                        accuracyM = (pos.accuracyM ?: 0f).toDouble(),
                    ),
                )
                _state.value = _state.value.copy(
                    submitting = false,
                    result = body,
                    distanceM = body.distanceM ?: _state.value.distanceM,
                    inside = body.status.startsWith("valid"),
                )
                // Back-end autoconclui inscrições cujos pontos ficaram todos visitados.
                val completed = apiCall { container.gamificationApi.enrollments() }
                    .getOrNull()?.items?.firstOrNull { it.status == "completed" }
                completed?.let { _state.value = _state.value.copy(enrolledRoute = it) }
                onComplete(body.alreadyVisited.not())
            } catch (e: retrofit2.HttpException) {
                val rejection = parseRejection(e)
                _state.value = if (rejection != null) {
                    _state.value.copy(
                        submitting = false,
                        rejectedMessage = "Você está a ${formatDistance(rejection.distanceM)} do ponto " +
                            "(raio de ${rejection.toleranceM ?: spot.toleranceRadiusM} m). Chegue mais perto.",
                    )
                } else {
                    _state.value.copy(submitting = false, errorMessage = ApiError.from(e).message)
                }
                onComplete(false)
            } catch (e: java.io.IOException) {
                _state.value = _state.value.copy(submitting = false, errorMessage = "Sem conexão com o servidor.")
                onComplete(false)
            }
        }
    }

    /** Corpo de rejeição do geofence (422): {"status":"rejected","distance_m","tolerance_m"} */
    private fun parseRejection(e: retrofit2.HttpException): VisitResult? = try {
        val text = e.response()?.errorBody()?.string()
        if (text != null && text.contains("rejected")) {
            NetworkModule.json.decodeFromString(VisitResult.serializer(), text)
        } else {
            null
        }
    } catch (_: Exception) {
        null
    }

    private fun errorText(result: Result<*>): String? =
        result.exceptionOrNull()?.let { (it as? ApiError)?.message }

    fun refreshPosition() {
        _state.value.spot?.let(::updatePosition)
    }

    private fun updatePosition(spot: TouristSpotDetail) {
        _state.value = _state.value.copy(position = null, distanceM = null, inside = false, errorMessage = null)
        if (!GpsLocator.hasPrecisePermission(getApplication())) {
            _state.value = _state.value.copy(
                errorMessage = "Ative a localização precisa do PassaNorte nas permissões para marcar presença."
            )
            return
        }
        viewModelScope.launch {
            val pos = GpsLocator.current(getApplication())
            if (pos == null) {
                _state.value = _state.value.copy(errorMessage = "Não foi possível obter uma localização recente. Atualize a localização.")
            } else {
                val distance = haversine(
                    lat1 = pos.latitude, lon1 = pos.longitude,
                    lat2 = spot.latitude, lon2 = spot.longitude,
                )
                _state.value = _state.value.copy(
                    position = pos,
                    distanceM = distance,
                    inside = distance <= spot.toleranceRadiusM,
                )
            }
        }
    }

    private fun formatDistance(distance: Double?): String = when {
        distance == null -> "—"
        distance >= 1000 -> "%.1f km".format(distance / 1000)
        else -> "${distance.toInt()} m"
    }

    companion object {
        fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6_371_000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
            return r * 2 * atan2(sqrt(a), sqrt(1 - a))
        }
    }
}
