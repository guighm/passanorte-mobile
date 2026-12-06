package br.edu.uea.passanorte.ui.viewmodels

import br.edu.uea.passanorte.R
import br.edu.uea.passanorte.AppLanguage
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.edu.uea.passanorte.PassaNorteApplication
import br.edu.uea.passanorte.data.Notification
import br.edu.uea.passanorte.data.NotificationPreferences
import br.edu.uea.passanorte.ui.apiCall
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NotificationContent(val title: String, val body: String?, val spotId: String? = null)

data class NotificationsState(
    val items: List<Notification> = emptyList(),
    val enabled: Boolean? = null,
    val busy: Boolean = false,
    val error: String? = null,
    val detail: NotificationContent? = null,
)

class NotificationsViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as PassaNorteApplication).container
    private val api = container.notificationsApi
    private val mutable = MutableStateFlow(NotificationsState())
    val state = mutable.asStateFlow()
    private var openedPushId: String? = null

    fun refresh(openId: String? = null, navigate: (Notification) -> Unit = {}) {
        if (state.value.busy) return
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val inbox = async { apiCall { api.notifications().items.distinctBy { it.id } } }
            val prefs = async { apiCall { api.preferences().enabled } }
            val list = inbox.await()
            val enabled = prefs.await()
            mutable.update {
                it.copy(
                    items = list.getOrDefault(it.items),
                    enabled = enabled.getOrDefault(it.enabled),
                    busy = false,
                    error = (list.exceptionOrNull() ?: enabled.exceptionOrNull())?.message,
                )
            }
            if (openId != null && openId != openedPushId && list.isSuccess) {
                open(openId, navigate, fromPush = true)
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        if (state.value.busy) return
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val result = apiCall { api.updatePreferences(NotificationPreferences(enabled)).enabled }
            mutable.update {
                it.copy(busy = false, enabled = result.getOrDefault(it.enabled), error = result.exceptionOrNull()?.message)
            }
            result.getOrNull()?.let { if (it) container.push.sync() else container.push.clearNotifications() }
        }
    }

    fun open(id: String, navigate: (Notification) -> Unit, fromPush: Boolean = false) {
        if (state.value.busy) return
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            val result = apiCall { api.markRead(id) }
            val item = result.getOrNull()
            if (item == null) {
                mutable.update { it.copy(busy = false, error = result.exceptionOrNull()?.message) }
                return@launch
            }
            if (fromPush) openedPushId = id
            mutable.update { it.copy(items = it.items.map { old -> if (old.id == id) item else old }) }
            val source = item.sourceId
            when {
                source != null && (item.kind == "new_spot" || item.kind == "route_completed") -> navigate(item)
                source != null && item.kind == "new_event" -> {
                    val event = apiCall { container.catalogApi.events().items.firstOrNull { it.id == source } }.getOrNull()
                    show(NotificationContent(event?.title ?: item.title ?: AppLanguage.text(R.string.ui_evento), event?.description ?: item.body,
                        event?.touristSpotId))
                }
                source != null && item.kind == "new_route" -> {
                    val route = apiCall { container.catalogApi.route(source) }.getOrNull()
                    show(NotificationContent(route?.name ?: item.title ?: AppLanguage.text(R.string.ui_rota), route?.description ?: item.body))
                }
                else -> show(NotificationContent(item.title ?: AppLanguage.text(R.string.ui_notificacao), item.body))
            }
            mutable.update { it.copy(busy = false) }
        }
    }

    private fun show(content: NotificationContent) = mutable.update { it.copy(detail = content) }

    fun dismiss() = mutable.update { it.copy(detail = null) }
}
