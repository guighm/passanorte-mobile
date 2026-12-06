package br.edu.uea.passanorte.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

internal class PendingRewards(private val context: Context) {
    private val changes = MutableStateFlow(0L)
    val revision = changes.asStateFlow()

    private fun prefs(userId: String) =
        context.getSharedPreferences("pending_rewards_$userId", Context.MODE_PRIVATE)

    suspend fun record(userId: String, id: String?, status: String?) {
        if (id == null || status !in setOf("pending", "confirmed")) return
        withContext(Dispatchers.IO + NonCancellable) {
            val edit = prefs(userId).edit()
            if (status == "pending") edit.putBoolean(id, true) else edit.remove(id)
            check(edit.commit()) { "Não foi possível atualizar a operação de crédito no aparelho." }
        }
        changes.update { it + 1 }
    }

    suspend fun ids(userId: String): List<String> = withContext(Dispatchers.IO) {
        prefs(userId).all.keys.sorted()
    }
}
