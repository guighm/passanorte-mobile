package br.edu.uea.passanorte.data

import android.app.Service
import android.content.Intent
import android.os.IBinder

internal object PushTransport {
    const val enabled = false
    suspend fun token(): String = error("Firebase Messaging desativado.")
    suspend fun deleteToken() = Unit
}

class PassaNorteMessagingService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
}
