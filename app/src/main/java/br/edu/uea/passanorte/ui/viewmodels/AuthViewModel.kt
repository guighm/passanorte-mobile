package br.edu.uea.passanorte.ui.viewmodels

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
            _state.value = AuthState.Failed("invalid_email", "Informe um e-mail válido.")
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
            _state.value = AuthState.Failed("missing_document", "Informe CPF ou passaporte.")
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
                                "name", "surname" -> "nome"
                                "email" -> "e-mail"
                                "password" -> "senha"
                                "phone" -> "telefone"
                                "country_of_origin" -> "país"
                                "cpf", "passport", "body" -> "documento"
                                "consent_version", "accept_terms", "accept_privacy" -> "aceites"
                                "category_ids" -> "interesses"
                                else -> null
                            }
                        }.distinct().joinToString(", ").let { fields ->
                            if (fields.isEmpty()) "Confira os dados do cadastro." else "Confira os campos: $fields."
                        }
                        "duplicate_identity" -> "E-mail ou documento já cadastrado. Se a conta é sua, faça login."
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
        (e as? ApiError)?.message ?: "Não foi possível concluir. Verifique sua conexão."

    private fun failCode(e: Throwable): String = (e as? ApiError)?.code ?: "unexpected"
}
