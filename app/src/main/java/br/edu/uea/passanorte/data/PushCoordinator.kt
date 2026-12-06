package br.edu.uea.passanorte.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import br.edu.uea.passanorte.MainActivity
import br.edu.uea.passanorte.R
import br.edu.uea.passanorte.ui.apiCall
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

internal class PushCoordinator(
    private val context: Context,
    private val container: AppContainer,
) {
    private val lock = Mutex()
    private val prefs = context.getSharedPreferences("push_binding", Context.MODE_PRIVATE)
    private val manager = context.getSystemService(NotificationManager::class.java)

    val enabled: Boolean get() = PushTransport.enabled

    fun hasSystemPermission(): Boolean =
        (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED) && manager.areNotificationsEnabled()

    fun clearNotifications() = manager.cancelAll()

    private suspend fun activeSession(): String? =
        container.tokenStore.load().id?.takeUnless { it == prefs.getString("blocked_session", null) }

    suspend fun sync() {
        if (!enabled || !hasSystemPermission()) return
        lock.withLock {
            withTimeoutOrNull(12_000) {
                apiCall {
                    val session = activeSession() ?: return@apiCall
                    val sessionBound = prefs.getString("session", null)
                    if (sessionBound != null && sessionBound != session) {
                        PushTransport.deleteToken()
                        prefs.edit().remove("session").remove("device").remove("fingerprint").commit()
                    }
                    var token = PushTransport.token()
                    var fingerprint = fingerprint(token)
                    val device = prefs.getString("device", null)
                    if (sessionBound == session && device != null &&
                        fingerprint == prefs.getString("fingerprint", null)) return@apiCall

                    var result = apiCall { container.notificationsApi.register(DeviceRegistration(token)) }
                    if ((result.exceptionOrNull() as? ApiError)?.code == "device_in_use") {
                        // Reissue the local token; never try to remove another account's binding.
                        PushTransport.deleteToken()
                        token = PushTransport.token()
                        fingerprint = fingerprint(token)
                        result = apiCall { container.notificationsApi.register(DeviceRegistration(token)) }
                    }
                    val registered = result.getOrThrow()
                    check(prefs.edit().putString("session", session).putString("device", registered.id)
                        .putString("fingerprint", fingerprint).commit())
                    if (sessionBound == session && device != null && device != registered.id &&
                        activeSession() == session) {
                        apiCall { container.notificationsApi.unregister(device) }
                    }
                }
            }
        }
    }

    suspend fun beforeLogout() {
        val session = container.tokenStore.load().id ?: return
        withContext(Dispatchers.IO) {
            prefs.edit().putString("blocked_session", session).remove("seen_$session").commit()
            clearNotifications()
        }
        if (!enabled) return
        withTimeoutOrNull(8_000) {
            lock.withLock {
                if (container.tokenStore.load().id != session) return@withLock
                if (prefs.getString("session", null) == session) {
                    prefs.getString("device", null)?.let { id ->
                        apiCall { container.notificationsApi.unregister(id) }
                    }
                    // Keep the last account binding until the token is rotated successfully.
                    apiCall {
                        PushTransport.deleteToken()
                        prefs.edit().remove("session").remove("device").remove("fingerprint").commit()
                    }
                }
            }
        }
    }

    suspend fun receive(id: String) {
        if (!enabled || !hasSystemPermission() || id.isBlank() || id.length > 64) return
        val session = activeSession() ?: return
        if (prefs.getString("session", null) != session) return
        val verified = withTimeoutOrNull(8_000) {
            apiCall {
                if (!container.notificationsApi.preferences().enabled) return@apiCall null
                container.notificationsApi.notifications().items.firstOrNull { it.id == id && it.readAt == null }
            }.getOrNull()
        } ?: return
        lock.withLock {
            if (activeSession() != session || prefs.getString("seen_$session", null)
                    .orEmpty().split(',').contains(id)) return
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).apply {
                    action = OPEN
                    data = Uri.Builder().scheme("passanorte").authority("notification").appendPath(id).build()
                    putExtra(SESSION, session)
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            if (Build.VERSION.SDK_INT >= 26) {
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL, "Notificações do PassaNorte", NotificationManager.IMPORTANCE_DEFAULT),
                )
            }
            // Show no private content on a shared lock screen. Details are loaded after authentication.
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_push_notification)
                .setContentTitle("PassaNorte")
                .setContentText("Você recebeu uma nova notificação.")
                .setVisibility(NotificationCompat.VISIBILITY_SECRET)
                .setContentIntent(pendingIntent)
                .setOnlyAlertOnce(true)
                .setAutoCancel(true)
                .build()
            manager.notify(verified.id, 1, notification)
            val seen = prefs.getString("seen_$session", null).orEmpty().split(',').filter { it.isNotBlank() }
            prefs.edit().putString("seen_$session", (seen + id).takeLast(256).joinToString(",")).commit()
            if (activeSession() != session) manager.cancel(verified.id, 1)
        }
    }

    private fun fingerprint(token: String): String =
        MessageDigest.getInstance("SHA-256").digest(token.toByteArray()).joinToString("") { "%02x".format(it) }

    companion object {
        const val OPEN = "br.edu.uea.passanorte.OPEN_NOTIFICATION"
        const val SESSION = "push_session"
        private const val CHANNEL = "passanorte_notifications"
    }
}
