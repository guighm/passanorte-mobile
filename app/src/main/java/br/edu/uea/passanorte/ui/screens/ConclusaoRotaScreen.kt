package br.edu.uea.passanorte.ui.screens

import br.edu.uea.passanorte.AppLanguage
import br.edu.uea.passanorte.ui.theme.GreenDeep
import br.edu.uea.passanorte.ui.theme.Mint
import br.edu.uea.passanorte.ui.theme.AppSurface
import android.content.Intent
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Approval
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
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
import br.edu.uea.passanorte.ui.viewmodels.ConclusaoUiState
import br.edu.uea.passanorte.ui.viewmodels.ConclusaoViewModel
import br.edu.uea.passanorte.ui.viewmodels.RouteStage



@Composable
fun ConclusaoRotaScreen(navController: NavHostController, routeId: String?) {
    if (routeId == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = AppLanguage.text(R.string.ui_nao_foi_possivel_identificar_a_rota),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = BodyText,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }
        return
    }

    val viewModel: ConclusaoViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(routeId) { viewModel.load(routeId) }

    ConclusaoContent(navController = navController, state = state)
}

@Composable
private fun ConclusaoContent(navController: NavHostController, state: ConclusaoUiState) {
    val route = state.route
    val completed = state.enrollment?.status == "completed"
    val totalPoints = route?.points?.size ?: state.stages.size
    val visitedCount = state.stages.count { it.visited }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        // Blobs decorativos de fundo
        Blob(
            Modifier
                .offset(x = (-48).dp, y = (-48).dp)
                .size(256.dp)
                .blur(48.dp),
            Color(0x4DFFDCC3)
        )
        Blob(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 64.dp, y = 192.dp)
                .size(288.dp)
                .blur(48.dp),
            Color(0x5985F8C4)
        )
        Blob(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = 384.dp)
                .size(320.dp)
                .blur(48.dp),
            Color(0x1AFE932C)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 112.dp)
        ) {
            Header()
            TopPillRow(completed = completed, onClose = { navController.popBackStack() })
            CongratsSection(state, completed, totalPoints, visitedCount)
            RewardCard(state = state, completed = completed)
            EtapasCard(stages = state.stages)
            if (state.errorMessage != null) {
                Text(
                    text = state.errorMessage ?: "",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = CompassBrown,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            ActionButtons(
                routeName = route?.name ?: state.enrollment?.routeName,
                visitedCount = visitedCount,
                totalPoints = totalPoints,
                onExplorar = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.HOME) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .background(AppBackground)
        ) {
            PassaNorteBottomBar(currentRoute = "") { route ->
                navController.navigateFromBottomBar(route)
            }
        }
    }
}

@Composable
private fun Blob(modifier: Modifier, color: Color) {
    Box(modifier.clip(CircleShape).background(color))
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
        Image(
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
                text = AppLanguage.text(R.string.ui_conclusao_da_rota),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                color = GreenPrimary
            )
        }
    }
}

@Composable
private fun TopPillRow(completed: Boolean, onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = Color(0x26FE932C),
            shadowElevation = 1.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "🎉", fontSize = 14.sp)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (completed) AppLanguage.text(R.string.ui_rota_finalizada) else AppLanguage.text(R.string.ui_rota_em_progresso),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 16.sp,
                    color = CompassBrown
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Surface(
            shape = CircleShape,
            color = DividerBlue,
            modifier = Modifier
                .size(40.dp)
                .clickable(onClick = onClose),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = AppLanguage.text(R.string.ui_fechar_resumo),
                tint = NavyText,
                modifier = Modifier.size(16.dp)
            )
        }
        }
    }
}

@Composable
private fun CongratsSection(
    state: ConclusaoUiState,
    completed: Boolean,
    totalPoints: Int,
    visitedCount: Int
) {
    val routeName = state.route?.name ?: state.enrollment?.routeName ?: AppLanguage.text(R.string.ui_sua_rota)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = GreenPrimary.copy(alpha = 0.1f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = GreenPrimary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = AppLanguage.text(R.string.ui_passanorte_conquistas),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 16.sp,
                    letterSpacing = 0.5.sp,
                    color = GreenPrimary
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (completed) AppLanguage.text(R.string.ui_parabens_desbravador) else AppLanguage.text(R.string.ui_rota_em_progresso_2),
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 36.sp,
            letterSpacing = (-0.7).sp,
            color = NavyText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = buildAnnotatedString {
                if (completed) {
                    append(AppLanguage.text(R.string.ui_voce_completou_todos_os_pontos_da_rota, totalPoints))
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = GreenPrimary)) {
                        append("\"$routeName\"")
                    }
                    append(".")
                } else {
                    append(AppLanguage.text(R.string.ui_voce_ja_visitou_de_pontos_da_rota, visitedCount, totalPoints))
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = GreenPrimary)) {
                        append("\"$routeName\"")
                    }
                    append(AppLanguage.text(R.string.ui_siga_explorando_para_concluir))
                }
            },
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.25.sp,
            color = BodyText,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
    }
}

@Composable
private fun RewardCard(state: ConclusaoUiState, completed: Boolean) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = AppSurface,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0x80FFDCC3)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.VolunteerActivism,
                        contentDescription = null,
                        tint = CompassBrown,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = AppLanguage.text(R.string.ui_recompensa_oficial),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.55.sp,
                        color = CompassBrown
                    )
                    Text(
                        text = AppLanguage.text(R.string.ui_guaranas),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 24.sp,
                        letterSpacing = 0.15.sp,
                        color = NavyText
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = FieldBlue,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (completed) {
                            AppLanguage.text(R.string.ui_guaranas_de_recompensa_da_rota, state.guaranasGained)
                        } else {
                            AppLanguage.text(R.string.ui_guaranas_ao_concluir_todos_os_pontos, state.guaranasGained)
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 26.sp,
                        color = GreenPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = AppLanguage.text(R.string.ui_saldo_atual_guaranas, state.balance),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.sp,
                        color = BodyText
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = AppLanguage.text(R.string.ui_use_seus_guaranas_em_beneficios_e_experiencias),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.25.sp,
                color = BodyText
            )
        }
    }
}

@Composable
private fun EtapasCard(stages: List<RouteStage>) {
    val visitedCount = stages.count { it.visited }
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = FieldBlue,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = AppLanguage.text(R.string.ui_pontos_da_rota, visitedCount, stages.size),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 24.sp,
                    letterSpacing = 0.15.sp,
                    color = NavyText,
                    modifier = Modifier.weight(1f)
                )
                if (stages.isNotEmpty()) {
                    Text(
                        text = AppLanguage.text(R.string.ui_completa, visitedCount * 100 / stages.size),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 16.sp,
                        letterSpacing = 0.5.sp,
                        color = GreenPrimary
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                stages.forEach { stage ->
                    EtapaRow(stage)
                }
            }
        }
    }
}

@Composable
private fun EtapaRow(stage: RouteStage) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = AppSurface,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (stage.visited) Mint else DividerBlue),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (stage.visited) Icons.Rounded.Check else Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = if (stage.visited) GreenPrimary else BodyText,
                    modifier = Modifier.size(14.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stage.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 20.sp,
                    letterSpacing = 0.1.sp,
                    color = NavyText
                )
                Text(
                    text = if (stage.visited) AppLanguage.text(R.string.ui_visitado) else AppLanguage.text(R.string.ui_pendente),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 16.sp,
                    letterSpacing = 0.5.sp,
                    color = if (stage.visited) BodyText else CompassBrown
                )
            }
            Icon(
                Icons.Rounded.Approval,
                contentDescription = null,
                tint = if (stage.visited) CompassBrown else BodyText.copy(alpha = 0.4f),
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun ActionButtons(
    routeName: String?,
    visitedCount: Int,
    totalPoints: Int,
    onExplorar: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = DividerBlue,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clickable {
                    val rota = routeName ?: AppLanguage.text(R.string.ui_minha_rota)
                    val text = AppLanguage.text(R.string.ui_acabei_de_visitar_de_pontos_da, visitedCount, totalPoints) +
                        AppLanguage.text(R.string.ui_rota_no_app_passanorte_passanorte, rota)
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(Intent.createChooser(send, null))
                },
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Share,
                    contentDescription = null,
                    tint = NavyText,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = AppLanguage.text(R.string.ui_compartilhar_minha_conquista),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 20.sp,
                    letterSpacing = 0.1.sp,
                    color = NavyText
                )
            }
        }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = Mint.copy(alpha = 0.3f),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clickable(onClick = onExplorar),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = GreenDeep,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = AppLanguage.text(R.string.ui_explorar_proxima_rota_sugerida),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 20.sp,
                    letterSpacing = 0.1.sp,
                    color = GreenDeep
                )
            }
        }
        }
    }
}
