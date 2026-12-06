package br.edu.uea.passanorte.ui.viewmodels

import br.edu.uea.passanorte.R
import br.edu.uea.passanorte.AppLanguage
import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.edu.uea.passanorte.PassaNorteApplication
import br.edu.uea.passanorte.data.LoginRequest
import br.edu.uea.passanorte.data.TouristCreate
import br.edu.uea.passanorte.ui.ApiError
import br.edu.uea.passanorte.ui.apiCall
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import br.edu.uea.passanorte.data.RefreshRequest

/** Estado de autenticação compartilhado por Login e Cadastro. */
sealed interface AuthState {
    data object Idle : AuthState
    data object Loading : AuthState
    data object Authenticated : AuthState
    data class Failed(val code: String, val message: String) : AuthState
}

class AuthViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as PassaNorteApplication).container

    private val _state = MutableStateFlow<AuthState>(AuthState.Idle)
    val state: StateFlow<AuthState> = _state

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        if (_state.value is AuthState.Loading) return
        val address = email.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(address).matches()) {
            _state.value = AuthState.Failed("invalid_email", AppLanguage.text(R.string.ui_informe_um_e_mail_valido))
            return
        }
        _state.value = AuthState.Loading
        viewModelScope.launch {
            apiCall { container.publicAuthApi.login(LoginRequest(email = address, password = password)) }
                .onSuccess { tokens ->
                    container.tokenStore.start(tokens)
                    _state.value = AuthState.Authenticated
                    onSuccess()
                }
                .onFailure { e -> _state.value = AuthState.Failed(failCode(e), message(e)) }
        }
    }

    /**
     * CPF: apenas brasileiros; estrangeiros usam passaporte.
     * O backend valida document, dígitos de CPF e unicidade.
     */
    fun register(
        name: String,
        surname: String,
        email: String,
        password: String,
        phone: String,
        countryOfOrigin: String,
        cpf: String?,
        passport: String?,
        categoryIds: List<String>,
        acceptedPolicies: Boolean,
        onSuccess: () -> Unit,
    ) {
        if (_state.value is AuthState.Loading) return
        val doc = cpf?.takeIf { it.isNotBlank() }
        val pssprt = passport?.takeIf { it.isNotBlank() }
        if (doc == null && pssprt == null) {
            _state.value = AuthState.Failed("missing_document", AppLanguage.text(R.string.ui_informe_cpf_ou_passaporte))
            return
        }
        _state.value = AuthState.Loading
        viewModelScope.launch {
            apiCall {
                container.publicAuthApi.registerTourist(
                    TouristCreate(
                        name = name.trim(),
                        surname = surname.trim(),
                        email = email.trim(),
                        password = password,
                        phone = phone.trim(),
                        countryOfOrigin = countryOfOrigin.trim(),
                        cpf = digits(doc),
                        passport = pssprt,
                        consentVersion = "1",
                        acceptTerms = acceptedPolicies,
                        acceptPrivacy = acceptedPolicies,
                        categoryIds = categoryIds,
                    ),
                )
            }
                .onSuccess {
                    _state.value = AuthState.Idle
                    onSuccess()
                }
                .onFailure { e ->
                    val feedback = when (failCode(e)) {
                        "validation_error" -> (e as? ApiError)?.invalidFields.orEmpty().mapNotNull { field ->
                            when (field) {
                                "name", "surname" -> AppLanguage.text(R.string.registration_field_name)
                                "email" -> AppLanguage.text(R.string.registration_field_email)
                                "password" -> AppLanguage.text(R.string.registration_field_password)
                                "phone" -> AppLanguage.text(R.string.registration_field_phone)
                                "country_of_origin" -> AppLanguage.text(R.string.registration_field_country)
                                "cpf", "passport", "body" -> AppLanguage.text(R.string.registration_field_document)
                                "consent_version", "accept_terms", "accept_privacy" -> AppLanguage.text(R.string.registration_field_consent)
                                "category_ids" -> AppLanguage.text(R.string.registration_field_interests)
                                else -> null
                            }
                        }.distinct().joinToString(", ").let { fields ->
                            if (fields.isEmpty()) AppLanguage.text(R.string.ui_confira_os_dados_do_cadastro) else AppLanguage.text(R.string.ui_confira_os_campos, fields)
                        }
                        "duplicate_identity" -> AppLanguage.text(R.string.ui_e_mail_ou_documento_ja_cadastrado_se)
                        else -> message(e)
                    }
                    _state.value = AuthState.Failed(failCode(e), feedback)
                }
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            container.push.beforeLogout()
            container.sessionMutex.withLock {
                val session = container.tokenStore.load()
                try {
                    session.refreshToken?.let { token ->
                        apiCall { container.publicAuthApi.logout(RefreshRequest(token)) }
                    }
                } finally {
                    container.tokenStore.clear(session)
                }
            }
            _state.value = AuthState.Idle
            onDone()
        }
    }

    private fun digits(value: String?): String? {
        val d = value?.filter { it.isDigit() }
        return d?.takeIf { it.length == 11 }
    }

    private fun message(e: Throwable): String =
        (e as? ApiError)?.message ?: AppLanguage.text(R.string.ui_nao_foi_possivel_concluir_verifique_sua_conexao)

    private fun failCode(e: Throwable): String = (e as? ApiError)?.code ?: "unexpected"
}
