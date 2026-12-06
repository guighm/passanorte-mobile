package br.edu.uea.passanorte.ui.screens

import br.edu.uea.passanorte.AppLanguage
import br.edu.uea.passanorte.ui.theme.OnGreenPrimary
import br.edu.uea.passanorte.ui.theme.AppSurface
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import br.edu.uea.passanorte.R
import br.edu.uea.passanorte.Routes
import br.edu.uea.passanorte.ui.components.PassaNorteBottomBar
import br.edu.uea.passanorte.ui.components.navigateFromBottomBar
import br.edu.uea.passanorte.ui.theme.AppBackground
import br.edu.uea.passanorte.ui.theme.BodyText
import br.edu.uea.passanorte.ui.theme.CompassBrown
import br.edu.uea.passanorte.ui.theme.DividerBlue
import br.edu.uea.passanorte.ui.theme.FieldBlue
import br.edu.uea.passanorte.ui.theme.GreenPrimary
import br.edu.uea.passanorte.ui.theme.NavyText
import br.edu.uea.passanorte.ui.viewmodels.RouteWithProgress
import br.edu.uea.passanorte.ui.viewmodels.RoutesViewModel

@Composable
fun MinhasRotasScreen(navController: NavHostController) {
    val viewModel: RoutesViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.refresh() }
    val revision by viewModel.rewardRevision.collectAsStateWithLifecycle()
    LaunchedEffect(revision, state.loading, state.working) {
        if (!state.loading && !state.working) viewModel.refreshForRevision(revision)
    }

    val inProgress = state.routes.filter { it.enrollment?.status == "in_progress" }
    val available = state.routes.filter { it.enrollment == null && it.route?.isActive == true }
    val completed = state.routes.filter { it.completed }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Header()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = AppLanguage.text(R.string.ui_minhas_rotas),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 36.sp,
                    color = NavyText
                )
                state.feedback?.let { Text(it, color = NavyText) }
                state.pendingRewards.forEachIndexed { index, operation ->
                    TextButton(
                        onClick = { viewModel.retryReward(operation) },
                        enabled = !state.working && !state.loading,
                    ) { Text(AppLanguage.text(R.string.ui_credito_pendente_tentar_novamente, index + 1)) }
                }
                state.errorMessage?.let { message ->
                    Text(
                        text = message,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = CompassBrown,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                if (state.loading && state.routes.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = GreenPrimary)
                    }
                } else {
                    val showEmpty = state.errorMessage == null
                    val actionsEnabled = !state.loading && !state.working
                    val openRoute: (RouteWithProgress) -> Unit = { item ->
                        item.enrollment?.let { enrollment ->
                            if (item.completed) {
                                navController.navigate(Routes.conclusao(enrollment.routeId))
                            } else {
                                enrollment.pending.firstOrNull()?.let { point ->
                                    navController.navigate(Routes.detalhe(point))
                                }
                            }
                        }
                    }
                    RouteSection(
                        title = AppLanguage.text(R.string.ui_rotas_disponiveis_para_inscricao),
                        items = available,
                        emptyMessage = AppLanguage.text(R.string.ui_nenhuma_rota_disponivel_para_inscricao),
                        showEmpty = showEmpty,
                        actionsEnabled = actionsEnabled,
                        onOpen = openRoute,
                        onEnroll = viewModel::enroll,
                        onWithdraw = viewModel::withdraw,
                    )
                    RouteSection(
                        title = AppLanguage.text(R.string.ui_rotas_em_andamento),
                        items = inProgress,
                        emptyMessage = AppLanguage.text(R.string.ui_voce_ainda_nao_tem_rotas_em_andamento),
                        showEmpty = showEmpty,
                        actionsEnabled = actionsEnabled,
                        onOpen = openRoute,
                        onEnroll = viewModel::enroll,
                        onWithdraw = viewModel::withdraw,
                    )
                    Spacer(Modifier.height(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = AppLanguage.text(R.string.ui_historico),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = NavyText,
                        )
                        val visits = state.history.filter { it.touristSpotId != null }
                        if (completed.isEmpty() && visits.isEmpty() && showEmpty) {
                            Text(AppLanguage.text(R.string.ui_historico_vazio), fontSize = 14.sp, color = BodyText)
                        }
                        completed.forEach { item ->
                            RotaCard(
                                item = item,
                                onClick = { openRoute(item) },
                                onEnroll = viewModel::enroll,
                                onWithdraw = viewModel::withdraw,
                                actionsEnabled = false,
                            )
                        }
                        visits.forEach { visit ->
                            val spotId = visit.touristSpotId ?: return@forEach
                            ProgressoRotaCard(
                                name = state.spotNames[spotId] ?: AppLanguage.text(R.string.ui_ponto_visitado),
                                totalPoints = 1,
                                visitedCount = 1,
                                statusLabel = AppLanguage.text(R.string.ui_visita_registrada_2),
                                statusColor = GreenPrimary,
                                onOpen = { navController.navigate(Routes.detalhe(spotId)) },
                                leadingIcon = Icons.Rounded.Place,
                                subtitle = visit.occurredAt?.take(10)?.split('-')?.reversed()?.joinToString("/"),
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
        PassaNorteBottomBar(currentRoute = Routes.MINHAS_ROTAS) { route ->
            navController.navigateFromBottomBar(route)
        }
    }
}

@Composable
private fun Header() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .background(AppBackground.copy(alpha = 0.9f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        androidx.compose.foundation.Image(
            painter = painterResource(R.drawable.logo_passanorte),
            contentDescription = "PassaNorte",
            modifier = Modifier.size(36.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = "PassaNorte",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 16.sp,
                color = NavyText
            )
            Text(
                text = AppLanguage.text(R.string.ui_minhas_rotas),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                color = GreenPrimary
            )
        }
    }
}

@Composable
private fun RouteSection(
    title: String,
    items: List<RouteWithProgress>,
    emptyMessage: String,
    showEmpty: Boolean,
    actionsEnabled: Boolean,
    onOpen: (RouteWithProgress) -> Unit,
    onEnroll: (String) -> Unit,
    onWithdraw: (String) -> Unit,
) {
    Spacer(Modifier.height(20.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = NavyText)
        if (items.isEmpty() && showEmpty) {
            Text(emptyMessage, fontSize = 14.sp, color = BodyText)
        }
        items.forEach { item ->
            RotaCard(
                item = item,
                onClick = { onOpen(item) },
                onEnroll = onEnroll,
                onWithdraw = onWithdraw,
                actionsEnabled = actionsEnabled,
            )
        }
    }
}

@Composable
private fun RotaCard(
    item: RouteWithProgress,
    onClick: () -> Unit,
    onEnroll: (String) -> Unit,
    onWithdraw: (String) -> Unit,
    actionsEnabled: Boolean,
) {
    val enrolled = item.enrollment != null
    val statusLabel = when {
        item.completed -> AppLanguage.text(R.string.ui_concluida)
        enrolled -> AppLanguage.text(R.string.ui_visitas_pendentes)
        else -> AppLanguage.text(R.string.ui_inscricao_disponivel)
    }
    val statusColor = when {
        item.completed -> GreenPrimary
        enrolled -> CompassBrown
        else -> BodyText
    }
    ProgressoRotaCard(
        name = item.route?.name ?: item.enrollment?.routeName ?: AppLanguage.text(R.string.ui_rota),
        totalPoints = item.totalPoints,
        visitedCount = item.visitedCount,
        statusLabel = statusLabel,
        statusColor = statusColor,
        onOpen = onClick.takeIf { enrolled },
        onEnroll = item.route?.id?.takeIf { !enrolled && actionsEnabled }?.let { id -> { onEnroll(id) } },
        onWithdraw = item.enrollment?.routeId?.takeIf { actionsEnabled }?.let { id -> { onWithdraw(id) } },
    )
}

@Composable
private fun ProgressoRotaCard(
    name: String,
    totalPoints: Int,
    visitedCount: Int?,
    statusLabel: String,
    statusColor: Color,
    onOpen: (() -> Unit)? = null,
    onEnroll: (() -> Unit)? = null,
    onWithdraw: (() -> Unit)? = null,
    leadingIcon: ImageVector = Icons.Rounded.Route,
    subtitle: String? = null,
) {
    val fracao = if (totalPoints > 0) {
        ((visitedCount ?: 0).toFloat() / totalPoints).coerceIn(0f, 1f)
    } else 0f

    Surface(
        shape = RoundedCornerShape(32.dp),
        color = AppSurface,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .then(onOpen?.let { Modifier.clickable(onClick = it) } ?: Modifier)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = FieldBlue,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        leadingIcon,
                        contentDescription = null,
                        tint = GreenPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 24.sp,
                        color = NavyText
                    )
                    Text(
                        text = subtitle ?: when {
                            visitedCount == null -> AppLanguage.text(R.string.ui_progresso_indisponivel)
                            totalPoints == 1 -> AppLanguage.text(R.string.ui_1_ponto_visitado, visitedCount)
                            else -> AppLanguage.text(R.string.ui_pontos_visitados, visitedCount, totalPoints)
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 16.sp,
                        color = BodyText
                    )
                }
                Icon(
                    Icons.Rounded.Map,
                    contentDescription = null,
                    tint = CompassBrown,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .background(DividerBlue, RoundedCornerShape(50))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(fracao)
                        .height(10.dp)
                        .background(GreenPrimary, RoundedCornerShape(50))
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp,
                    color = statusColor,
                    modifier = Modifier.weight(1f)
                )
                if (onWithdraw != null) {
                    TextButton(onClick = onWithdraw) { Text(AppLanguage.text(R.string.ui_desistir_da_rota)) }
                }
                if (onEnroll != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GreenPrimary,
                        modifier = Modifier.clickable(onClick = onEnroll)
                    ) {
                        Text(
                            text = AppLanguage.text(R.string.ui_inscrever_se_na_rota),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 16.sp,
                            letterSpacing = 0.5.sp,
                            color = OnGreenPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
