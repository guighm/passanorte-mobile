package br.edu.uea.passanorte.ui.viewmodels

import br.edu.uea.passanorte.R
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.edu.uea.passanorte.PassaNorteApplication
import br.edu.uea.passanorte.data.MessageSend
import br.edu.uea.passanorte.ui.ApiError
import br.edu.uea.passanorte.ui.apiCall
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Mensagem do chat do Guia IA. */
data class ChatMessage(
    val role: String, // "user" | "assistant"
    val content: String,
    val time: String,
    val pending: Boolean = false,
)

data class GuiiaUiState(
    val loading: Boolean = false,
    val sending: Boolean = false,
    val errorMessage: String? = null,
    val messages: List<ChatMessage> = emptyList(),
    val conversationLoaded: Boolean = false,
)

/**
 * Guia IA: conversa única persistida no chatbot (RAG sobre catálogo).
 * POST /conversations cria a conversa; POST /conversations/{id}/messages
 * devolve a resposta completa (sem streaming) mais referências.
 */
class ChatViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as PassaNorteApplication).container
    private val sendMutex = Mutex()
    private var conversationId: String? = null

    private val _state = MutableStateFlow(GuiiaUiState())
    val state: StateFlow<GuiiaUiState> = _state

    fun start() {
        viewModelScope.launch { createConversation() }
    }

    private suspend fun createConversation() {
        apiCall { container.chatApi.createConversation() }
            .onSuccess { created ->
                conversationId = created.id
                _state.value = _state.value.copy(conversationLoaded = true, errorMessage = null)
            }
            .onFailure { e ->
                _state.value = _state.value.copy(
                    conversationLoaded = false,
                    errorMessage = guideError(e),
                )
            }
    }

    fun send(content: String) {
        val trimmed = content.trim()
        if (trimmed.isEmpty() || _state.value.sending) return
        viewModelScope.launch {
            sendMutex.withLock {
                if (conversationId == null) createConversation()
                val id = conversationId ?: run {
                    _state.value = _state.value.copy(errorMessage = getApplication<Application>().getString(R.string.a6_guide_unavailable))
                    return@withLock
                }
                val now = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                val echoed = ChatMessage(role = "user", content = trimmed, time = now)
                _state.value = _state.value.copy(
                    sending = true,
                    errorMessage = null,
                    messages = _state.value.messages + echoed,
                )
                apiCall { container.chatApi.sendMessage(id, MessageSend(trimmed)) }.onSuccess { reply ->
                    val replyTime = java.time.LocalTime.now().format(
                        java.time.format.DateTimeFormatter.ofPattern("HH:mm"),
                    )
                    _state.value = _state.value.copy(
                        sending = false,
                        messages = _state.value.messages +
                            ChatMessage(role = "assistant", content = reply.reply, time = replyTime),
                    )
                }.onFailure { error ->
                    _state.value = _state.value.copy(sending = false, errorMessage = guideError(error))
                }
            }
        }
    }

    private fun guideError(error: Throwable): String {
        val apiError = error as? ApiError
        return if (apiError != null && apiError.httpStatus in 400..499) {
            apiError.message
        } else {
            getApplication<Application>().getString(R.string.a6_guide_unavailable)
        }
    }
}
