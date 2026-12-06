package br.edu.uea.passanorte.data

import android.content.Context
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class CouponAttempts(private val context: Context) {
    private val lock = Mutex()

    private fun prefs(account: String) =
        context.getSharedPreferences("coupon_attempts_$account", Context.MODE_PRIVATE)

    suspend fun pending(account: String): Set<String> = withContext(Dispatchers.IO) {
        prefs(account).all.keys.toSet()
    }

    suspend fun key(account: String, coupon: String): String = withContext(Dispatchers.IO) {
        lock.withLock {
            val storage = prefs(account)
            storage.getString(coupon, null) ?: UUID.randomUUID().toString().also { key ->
                check(storage.edit().putString(coupon, key).commit()) {
                    "Não foi possível salvar a tentativa de resgate."
                }
            }
        }
    }

    suspend fun resolve(account: String, coupon: String) = withContext(Dispatchers.IO) {
        lock.withLock { prefs(account).edit().remove(coupon).commit() }
    }
}
