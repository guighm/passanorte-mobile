package br.edu.uea.passanorte.ui.viewmodels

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
import java.io.IOException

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
                    errorMessage = (e as? ApiError)?.message
                        ?: "O Guia IA está fora do ar. Tente novamente mais tarde.",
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
                    _state.value = _state.value.copy(errorMessage = "Guia IA indisponível.")
                    return@withLock
                }
                val now = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                val echoed = ChatMessage(role = "user", content = trimmed, time = now)
                _state.value = _state.value.copy(
                    sending = true,
                    errorMessage = null,
                    messages = _state.value.messages + echoed,
                )
                try {
                    val reply = container.chatApi.sendMessage(id, MessageSend(trimmed))
                    val replyTime = java.time.LocalTime.now().format(
                        java.time.format.DateTimeFormatter.ofPattern("HH:mm"),
                    )
                    _state.value = _state.value.copy(
                        sending = false,
                        messages = _state.value.messages +
                            ChatMessage(role = "assistant", content = reply.reply, time = replyTime),
                    )
                } catch (e: br.edu.uea.passanorte.data.ApiError) {
                    _state.value = _state.value.copy(sending = false, errorMessage = e.message)
                } catch (e: IOException) {
                    _state.value = _state.value.copy(sending = false, errorMessage = "Sem conexão com o servidor.")
                } catch (e: Exception) {
                    _state.value = _state.value.copy(sending = false, errorMessage = "Falha ao enviar mensagem.")
                }
            }
        }
    }
}
