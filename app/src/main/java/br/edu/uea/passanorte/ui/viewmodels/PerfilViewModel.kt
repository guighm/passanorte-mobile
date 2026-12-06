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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class PerfilPreferencias(
    val notificacoes: Boolean = true,
    val modoOffline: Boolean = true,
    val exibirSelos: Boolean = false,
)

data class PerfilUiState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val errorMessage: String? = null,
    val savedMessage: String? = null,
    val user: MeResponse? = null,
    val nomeCompleto: String = "",
    val balance: Long = 0,
    val stamps: Int = 0,
    val routesCompleted: Int = 0,
    val availableCategories: List<CategoryOut> = emptyList(),
    val interests: Set<String> = emptySet(),
    val interestsLoaded: Boolean = false,
    val preferencias: PerfilPreferencias = PerfilPreferencias(),
)

private fun MeResponse.fullName() = "$name $surname".trim()

class PerfilViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as PassaNorteApplication).container

    private val _state = MutableStateFlow(PerfilUiState())
    val state: StateFlow<PerfilUiState> = _state

    private fun preferences(userId: String) =
        getApplication<Application>().getSharedPreferences("profile_preferences_$userId", android.content.Context.MODE_PRIVATE)

    fun refresh() {
        if (_state.value.loading || _state.value.saving) return
        _state.value = _state.value.copy(loading = true, errorMessage = null, savedMessage = null)
        viewModelScope.launch {
            val meR = apiCall { container.authApi.me() }
            val interestsR = apiCall { container.authApi.interests() }
            val categoriesR = apiCall { container.catalogApi.categories() }
            val visitsR = apiCall { container.gamificationApi.visits() }
            val enrollmentsR = apiCall { container.gamificationApi.enrollments() }
            val balanceR = apiCall { container.benefitsApi.balance() }
            val restored = meR.getOrNull()?.let { user ->
                withContext(Dispatchers.IO) {
                    val prefs = preferences(user.id)
                    PerfilPreferencias(
                        notificacoes = prefs.getBoolean("notifications", true),
                        modoOffline = prefs.getBoolean("offline", true),
                        exibirSelos = prefs.getBoolean("show_stamps", false),
                    )
                }
            }
            _state.value = _state.value.copy(
                loading = false,
                preferencias = restored ?: _state.value.preferencias,
                user = meR.getOrNull() ?: _state.value.user,
                nomeCompleto = meR.getOrNull()?.fullName() ?: _state.value.nomeCompleto,
                interests = interestsR.getOrNull()?.categoryIds?.toSet() ?: _state.value.interests,
                interestsLoaded = interestsR.isSuccess,
                availableCategories = categoriesR.getOrNull()?.items ?: _state.value.availableCategories,
                stamps = visitsR.getOrNull()?.items?.size ?: _state.value.stamps,
                routesCompleted = enrollmentsR.getOrNull()?.items?.count { it.status == "completed" }
                    ?: _state.value.routesCompleted,
                balance = balanceR.getOrNull()?.balance ?: _state.value.balance,
                errorMessage = errorText(meR) ?: errorText(interestsR) ?: errorText(categoriesR),
            )
        }
    }

    fun toggleInterest(categoryId: String) {
        if (_state.value.loading || _state.value.saving || !_state.value.interestsLoaded) return
        val current = _state.value.interests
        _state.value = _state.value.copy(
            interests = if (categoryId in current) current - categoryId else current + categoryId,
        )
    }

    fun updatePreferences(change: (PerfilPreferencias) -> PerfilPreferencias) {
        val current = _state.value
        if (current.loading || current.saving || current.user == null) return
        _state.value = current.copy(preferencias = change(current.preferencias), savedMessage = null)
    }

    fun updateFullName(value: String) {
        val current = _state.value
        if (current.saving || current.loading || current.user == null) return
        _state.value = current.copy(nomeCompleto = value, savedMessage = null, errorMessage = null)
    }

    fun save(phone: String) {
        val draft = _state.value
        val user = draft.user ?: return
        if (draft.saving || draft.loading || !draft.interestsLoaded) return
        val fullName = draft.nomeCompleto.trim()
        if (fullName.isEmpty()) {
            _state.value = draft.copy(savedMessage = null, errorMessage = "Informe o nome completo.")
            return
        }
        val nameChanged = fullName != user.fullName()
        val parts = fullName.split(Regex("\\s+"), limit = 2)
        _state.value = draft.copy(saving = true, errorMessage = null, savedMessage = null)
        viewModelScope.launch {
            val update = MeUpdate(
                name = parts.first().takeIf { nameChanged },
                surname = parts.getOrElse(1) { "" }.takeIf { nameChanged },
                phone = phone.trim()?.takeIf { it.isNotEmpty() && it != user.phone },
            )
            val profile = if (update.name != null || update.surname != null || update.phone != null) {
                apiCall {
                    val updated = container.authApi.updateMe(update)
                    if (nameChanged && (updated.name != update.name || updated.surname != update.surname)) {
                        throw ApiError("profile_name_not_saved", "O servidor não confirmou a alteração do nome.", 0)
                    }
                    updated
                }
            } else {
                Result.success(user)
            }
            val interests = apiCall { container.authApi.setInterests(InterestsResponse(draft.interests.toList())) }
            val error = errorText(profile) ?: errorText(interests)
            val preferencesSaved = error == null && withContext(Dispatchers.IO) {
                preferences(user.id).edit()
                    .putBoolean("notifications", draft.preferencias.notificacoes)
                    .putBoolean("offline", draft.preferencias.modoOffline)
                    .putBoolean("show_stamps", draft.preferencias.exibirSelos)
                    .commit()
            }
            _state.value = _state.value.copy(
                saving = false,
                user = profile.getOrNull() ?: user,
                nomeCompleto = profile.getOrNull()?.fullName() ?: draft.nomeCompleto,
                interests = interests.getOrNull()?.categoryIds?.toSet() ?: draft.interests,
                savedMessage = if (preferencesSaved) "Perfil e preferências salvos!" else null,
                errorMessage = error ?: if (preferencesSaved) null else "Não foi possível salvar as preferências locais.",
            )
        }
    }

    private fun errorText(result: Result<*>): String? =
        result.exceptionOrNull()?.let { (it as? ApiError)?.message }
}
