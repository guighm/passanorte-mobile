package br.edu.uea.passanorte.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.edu.uea.passanorte.PassaNorteApplication
import br.edu.uea.passanorte.data.CategoryOut
import br.edu.uea.passanorte.data.InterestsResponse
import br.edu.uea.passanorte.data.MeResponse
import br.edu.uea.passanorte.data.MeUpdate
import br.edu.uea.passanorte.ui.ApiError
import br.edu.uea.passanorte.ui.apiCall
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class PerfilUiState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val errorMessage: String? = null,
    val savedMessage: String? = null,
    val user: MeResponse? = null,
    val balance: Long = 0,
    val stamps: Int = 0,
    val routesCompleted: Int = 0,
    val availableCategories: List<CategoryOut> = emptyList(),
    val interests: Set<String> = emptySet(),
)

class PerfilViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as PassaNorteApplication).container

    private val _state = MutableStateFlow(PerfilUiState())
    val state: StateFlow<PerfilUiState> = _state

    fun refresh() {
        if (_state.value.loading) return
        _state.value = _state.value.copy(loading = true, errorMessage = null, savedMessage = null)
        viewModelScope.launch {
            val meR = apiCall { container.authApi.me() }
            val interestsR = apiCall { container.authApi.interests() }
            val categoriesR = apiCall { container.catalogApi.categories() }
            val visitsR = apiCall { container.gamificationApi.visits() }
            val enrollmentsR = apiCall { container.gamificationApi.enrollments() }
            val balanceR = apiCall { container.benefitsApi.balance() }
            _state.value = _state.value.copy(
                loading = false,
                user = meR.getOrNull() ?: _state.value.user,
                interests = interestsR.getOrNull()?.categoryIds?.toSet() ?: _state.value.interests,
                availableCategories = categoriesR.getOrNull()?.items ?: _state.value.availableCategories,
                stamps = visitsR.getOrNull()?.items?.size ?: _state.value.stamps,
                routesCompleted = enrollmentsR.getOrNull()?.items?.count { it.status == "completed" }
                    ?: _state.value.routesCompleted,
                balance = balanceR.getOrNull()?.balance ?: _state.value.balance,
                errorMessage = errorText(meR),
            )
        }
    }

    fun toggleInterest(categoryId: String) {
        val current = _state.value.interests
        _state.value = _state.value.copy(
            interests = if (categoryId in current) current - categoryId else current + categoryId,
        )
    }

    /** Salva nome/sobrenome/telefone (PATCH /me) e interesses (PUT /me/interests). */
    fun save(name: String?, surname: String?, phone: String?) {
        if (_state.value.saving) return
        _state.value = _state.value.copy(saving = true, errorMessage = null, savedMessage = null)
        viewModelScope.launch {
            var firstError: String? = null
            val nameOk = name?.trim()?.isNotEmpty() == true
            val surnameOk = surname?.trim()?.isNotEmpty() == true
            val phoneOk = phone?.trim()?.isNotEmpty() == true
            if (nameOk || surnameOk || phoneOk) {
                apiCall {
                    container.authApi.updateMe(
                        MeUpdate(
                            name = if (nameOk) name!!.trim() else null,
                            surname = if (surnameOk) surname!!.trim() else null,
                            phone = if (phoneOk) phone!!.trim() else null,
                        ),
                    )
                }.onSuccess { user -> container.tokenStore.saveUser(user) }
                    .onFailure { e -> firstError = (e as? ApiError)?.message }
            }
            apiCall { container.authApi.setInterests(InterestsResponse(_state.value.interests.toList())) }
                .onFailure { e -> if (firstError == null) firstError = (e as? ApiError)?.message }
            _state.value = _state.value.copy(
                saving = false,
                savedMessage = if (firstError == null) "Perfil salvo!" else null,
                errorMessage = firstError,
            )
            if (firstError == null) refreshSilently()
        }
    }

    private fun refreshSilently() {
        viewModelScope.launch {
            apiCall { container.authApi.me() }.onSuccess { me ->
                _state.value = _state.value.copy(user = me)
            }
        }
    }

    private fun errorText(result: Result<*>): String? =
        result.exceptionOrNull()?.let { (it as? ApiError)?.message }
}
