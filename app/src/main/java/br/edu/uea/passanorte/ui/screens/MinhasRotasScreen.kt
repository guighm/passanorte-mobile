package br.edu.uea.passanorte.ui.screens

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
                    text = "Minhas Rotas",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 36.sp,
                    color = NavyText
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Acompanhe seu progresso nas rotas oficiais de Manaus.",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = BodyText
                )
                Spacer(Modifier.height(16.dp))
                Text("Saldo: ${state.balance?.let { "$it guaranás" } ?: "indisponível"}", color = NavyText)
                state.feedback?.let { Text(it, color = NavyText) }
                state.pendingRewards.forEachIndexed { index, operation ->
                    TextButton(
                        onClick = { viewModel.retryReward(operation) },
                        enabled = !state.working && !state.loading,
                    ) { Text("Crédito pendente ${index + 1} · Tentar novamente") }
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
                        title = "Rotas em andamento",
                        items = inProgress,
                        emptyMessage = "Você ainda não tem rotas em andamento.",
                        showEmpty = showEmpty,
                        actionsEnabled = actionsEnabled,
                        onOpen = openRoute,
                        onEnroll = viewModel::enroll,
                        onWithdraw = viewModel::withdraw,
                    )
                    RouteSection(
                        title = "Rotas disponíveis para inscrição",
                        items = available,
                        emptyMessage = "Nenhuma rota disponível para inscrição.",
                        showEmpty = showEmpty,
                        actionsEnabled = actionsEnabled,
                        onOpen = openRoute,
                        onEnroll = viewModel::enroll,
                        onWithdraw = viewModel::withdraw,
                    )
                    RouteSection(
                        title = "Histórico de rotas",
                        items = completed,
                        emptyMessage = "Você ainda não concluiu nenhuma rota.",
                        showEmpty = showEmpty,
                        actionsEnabled = actionsEnabled,
                        onOpen = openRoute,
                        onEnroll = viewModel::enroll,
                        onWithdraw = viewModel::withdraw,
                    )
                }
                if (state.savedPoints.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Text("Pontos salvos", fontWeight = FontWeight.SemiBold, color = NavyText)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.savedPoints.forEach { point ->
                            val visited = state.validatedSpotIds?.contains(point.id)
                            ProgressoRotaCard(
                                name = point.name,
                                totalPoints = 1,
                                visitedCount = visited?.let { if (it) 1 else 0 },
                                statusLabel = when (visited) {
                                    true -> "Concluída"
                                    false -> "Visita pendente"
                                    null -> "Presença indisponível"
                                },
                                statusColor = if (visited == true) GreenPrimary else CompassBrown,
                                onOpen = { navController.navigate(Routes.detalhe(point.id)) },
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
                Spacer(Modifier.height(20.dp))
                Text("Histórico de visitas", fontWeight = FontWeight.SemiBold, color = NavyText)
                if (state.history.isEmpty() && !state.loading && state.errorMessage == null) {
                    Text("Nenhuma visita registrada.", color = BodyText)
                }
                state.history.forEach { visit ->
                    val spotId = visit.touristSpotId
                    if (spotId != null) {
                        TextButton(onClick = { navController.navigate(Routes.detalhe(spotId)) }) {
                            val name = state.spotNames[spotId] ?: "Ponto visitado"
                            val date = visit.occurredAt?.take(10)?.split('-')?.reversed()?.joinToString("/")
                            Text(listOfNotNull(name, date).joinToString(" · "))
                        }
                    }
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
            modifier = Modifier.size(width = 59.dp, height = 32.dp)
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
                text = "Minhas Rotas",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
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
        item.completed -> "Concluída"
        enrolled -> "Visitas pendentes"
        else -> "Inscrição disponível"
    }
    val statusColor = when {
        item.completed -> GreenPrimary
        enrolled -> CompassBrown
        else -> BodyText
    }
    ProgressoRotaCard(
        name = item.route?.name ?: item.enrollment?.routeName ?: "Rota",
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
) {
    val fracao = if (totalPoints > 0) {
        ((visitedCount ?: 0).toFloat() / totalPoints).coerceIn(0f, 1f)
    } else 0f

    Surface(
        shape = RoundedCornerShape(32.dp),
        color = Color.White,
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
                        Icons.Rounded.Route,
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
                        text = if (visitedCount == null) "Progresso indisponível"
                        else if (totalPoints == 1) "$visitedCount/1 ponto visitado"
                        else "$visitedCount/$totalPoints pontos visitados",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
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
                    TextButton(onClick = onWithdraw) { Text("Desistir da rota") }
                }
                if (onEnroll != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GreenPrimary,
                        modifier = Modifier.clickable(onClick = onEnroll)
                    ) {
                        Text(
                            text = "Inscrever-se na rota",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 16.sp,
                            letterSpacing = 0.5.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
