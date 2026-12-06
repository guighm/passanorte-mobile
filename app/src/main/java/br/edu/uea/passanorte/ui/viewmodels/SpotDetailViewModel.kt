package br.edu.uea.passanorte.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.edu.uea.passanorte.PassaNorteApplication
import br.edu.uea.passanorte.data.TouristSpotDetail
import br.edu.uea.passanorte.data.VisitResult
import br.edu.uea.passanorte.ui.ApiError
import br.edu.uea.passanorte.ui.apiCall
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class SpotDetailUiState(
    val loading: Boolean = false,
    val errorMessage: String? = null,
    val spot: TouristSpotDetail? = null,
    val visited: Boolean = false,
)

class SpotDetailViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as PassaNorteApplication).container

    private val _state = MutableStateFlow(SpotDetailUiState())
    val state: StateFlow<SpotDetailUiState> = _state

    fun load(spotId: String) {
        if (_state.value.loading) return
        _state.value = SpotDetailUiState(loading = true)
        viewModelScope.launch {
            val spot = apiCall { container.catalogApi.spot(spotId) }
            _state.value = SpotDetailUiState(
                loading = false,
                spot = spot.getOrNull(),
                errorMessage = errorText(spot),
            )
            if (spot.isSuccess) {
                val visit = apiCall { container.gamificationApi.visit(spotId) }
                if (_state.value.spot?.id == spotId) {
                    _state.value = _state.value.copy(visited = visit.getOrNull()?.status == "validated")
                }
            }
        }
    }

    private fun errorText(result: Result<*>): String? =
        result.exceptionOrNull()?.let { (it as? ApiError)?.message }
}
