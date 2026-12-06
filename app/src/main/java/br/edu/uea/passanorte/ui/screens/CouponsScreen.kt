package br.edu.uea.passanorte.ui.screens

import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import br.edu.uea.passanorte.R
import androidx.compose.ui.res.stringResource
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import br.edu.uea.passanorte.Routes
import br.edu.uea.passanorte.data.Coupon
import br.edu.uea.passanorte.data.CouponReceipt
import br.edu.uea.passanorte.ui.components.PassaNorteBottomBar
import br.edu.uea.passanorte.ui.components.navigateFromBottomBar
import br.edu.uea.passanorte.ui.theme.AppBackground
import br.edu.uea.passanorte.ui.theme.NavyText
import br.edu.uea.passanorte.ui.viewmodels.CouponsViewModel
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun CouponsScreen(nav: NavHostController) {
    val model: CouponsViewModel = viewModel()
    val state by model.state.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, model) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { model.refresh() }
    }
    var walletSelected by rememberSaveable { mutableStateOf(false) }
    var receiptId by rememberSaveable { mutableStateOf<String?>(null) }
    val busy = state.loading || state.redeeming

    Column(Modifier.fillMaxSize().background(AppBackground).statusBarsPadding()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(stringResource(R.string.a6_nav_coupons), modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium, color = NavyText)
            Text(
                state.balance?.let { stringResource(R.string.a6_coupon_balance, it) }
                    ?: stringResource(R.string.a6_balance_unavailable),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (walletSelected) {
                    TextButton(onClick = { walletSelected = false }) { Text(stringResource(R.string.a6_coupon_catalog)) }
                    Button(onClick = { model.refresh() }) { Text(stringResource(R.string.a6_coupon_wallet)) }
                } else {
                    Button(onClick = { model.refresh() }) { Text(stringResource(R.string.a6_coupon_catalog)) }
                    TextButton(onClick = { walletSelected = true; model.refresh() }) { Text(stringResource(R.string.a6_coupon_wallet)) }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (busy) item { CircularProgressIndicator(Modifier.size(24.dp)) }
            state.message?.let { message -> item { Text(message, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) } }
            if (!walletSelected) {
                items(state.pending.toList(), key = { "pending-$it" }) { id ->
                    val title = state.catalog.firstOrNull { it.id == id }?.title
                        ?: state.receipts.firstOrNull { it.couponId == id }?.snapshot?.title
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(title ?: stringResource(R.string.a6_coupon_pending))
                            Text(stringResource(R.string.a6_coupon_pending_explain))
                            TextButton(onClick = { model.redeem(id) }, enabled = !busy) {
                                Text(stringResource(R.string.a6_coupon_resume))
                            }
                        }
                    }
                }
            }
            if (walletSelected) {
                if (state.receipts.isEmpty() && !busy && state.message == null) {
                    item { Text(stringResource(R.string.a6_coupon_wallet_empty)) }
                }
                items(state.receipts, key = { it.id }) { receipt ->
                    Card(onClick = { receiptId = receipt.id }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(receipt.snapshot.title, style = MaterialTheme.typography.titleMedium)
                            Text(receipt.snapshot.partnerName)
                            Text(receipt.useStatus())
                        }
                    }
                }
            } else {
                if (state.catalog.isEmpty() && !busy && state.message == null) {
                    item { Text(stringResource(R.string.a6_coupon_catalog_empty)) }
                }
                items(state.catalog, key = { it.id }) { coupon ->
                    Card(onClick = { model.showCoupon(coupon) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(coupon.title, style = MaterialTheme.typography.titleMedium)
                            Text(coupon.partnerName)
                            Text(coupon.benefit, maxLines = 2)
                            Text(stringResource(R.string.a6_coupon_offer, coupon.cost, coupon.offerStatus(state.balance)))
                        }
                    }
                }
            }
        }
        PassaNorteBottomBar(Routes.CUPONS) { nav.navigateFromBottomBar(it) }
    }

    state.detail?.let { coupon ->
        val pending = coupon.id in state.pending
        AlertDialog(
            onDismissRequest = model::dismissCoupon,
            title = { Text(coupon.title) },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(coupon.partnerName)
                    Text(coupon.benefit)
                    Text(stringResource(R.string.a6_coupon_terms), style = MaterialTheme.typography.titleSmall)
                    Text(coupon.conditions)
                    Text(stringResource(R.string.a6_coupon_offer, coupon.cost, coupon.offerStatus(state.balance)))
                    if (coupon.redeemable && !pending && state.balance?.let { it >= coupon.cost } == true) {
                        Text(stringResource(R.string.a6_coupon_confirm_hint))
                    }
                    state.message?.let { Text(it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { model.redeem(coupon.id) },
                    enabled = !busy && (pending || coupon.redeemable && state.balance?.let { it >= coupon.cost } == true),
                ) { Text(if (pending) stringResource(R.string.a6_coupon_check_pending) else stringResource(R.string.a6_coupon_confirm)) }
            },
            dismissButton = { TextButton(onClick = model::dismissCoupon, enabled = !state.redeeming) { Text(stringResource(R.string.a6_coupon_back)) } },
        )
    }
    state.receipts.firstOrNull { it.id == receiptId }?.let { receipt ->
        ReceiptDialog(receipt) { receiptId = null }
    }
}

@Composable
private fun Coupon.offerStatus(balance: Long?): String = when {
    alreadyRedeemed -> stringResource(R.string.a6_coupon_redeemed)
    !isActive -> stringResource(R.string.a6_coupon_unavailable)
    availability <= 0 -> stringResource(R.string.a6_coupon_sold_out)
    balance != null && balance < cost -> stringResource(R.string.a6_coupon_insufficient)
    else -> stringResource(R.string.a6_coupon_quantity, availability)
}

@Composable
private fun CouponReceipt.useStatus(): String {
    if (status != "used") return stringResource(R.string.a6_coupon_usable)
    val date = usedAt?.let {
        runCatching {
            OffsetDateTime.parse(it).atZoneSameInstant(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        }.getOrDefault(it)
    }
    return date?.let { stringResource(R.string.a6_coupon_used_date, it) } ?: stringResource(R.string.a6_coupon_used)
}

@Composable
private fun ReceiptDialog(receipt: CouponReceipt, close: () -> Unit) {
    val context = LocalContext.current
    val clipboardLabel = stringResource(R.string.a6_coupon_clipboard)
    var copied by remember(receipt.id) { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(receipt.snapshot.title) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(receipt.snapshot.partnerName)
                Text(receipt.snapshot.benefit)
                Text(receipt.snapshot.conditions)
                Text(receipt.useStatus())
                if (receipt.status == "available") CouponQr(receipt.qrSvg)
                Text(stringResource(R.string.a6_coupon_code, receipt.code), style = MaterialTheme.typography.bodyMedium)
            }
        },
        dismissButton = { TextButton(onClick = close) { Text(stringResource(R.string.a6_coupon_close)) } },
        confirmButton = {
            TextButton(onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText(clipboardLabel, receipt.code))
                copied = clipboard != null
            }) { Text(if (copied) stringResource(R.string.a6_coupon_copied) else stringResource(R.string.a6_coupon_copy)) }
        },
    )
}

@Composable
private fun CouponQr(svg: String) {
    // The service supplies a single Segno path in module coordinates. Render only its geometry.
    val geometry = remember(svg) {
        val width = Regex("""<svg\b[^>]*\bwidth="([0-9]+)"""").find(svg)
            ?.groupValues?.get(1)?.toIntOrNull()
        val transform = Regex("""<path\b[^>]*\btransform="scale\(([0-9]+)\)"""").find(svg)
            ?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 1..16 }
        val units = if (width != null && transform != null && width % transform == 0) {
            (width / transform).takeIf { it in 21..185 }
        } else null
        val data = Regex("""<path\b[^>]*\bd="([^"]+)"""").find(svg)?.groupValues?.get(1)
        if (units != null && data != null && data.length <= 50_000 &&
            data.all { it in "MmLlHhVvZz0123456789 .-," }
        ) {
            runCatching { units to PathParser().parsePathString(data).toPath() }.getOrNull()
        } else null
    }
    if (geometry == null) {
        Text(stringResource(R.string.a6_coupon_qr_unavailable))
        return
    }
    val (units, path) = geometry
    val label = stringResource(R.string.a6_coupon_qr)
    Canvas(Modifier.size(192.dp).background(Color.White).semantics { contentDescription = label }) {
        val factor = size.width / units
        scale(factor, factor, pivot = Offset.Zero) {
            drawPath(path, Color.Black, style = Stroke(width = 1f))
        }
    }
}
