package br.edu.uea.passanorte.ui.viewmodels

import android.app.Application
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

    fun login(identifier: String, password: String, onSuccess: () -> Unit) {
        if (_state.value is AuthState.Loading) return
        _state.value = AuthState.Loading
        viewModelScope.launch {
            apiCall { container.authApi.login(LoginRequest(email = identifier.trim(), password = password)) }
                .onSuccess { tokens ->
                    container.tokenStore.save(tokens)
                    apiCall { container.authApi.me() }.onSuccess { container.tokenStore.saveUser(it) }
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
                container.authApi.registerTourist(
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
                        acceptTerms = true,
                        acceptPrivacy = true,
                        categoryIds = categoryIds,
                    ),
                )
            }
                .onSuccess { user ->
                    // Cadastro já retorna MeResponse; logar para emitir o par de tokens.
                    apiCall { container.authApi.login(LoginRequest(email = email.trim(), password = password)) }
                        .onSuccess { tokens ->
                            container.tokenStore.save(tokens)
                            container.tokenStore.saveUser(user)
                            _state.value = AuthState.Authenticated
                            onSuccess()
                        }
                        .onFailure { e -> _state.value = AuthState.Failed(failCode(e), message(e)) }
                }
                .onFailure { e -> _state.value = AuthState.Failed(failCode(e), message(e)) }
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            val refresh = container.tokenStore.load().refreshToken
            if (refresh != null) {
                apiCall { container.authApi.logout(br.edu.uea.passanorte.data.RefreshRequest(refresh)) }
            }
            container.tokenStore.clear()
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
