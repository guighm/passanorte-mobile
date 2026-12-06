package br.edu.uea.passanorte.data

import br.edu.uea.passanorte.PassaNorteApplication
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await

internal object PushTransport {
    const val enabled = true
    suspend fun token(): String = FirebaseMessaging.getInstance().token.await()
    suspend fun deleteToken() { FirebaseMessaging.getInstance().deleteToken().await() }
}

class PassaNorteMessagingService : FirebaseMessagingService() {
    private val push get() = (application as PassaNorteApplication).container.push

    override fun onNewToken(token: String) {
        runBlocking { push.sync() }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        message.data["notification_id"]?.let { id -> runBlocking { push.receive(id) } }
    }
}
