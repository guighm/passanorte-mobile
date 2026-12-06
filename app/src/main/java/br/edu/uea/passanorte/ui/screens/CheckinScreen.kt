package br.edu.uea.passanorte.ui.screens

import br.edu.uea.passanorte.ui.localizedName
import br.edu.uea.passanorte.AppLanguage
import br.edu.uea.passanorte.ui.theme.OnSun
import br.edu.uea.passanorte.ui.theme.Sun
import br.edu.uea.passanorte.ui.theme.AppSurface
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import br.edu.uea.passanorte.ui.location.GpsLocator
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import br.edu.uea.passanorte.R
import br.edu.uea.passanorte.Routes
import br.edu.uea.passanorte.data.Enrollment
import br.edu.uea.passanorte.data.TouristSpotDetail
import br.edu.uea.passanorte.data.VisitResult
import br.edu.uea.passanorte.ui.components.PassaNorteBottomBar
import br.edu.uea.passanorte.ui.components.navigateFromBottomBar
import br.edu.uea.passanorte.ui.location.FixedPosition
import br.edu.uea.passanorte.ui.theme.AppBackground
import br.edu.uea.passanorte.ui.theme.BodyText
import br.edu.uea.passanorte.ui.theme.CompassBrown
import br.edu.uea.passanorte.ui.theme.DividerBlue
import br.edu.uea.passanorte.ui.theme.FieldBlue
import br.edu.uea.passanorte.ui.theme.GreenPrimary
import br.edu.uea.passanorte.ui.theme.LogoRing
import br.edu.uea.passanorte.ui.theme.Mint
import br.edu.uea.passanorte.ui.theme.MutedText
import br.edu.uea.passanorte.ui.theme.NavyText
import br.edu.uea.passanorte.ui.viewmodels.CheckinUiState
import br.edu.uea.passanorte.ui.viewmodels.CheckinViewModel
import coil.compose.AsyncImage

private val OnlineGreen = Color(0xFF00855D)
private val DarkOverlay = Color(0xFF104552)
private val OutOfPerimeter = Color(0xFFB45309)
private val RejectionAmber = Color(0xFFFFF3E0)
private val RejectionAmberText = Color(0xFF92400E)
private val ErrorRed = Color(0xFFFEE2E2)
private val ErrorRedText = Color(0xFF991B1B)

@Composable
fun CheckinScreen(navController: NavHostController, spotId: String?) {
    val viewModel: CheckinViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val requestLocation = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPosition()
    }

    LaunchedEffect(spotId) {
        if (spotId != null) viewModel.load(spotId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            Header()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                SubHeader(
                    state = state,
                    onVoltar = { navController.popBackStack() },
                )
                TituloSection()
                LocationCard(
                    spot = state.spot,
                    position = state.position,
                    locating = state.locating,
                    distanceM = state.distanceM,
                    inside = state.inside,
                )
                TextButton(
                    onClick = {
                        if (GpsLocator.hasPrecisePermission(context)) {
                            viewModel.refreshPosition()
                        } else {
                            requestLocation.launch(arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ))
                        }
                    },
                    enabled = state.spot != null && !state.submitting && !state.locating,
                ) {
                    Text(stringResource(R.string.a6_checkin_refresh_location))
                }
                ValidationModule(
                    spot = state.spot,
                    position = state.position,
                    locating = state.locating,
                    submitting = state.submitting,
                    result = state.result,
                )
                state.locationMessage?.let {
                    Text(it, color = BodyText, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
                state.result?.let { result ->
                    val message = when (result.rewardStatus) {
                        "pending" -> stringResource(R.string.a6_checkin_reward_pending)
                        "confirmed" -> result.balance?.let { stringResource(R.string.a6_checkin_reward_confirmed, it) }
                            ?: stringResource(R.string.a6_checkin_reward_confirmed_no_balance)
                        else -> null
                    }
                    message?.let { Text(it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
                }
                state.affectedRoutes.forEach { route -> ProgressCard(route) }
                state.newCompletions.forEach { route ->
                    TextButton(onClick = { navController.navigate(Routes.conclusao(route.routeId)) }) {
                        Text(AppLanguage.text(R.string.ui_rota_concluida_2, route.routeName))
                    }
                }
                ErrorCards(
                    rejectedMessage = state.rejectedMessage,
                    errorMessage = state.errorMessage,
                )
                ActionButtons(
                    enabled = state.position != null && !state.submitting && state.result == null,
                    submitting = state.submitting,
                    onConfirmar = viewModel::submitCheckin,
                    canSavePoint = state.spot != null && !state.savingPoint,
                    onSavePoint = {
                        viewModel.savePointToRoutes {
                            navController.navigate(Routes.MINHAS_ROTAS) {
                                popUpTo(Routes.HOME)
                                launchSingleTop = true
                            }
                        }
                    },
                )
            }
        }
        PassaNorteBottomBar(currentRoute = "") { route ->
            navController.navigateFromBottomBar(route)
        }
    }
}

private fun formatDistance(distance: Double?): String = when {
    distance == null -> "—"
    distance >= 1000 -> String.format(AppLanguage.locale(), "%.1f km", distance / 1000)
    else -> "${distance.toInt()} m"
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
                letterSpacing = (-0.4).sp,
                color = NavyText
            )
            Text(
                text = AppLanguage.text(R.string.ui_perfil),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                color = GreenPrimary
            )
        }
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(DividerBlue)
                .padding(2.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.profile_marina),
                contentDescription = AppLanguage.text(R.string.ui_perfil),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun SubHeader(state: CheckinUiState, onVoltar: () -> Unit) {
    val hasGps = state.position != null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable(onClick = onVoltar)
        ) {
            Icon(
                Icons.Rounded.ArrowBack,
                contentDescription = null,
                tint = GreenPrimary,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = AppLanguage.text(R.string.ui_voltar_ao_ponto),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 20.sp,
                letterSpacing = 0.1.sp,
                color = GreenPrimary
            )
        }
        Spacer(Modifier.weight(1f))
        Surface(
            shape = RoundedCornerShape(50),
            color = DividerBlue,
            shadowElevation = 1.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (hasGps) Icons.Rounded.GpsFixed else Icons.Rounded.GpsOff,
                    contentDescription = null,
                    tint = if (hasGps) BodyText else MutedText,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (hasGps) {
                        val accuracy = state.position?.accuracyM
                        if (accuracy != null) AppLanguage.text(R.string.ui_gps_ativo_m, accuracy.toInt()) else AppLanguage.text(R.string.ui_gps_ativo)
                    } else {
                        if (state.locating) AppLanguage.text(R.string.ui_buscando_sinal) else AppLanguage.text(R.string.ui_sem_localizacao)
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 16.sp,
                    letterSpacing = (-0.275).sp,
                    color = if (hasGps) BodyText else MutedText
                )
            }
        }
    }
}

@Composable
private fun TituloSection() {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = AppLanguage.text(R.string.ui_check_in_de_visitacao),
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 36.sp,
            letterSpacing = (-0.7).sp,
            color = NavyText
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = AppLanguage.text(R.string.ui_confirme_sua_localizacao_para_registrar_a_visita),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.25.sp,
            color = BodyText
        )
    }
}

@Composable
private fun LocationCard(
    spot: TouristSpotDetail?,
    position: FixedPosition?,
    locating: Boolean,
    distanceM: Double?,
    inside: Boolean,
) {
    val category = spot?.categories?.firstOrNull()?.localizedName()
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = AppSurface,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            ) {
                if (spot?.imageUrl != null) {
                    AsyncImage(
                        model = spot.imageUrl,
                        contentDescription = spot.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.checkin_hero),
                        contentDescription = spot?.name ?: AppLanguage.text(R.string.ui_ponto_turistico),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    DarkOverlay.copy(alpha = 0.2f),
                                    DarkOverlay.copy(alpha = 0.8f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (category != null) AppLanguage.text(R.string.ui_ponto_turistico_4, category.uppercase()) else AppLanguage.text(R.string.ui_ponto_turistico_3),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 16.sp,
                            letterSpacing = 0.55.sp,
                            color = Mint
                        )
                        Text(
                            text = spot?.name ?: AppLanguage.text(R.string.ui_carregando_ponto),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 27.5.sp,
                            color = Color.White
                        )
                        Text(
                            text = spot?.address ?: "",
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            letterSpacing = 0.25.sp,
                            color = DividerBlue.copy(alpha = 0.9f)
                        )
                    }
                    Icon(
                        Icons.Rounded.Navigation,
                        contentDescription = null,
                        tint = Mint,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Surface(color = FieldBlue) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(if (position != null) OnlineGreen.copy(alpha = 0.2f) else MutedText.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (position != null) Icons.Rounded.GpsFixed else Icons.Rounded.GpsOff,
                            contentDescription = null,
                            tint = if (position != null) OnlineGreen else MutedText,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = when {
                                locating -> AppLanguage.text(R.string.ui_buscando_sinal_de_gps)
                                position == null -> AppLanguage.text(R.string.ui_sem_localizacao)
                                inside -> AppLanguage.text(R.string.ui_dentro_do_perimetro_seguro)
                                else -> AppLanguage.text(R.string.ui_fora_do_perimetro_seguro)
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 16.sp,
                            letterSpacing = 0.5.sp,
                            color = when {
                                position == null -> MutedText
                                inside -> GreenPrimary
                                else -> OutOfPerimeter
                            }
                        )
                        if (position != null) {
                            Text(
                                text = buildAnnotatedString {
                                    append(AppLanguage.text(R.string.ui_raio_de_validacao_m, spot?.toleranceRadiusM ?: 100))
                                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = if (inside) NavyText else OutOfPerimeter)) {
                                        append(AppLanguage.text(R.string.ui_voce_esta_a, formatDistance(distanceM)))
                                    }
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 16.sp,
                                letterSpacing = 0.5.sp,
                                color = BodyText
                            )
                        } else {
                            Text(
                                text = AppLanguage.text(R.string.ui_ative_o_gps_e_aguarde_um_fix),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 16.sp,
                                letterSpacing = 0.5.sp,
                                color = MutedText
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when {
                            position == null -> MutedText.copy(alpha = 0.1f)
                            inside -> GreenPrimary.copy(alpha = 0.1f)
                            else -> OutOfPerimeter.copy(alpha = 0.12f)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            position == null -> MutedText
                                            inside -> GreenPrimary
                                            else -> OutOfPerimeter
                                        }
                                    )
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = when {
                                    locating -> AppLanguage.text(R.string.ui_aguardando)
                                    position == null -> AppLanguage.text(R.string.ui_indisponivel)
                                    inside -> AppLanguage.text(R.string.ui_pronto)
                                    else -> AppLanguage.text(R.string.ui_fora_do_perimetro)
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 16.sp,
                                letterSpacing = 0.5.sp,
                                color = when {
                                    position == null -> MutedText
                                    inside -> GreenPrimary
                                    else -> OutOfPerimeter
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ValidationModule(
    spot: TouristSpotDetail?,
    position: FixedPosition?,
    locating: Boolean,
    submitting: Boolean,
    result: VisitResult?,
) {
    val success = result?.status == "validated"
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = AppSurface,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 32.dp, y = (-32).dp)
                    .size(176.dp)
                    .clip(CircleShape)
                    .background(FieldBlue.copy(alpha = 0.24f))
            )
            Column(Modifier.padding(16.dp)) {
                // Stage 1: telemetria GPS ao vivo
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = FieldBlue.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Mint.copy(alpha = 0.4f))
                                .border(1.dp, GreenPrimary.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (submitting) {
                                CircularProgressIndicator(
                                    color = GreenPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    if (position != null) Icons.Rounded.GpsFixed else Icons.Rounded.GpsOff,
                                    contentDescription = null,
                                    tint = if (position != null) GreenPrimary else MutedText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = when {
                                        position != null -> AppLanguage.text(R.string.ui_geofencing_ativo)
                                        locating -> AppLanguage.text(R.string.ui_buscando_gps)
                                        else -> AppLanguage.text(R.string.ui_sem_localizacao_2)
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 16.sp,
                                    letterSpacing = 0.5.sp,
                                    color = if (position != null) GreenPrimary else MutedText
                                )
                                Spacer(Modifier.width(6.dp))
                                if (position != null) {
                                    Text(
                                        text = "%.4f, %.4f".format(position.latitude, position.longitude),
                                        fontSize = 10.sp,
                                        lineHeight = 15.sp,
                                        letterSpacing = (-0.5).sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = BodyText
                                    )
                                }
                            }
                            Text(
                                text = when {
                                    submitting -> AppLanguage.text(R.string.ui_registrando_visita)
                                    locating -> AppLanguage.text(R.string.ui_aguardando_sinal_de_gps_para_validar_a)
                                    position == null -> AppLanguage.text(R.string.ui_atualize_a_localizacao_para_validar_a_presenca)
                                    result?.alreadyVisited == true -> AppLanguage.text(R.string.ui_visita_ja_registrada)
                                    success -> AppLanguage.text(R.string.ui_visita_registrada)
                                    else -> AppLanguage.text(R.string.ui_validando_presenca_no_perimetro_m_via_gps, spot?.toleranceRadiusM ?: 100)
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 16.sp,
                                letterSpacing = 0.25.sp,
                                color = NavyText
                            )
                        }
                    }
                }

            }
        }
    }
}

@Composable
private fun ErrorCards(rejectedMessage: String?, errorMessage: String?) {
    if (rejectedMessage != null) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = RejectionAmber,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.GpsOff,
                    contentDescription = null,
                    tint = RejectionAmberText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = rejectedMessage,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 17.sp,
                    letterSpacing = 0.1.sp,
                    color = RejectionAmberText
                )
            }
        }
    }
    if (errorMessage != null) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ErrorRed,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = ErrorRedText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = errorMessage,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 17.sp,
                    letterSpacing = 0.1.sp,
                    color = ErrorRedText
                )
            }
        }
    }
}

@Composable
private fun ProgressCard(route: Enrollment) {
    val total = route.visited.size + route.pending.size
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = AppSurface,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Rounded.Leaderboard,
                        contentDescription = null,
                        tint = GreenPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = route.routeName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 24.sp,
                        letterSpacing = 0.15.sp,
                        color = NavyText
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = GreenPrimary.copy(alpha = 0.1f)
                ) {
                    Text(
                        text = AppLanguage.text(R.string.ui_concluido, route.percent.toInt()),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 16.sp,
                        letterSpacing = 0.5.sp,
                        color = GreenPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = route.routeName,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 16.sp,
                    letterSpacing = 0.5.sp,
                    color = NavyText,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = AppLanguage.text(R.string.ui_de_pontos_visitados, route.visited.size, total),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 16.sp,
                    letterSpacing = 0.5.sp,
                    color = BodyText
                )
            }
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(LogoRing)
            ) {
                // Figma 1:1912: fill com inset de 2px (altura 6px) e largura conforme percent
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 2.dp)
                        .fillMaxWidth((route.percent / 100.0).toFloat().coerceIn(0.02f, 1f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(GreenPrimary)
                )
            }
            Spacer(Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = FieldBlue
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Flag,
                        contentDescription = null,
                        tint = GreenPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (route.pending.isEmpty()) AppLanguage.text(R.string.ui_rota_concluida) else AppLanguage.text(R.string.ui_proximo_destino),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 16.sp,
                            letterSpacing = 0.5.sp,
                            color = NavyText
                        )
                        Text(
                            text = if (route.pending.isEmpty()) {
                                AppLanguage.text(R.string.ui_todos_os_pontos_desta_rota_foram_visitados)
                            } else {
                                AppLanguage.text(R.string.ui_faltam_ponto_s_para_concluir_a_rota, route.pending.size)
                            },
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            letterSpacing = 0.25.sp,
                            color = BodyText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionButtons(
    enabled: Boolean,
    submitting: Boolean,
    onConfirmar: () -> Unit,
    canSavePoint: Boolean,
    onSavePoint: () -> Unit,
) {
    val actionText = if (enabled) OnSun else BodyText
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = if (enabled) Sun else FieldBlue,
            shadowElevation = if (enabled) 2.dp else 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clickable(enabled = enabled, role = Role.Button, onClick = onConfirmar),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (submitting) {
                        CircularProgressIndicator(
                            color = actionText,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Approval,
                            contentDescription = null,
                            tint = actionText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(if (submitting) R.string.a6_checkin_submitting else R.string.a6_checkin_confirm),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.sp,
                        letterSpacing = 0.1.sp,
                        color = actionText
                    )
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = LogoRing,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clickable(enabled = canSavePoint, onClick = onSavePoint),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Map,
                        contentDescription = null,
                        tint = NavyText,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = AppLanguage.text(R.string.ui_salvar_ponto_em_minhas_rotas),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.sp,
                        letterSpacing = 0.1.sp,
                        color = NavyText
                    )
                }
            }
        }
    }
}
