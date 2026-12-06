package br.edu.uea.passanorte.ui.viewmodels

import br.edu.uea.passanorte.R
import br.edu.uea.passanorte.AppLanguage
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.edu.uea.passanorte.PassaNorteApplication
import br.edu.uea.passanorte.data.Coupon
import br.edu.uea.passanorte.data.CouponReceipt
import br.edu.uea.passanorte.ui.ApiError
import br.edu.uea.passanorte.ui.apiCall
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CouponsState(
    val catalog: List<Coupon> = emptyList(),
    val receipts: List<CouponReceipt> = emptyList(),
    val balance: Long? = null,
    val pending: Set<String> = emptySet(),
    val detail: Coupon? = null,
    val loading: Boolean = false,
    val redeeming: Boolean = false,
    val message: String? = null,
)

class CouponsViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as PassaNorteApplication).container
    private val api = container.benefitsApi
    private val mutableState = MutableStateFlow(CouponsState())
    val state = mutableState.asStateFlow()

    fun refresh() {
        if (state.value.loading || state.value.redeeming) return
        mutableState.update { it.copy(loading = true, message = null) }
        viewModelScope.launch {
            val account = apiCall { container.authApi.me().id }
            account.getOrNull()?.let { loadWallet(it) }
            mutableState.update { it.copy(loading = false, message = account.exceptionOrNull()?.message ?: it.message) }
        }
    }

    fun showCoupon(coupon: Coupon) {
        mutableState.update { it.copy(detail = coupon) }
        viewModelScope.launch {
            apiCall { api.coupon(coupon.id) }.onSuccess { latest ->
                mutableState.update { if (it.detail?.id == coupon.id) it.copy(detail = latest) else it }
            }.onFailure { error ->
                mutableState.update {
                    if (it.detail?.id == coupon.id) it.copy(detail = null, message = error.message) else it
                }
            }
        }
    }

    fun dismissCoupon() {
        if (!state.value.redeeming) mutableState.update { it.copy(detail = null) }
    }

    fun redeem(couponId: String) {
        if (state.value.redeeming || state.value.loading) return
        mutableState.update { it.copy(redeeming = true, message = null) }
        viewModelScope.launch {
            val result = apiCall {
                val account = container.authApi.me().id
                val key = container.couponAttempts.key(account, couponId)
                val redemption = apiCall { api.redeem(couponId, key) }
                val error = redemption.exceptionOrNull() as? ApiError
                if (redemption.isSuccess || (error != null && error.code in definitiveErrors)) {
                    container.couponAttempts.resolve(account, couponId)
                }
                redemption.getOrNull()?.let { receipt ->
                    mutableState.update {
                        it.copy(detail = null, receipts = listOf(receipt) + it.receipts.filterNot { old -> old.id == receipt.id })
                    }
                }
                loadWallet(account)
                redemption.getOrThrow()
            }
            mutableState.update {
                it.copy(
                    redeeming = false,
                    message = result.fold(
                        onSuccess = { AppLanguage.text(R.string.ui_cupom_resgatado_consulte_meus_cupons) },
                        onFailure = { error -> error.message },
                    ),
                )
            }
        }
    }

    private suspend fun loadWallet(account: String) = coroutineScope {
        val catalog = async { apiCall { api.coupons().items } }
        val receipts = async { apiCall { api.myCoupons().items } }
        val balance = async { apiCall { api.balance().balance } }
        val pending = container.couponAttempts.pending(account)
        val offers = catalog.await()
        val wallet = receipts.await()
        val total = balance.await()
        mutableState.update {
            it.copy(
                catalog = offers.getOrDefault(it.catalog),
                receipts = wallet.getOrDefault(it.receipts),
                balance = total.getOrNull(),
                pending = pending,
                message = listOf(offers, wallet, total).firstNotNullOfOrNull { result ->
                    result.exceptionOrNull()?.message
                },
            )
        }
    }

    private companion object {
        val definitiveErrors = setOf(
            "already_redeemed", "inactive_coupon", "sold_out", "insufficient_balance",
            "not_found", "idempotency_conflict",
        )
    }
}
