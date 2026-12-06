package br.edu.uea.passanorte.ui.screens

import br.edu.uea.passanorte.R
import br.edu.uea.passanorte.AppLanguage
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import br.edu.uea.passanorte.PassaNorteApplication
import br.edu.uea.passanorte.Routes
import br.edu.uea.passanorte.data.Notification
import br.edu.uea.passanorte.ui.theme.AppBackground
import br.edu.uea.passanorte.ui.theme.NavyText
import br.edu.uea.passanorte.ui.viewmodels.NotificationsViewModel
import kotlinx.coroutines.launch

@Composable
fun NotificationsScreen(nav: NavHostController, openId: String?) {
    val model: NotificationsViewModel = viewModel()
    val state by model.state.collectAsStateWithLifecycle()
    val push = (LocalContext.current.applicationContext as PassaNorteApplication).container.push
    val scope = rememberCoroutineScope()
    var permission by remember { mutableStateOf(push.hasSystemPermission()) }
    val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permission = push.hasSystemPermission()
        if (permission) scope.launch { push.sync() }
    }
    val navigate: (Notification) -> Unit = { item ->
        item.sourceId?.let { source ->
            val route = if (item.kind == "route_completed") Routes.conclusao(source) else Routes.detalhe(source)
            nav.navigate(route)
        }
    }
    LaunchedEffect(openId) { model.refresh(openId, navigate) }

    Column(Modifier.fillMaxSize().background(AppBackground).statusBarsPadding().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { nav.popBackStack() }) { Text(AppLanguage.text(R.string.ui_voltar)) }
            TextButton(onClick = { model.refresh() }, enabled = !state.busy) { Text(AppLanguage.text(R.string.ui_atualizar)) }
        }
        Text(AppLanguage.text(R.string.ui_notificacoes), style = MaterialTheme.typography.headlineMedium, color = NavyText)
        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(AppLanguage.text(R.string.ui_receber_notificacoes), modifier = Modifier.weight(1f))
            Switch(
                checked = state.enabled == true,
                onCheckedChange = model::setEnabled,
                enabled = state.enabled != null && !state.busy,
            )
        }
        if (push.enabled && state.enabled == true && !permission && Build.VERSION.SDK_INT >= 33) {
            TextButton(onClick = { requestPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                Text(AppLanguage.text(R.string.ui_permitir_notificacoes_no_android))
            }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (state.busy && state.items.isEmpty()) Text(AppLanguage.text(R.string.ui_carregando_notificacoes))
        if (!state.busy && state.error == null && state.items.isEmpty()) Text(AppLanguage.text(R.string.ui_nenhuma_notificacao))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.items, key = { it.id }) { item ->
                Card(onClick = { model.open(item.id, navigate) }, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text(item.title ?: AppLanguage.text(R.string.ui_notificacao), style = MaterialTheme.typography.titleMedium)
                        item.body?.takeIf { it.isNotBlank() }?.let { Text(it) }
                        Text(if (item.readAt == null) AppLanguage.text(R.string.ui_nao_lida) else AppLanguage.text(R.string.ui_lida), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
    state.detail?.let { detail ->
        AlertDialog(
            onDismissRequest = model::dismiss,
            title = { Text(detail.title) },
            text = { detail.body?.let { Text(it) } },
            confirmButton = {
                val spot = detail.spotId
                if (spot != null) {
                    TextButton(onClick = { model.dismiss(); nav.navigate(Routes.detalhe(spot)) }) {
                        Text(AppLanguage.text(R.string.ui_ver_local_do_evento))
                    }
                } else {
                    TextButton(onClick = model::dismiss) { Text(AppLanguage.text(R.string.ui_fechar)) }
                }
            },
            dismissButton = {
                if (detail.spotId != null) TextButton(onClick = model::dismiss) { Text(AppLanguage.text(R.string.ui_fechar)) }
            },
        )
    }
}
