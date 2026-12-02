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
        _state.value = _state.value.copy(loading = true, errorMessage = null)
        viewModelScope.launch {
            val spot = apiCall { container.catalogApi.spot(spotId) }
            val visit = apiCall { container.gamificationApi.visit(spotId) }
            _state.value = SpotDetailUiState(
                loading = false,
                spot = spot.getOrNull(),
                visited = visit.getOrNull()?.status == "validated",
                errorMessage = errorText(spot),
            )
        }
    }

    private fun errorText(result: Result<*>): String? =
        result.exceptionOrNull()?.let { (it as? ApiError)?.message }
}
