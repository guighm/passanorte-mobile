package br.edu.uea.passanorte.ui.viewmodels

import br.edu.uea.passanorte.R
import br.edu.uea.passanorte.AppLanguage
import br.edu.uea.passanorte.data.SavedRoutePoint
import br.edu.uea.passanorte.data.SavedRoutePoints
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
    val affectedRoutes: List<Enrollment> = emptyList(),
    val newCompletions: List<Enrollment> = emptyList(),
    val locating: Boolean = false,
    val locationMessage: String? = null,
)

class CheckinViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as PassaNorteApplication).container

    private val _state = MutableStateFlow(CheckinUiState())
    val state: StateFlow<CheckinUiState> = _state

    private var locationJob: Job? = null

    fun load(spotId: String) {
        _state.value = _state.value.copy(loading = true, errorMessage = null)
        viewModelScope.launch {
            val spot = apiCall { container.catalogApi.spot(spotId) }
            val enrollments = apiCall { container.gamificationApi.enrollments() }
            val affected = enrollments.getOrNull()?.items.orEmpty().filter {
                spotId in it.pending || spotId in it.visited
            }
            _state.value = _state.value.copy(
                loading = false,
                spot = spot.getOrNull(),
                affectedRoutes = affected,
                errorMessage = errorText(spot),
            )
            spot.getOrNull()?.let(::updatePosition)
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
                errorMessage = if (saved) null else errorText(result) ?: AppLanguage.text(R.string.ui_nao_foi_possivel_salvar_o_ponto),
            )
            if (saved) onSaved()
        }
    }

    fun submitCheckin() {
        val spot = _state.value.spot ?: return
        if (_state.value.submitting || _state.value.result != null) return
        val pos = _state.value.position ?: return
        if (!GpsLocator.hasPrecisePermission(getApplication()) || !pos.isRecent()) {
            updatePosition(spot)
            return
        }
        val accuracy = pos.accuracyM ?: return
        _state.value = _state.value.copy(submitting = true, rejectedMessage = null, errorMessage = null)
        viewModelScope.launch {
            val response = apiCall {
                val userId = container.authApi.me().id
                val prior = apiCall { container.gamificationApi.enrollments().items }
                    .getOrNull() ?: _state.value.affectedRoutes
                if (!GpsLocator.hasPrecisePermission(getApplication()) || !pos.isRecent()) {
                    updatePosition(spot)
                    return@apiCall
                }
                val body = try {
                    container.gamificationApi.checkin(
                        VisitCreate(spot.id, pos.latitude, pos.longitude, accuracy.toDouble()),
                    )
                } catch (e: retrofit2.HttpException) {
                    val errorBody = e.response()?.errorBody()?.string()
                    val rejected = parseRejection(errorBody)
                    if (rejected != null) {
                        _state.value = _state.value.copy(
                            distanceM = rejected.distanceM,
                            inside = false,
                            rejectedMessage = AppLanguage.text(R.string.ui_voce_esta_a_do_ponto, formatDistance(rejected.distanceM)) +
                                AppLanguage.text(R.string.ui_raio_aceito_de_m, rejected.toleranceM ?: spot.toleranceRadiusM),
                        )
                        return@apiCall
                    }
                    throw ApiError.from(e, errorBody)
                }
                _state.value = _state.value.copy(result = body)
                container.pendingRewards.record(userId, body.operationId, body.rewardStatus)
                val previous = prior.filter { it.status == "in_progress" && spot.id in it.pending }
                    .map { it.routeId }.toSet()
                val updated = container.gamificationApi.enrollments().items
                _state.value = _state.value.copy(
                    affectedRoutes = updated.filter { spot.id in it.pending || spot.id in it.visited },
                    newCompletions = updated.filter { it.status == "completed" && it.routeId in previous },
                )
            }
            _state.value = _state.value.copy(submitting = false, errorMessage = errorText(response))
        }
    }

    /** Corpo de rejeição do geofence (422): {"status":"rejected","distance_m","tolerance_m"} */
    private fun parseRejection(body: String?): VisitResult? = body?.let {
        runCatching { NetworkModule.json.decodeFromString(VisitResult.serializer(), it) }
            .getOrNull()?.takeIf { result -> result.status == "rejected" }
    }

    private fun errorText(result: Result<*>): String? =
        result.exceptionOrNull()?.let { (it as? ApiError)?.message }

    fun refreshPosition() {
        _state.value.spot?.let(::updatePosition)
    }

    private fun updatePosition(spot: TouristSpotDetail) {
        locationJob?.cancel()
        val app = getApplication<Application>()
        _state.value = _state.value.copy(position = null, distanceM = null, inside = false, locating = false, locationMessage = null)
        if (!GpsLocator.hasPrecisePermission(app)) {
            _state.value = _state.value.copy(
                locationMessage = if (GpsLocator.hasPermission(app))
                    AppLanguage.text(R.string.ui_a_localizacao_aproximada_nao_e_suficiente_ative)
                else AppLanguage.text(R.string.ui_permissao_de_localizacao_negada_autorize_para_marcar),
            )
            return
        }
        _state.value = _state.value.copy(locating = true, locationMessage = AppLanguage.text(R.string.ui_buscando_localizacao_recente))
        locationJob = viewModelScope.launch {
            val pos = GpsLocator.current(app)
            _state.value = _state.value.copy(locating = false)
            val accuracy = pos?.accuracyM
            when {
                pos == null -> _state.value = _state.value.copy(
                    locationMessage = AppLanguage.text(R.string.ui_gps_indisponivel_ative_a_localizacao_e_tente),
                )
                accuracy == null || !accuracy.isFinite() || accuracy <= 0f ||
                    accuracy > spot.toleranceRadiusM -> _state.value = _state.value.copy(
                    locationMessage = AppLanguage.text(R.string.ui_localizacao_sem_precisao_suficiente_tente_em_um),
                )
                else -> {
                    val distance = haversine(pos.latitude, pos.longitude, spot.latitude, spot.longitude)
                    _state.value = _state.value.copy(
                        position = pos,
                        distanceM = distance,
                        inside = distance <= spot.toleranceRadiusM,
                        locationMessage = null,
                    )
                }
            }
        }
    }

    private fun formatDistance(distance: Double?): String = when {
        distance == null -> "—"
        distance >= 1000 -> String.format(AppLanguage.locale(), "%.1f km", distance / 1000)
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
