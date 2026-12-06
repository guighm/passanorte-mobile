package br.edu.uea.passanorte.ui.screens

import br.edu.uea.passanorte.ui.components.AttractionHistoryText
import br.edu.uea.passanorte.ui.localizedName
import br.edu.uea.passanorte.AppLanguage
import br.edu.uea.passanorte.ui.theme.GreenDeep
import br.edu.uea.passanorte.ui.theme.AppError
import br.edu.uea.passanorte.ui.theme.RiverText
import br.edu.uea.passanorte.ui.theme.OnSun
import br.edu.uea.passanorte.ui.theme.Sun
import br.edu.uea.passanorte.ui.theme.AppSurface
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import br.edu.uea.passanorte.ui.location.GpsLocator
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import android.net.Uri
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import br.edu.uea.passanorte.R
import br.edu.uea.passanorte.Routes
import br.edu.uea.passanorte.data.EventOut
import br.edu.uea.passanorte.data.ScheduleWindow
import br.edu.uea.passanorte.data.TouristSpotDetail
import br.edu.uea.passanorte.ui.components.PassaNorteBottomBar
import br.edu.uea.passanorte.ui.components.navigateFromBottomBar
import br.edu.uea.passanorte.ui.theme.AppBackground
import br.edu.uea.passanorte.ui.theme.BodyText
import br.edu.uea.passanorte.ui.theme.DividerBlue
import br.edu.uea.passanorte.ui.theme.FieldBlue
import br.edu.uea.passanorte.ui.theme.GreenPrimary
import br.edu.uea.passanorte.ui.theme.Mint
import br.edu.uea.passanorte.ui.theme.NavyText
import br.edu.uea.passanorte.ui.viewmodels.SpotDetailViewModel
import coil.compose.AsyncImage
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale




private val DIAS_SEMANA get() = listOf(
    AppLanguage.text(R.string.ui_domingo), AppLanguage.text(R.string.ui_segunda_feira), AppLanguage.text(R.string.ui_terca_feira), AppLanguage.text(R.string.ui_quarta_feira),
    AppLanguage.text(R.string.ui_quinta_feira), AppLanguage.text(R.string.ui_sexta_feira), AppLanguage.text(R.string.ui_sabado)
)

private val HERO_FALLBACK = R.drawable.detalhe_hero

private fun formatarData(iso: String?, timezone: String): String? {
    val value = iso ?: return null
    return runCatching {
        OffsetDateTime.parse(value).atZoneSameInstant(ZoneId.of(timezone))
            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
    }.getOrNull()
}

private fun formatarPreco(valor: Double?): String = when {
    valor == null -> AppLanguage.text(R.string.ui_preco_nao_informado)
    valor == 0.0 -> AppLanguage.text(R.string.ui_entrada_gratuita)
    else -> AppLanguage.text(R.string.ui_ingresso) + String.format(Locale("pt", "BR"), "R$ %,.2f", valor)
}

internal fun spotStatusLabel(status: String): String = when (status) {
    "open" -> AppLanguage.text(R.string.ui_aberto)
    "temporarily_closed" -> AppLanguage.text(R.string.ui_fechado_temporariamente)
    "permanently_closed" -> AppLanguage.text(R.string.ui_fechado_permanentemente)
    else -> AppLanguage.text(R.string.ui_status_nao_informado)
}

private fun janelaTexto(janela: ScheduleWindow): String = when {
    janela.allDay -> AppLanguage.text(R.string.ui_aberto_24_h)
    janela.opensAt != null && janela.closesAt != null -> AppLanguage.text(R.string.ui_as, janela.opensAt, janela.closesAt)
    else -> AppLanguage.text(R.string.ui_horario_nao_informado)
}

@Composable
fun DetalhePontoScreen(navController: NavHostController, spotId: String?) {
    if (spotId == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = AppLanguage.text(R.string.ui_ponto_turistico_nao_encontrado),
                fontSize = 13.sp,
                color = AppError,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        return
    }

    val viewModel: SpotDetailViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(spotId) { viewModel.load(spotId) }

    var favoritado by rememberSaveable { mutableStateOf(false) }

    when {
        state.loading && state.spot == null ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppBackground),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        state.spot == null ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppBackground),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = state.errorMessage ?: AppLanguage.text(R.string.ui_nao_foi_possivel_carregar_este_ponto),
                        fontSize = 13.sp,
                        color = AppError,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    TextButton(onClick = { viewModel.load(spotId) }) { Text(AppLanguage.text(R.string.ui_tentar_novamente)) }
                }
            }
        else -> {
            val spot = state.spot ?: return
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
                    HeroSection(
                        spot = spot,
                        visited = state.visited,
                        favoritado = favoritado,
                        onToggleFavorito = { favoritado = !favoritado },
                        onBack = { navController.popBackStack() }
                    )
                    TitleBlock(spot)
                    if (spot.status == "open") {
                        CheckinCard { navController.navigate(Routes.checkin(spot.id)) }
                    }
                    ComoChegarSection(spot.latitude, spot.longitude, spot.mapsUrl)
                    HorariosCard(spot)
                    HistoriaSection(spot.description)
                    EventosSection(spot.events, spot.timezone)
                    Spacer(Modifier.height(16.dp))
                }
                PassaNorteBottomBar(currentRoute = Routes.DETALHE) { route ->
                    navController.navigateFromBottomBar(route)
                }
            }
        }
    }
}

@Composable
private fun HeroSection(
    spot: TouristSpotDetail,
    visited: Boolean,
    favoritado: Boolean,
    onToggleFavorito: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
    ) {
        AsyncImage(
            model = spot.imageUrl,
            contentDescription = spot.name,
            contentScale = ContentScale.Crop,
            error = painterResource(HERO_FALLBACK),
            fallback = painterResource(HERO_FALLBACK),
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xFF153825).copy(alpha = 0.75f),
                        0.5f to Color.Transparent,
                        1f to Color(0xE6104552)
                    )
                )
        )
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0x59FFFFFF),
                modifier = Modifier
                    .size(40.dp)
                    .clickable { onBack() },
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = AppLanguage.text(R.string.ui_voltar),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = CircleShape,
                    color = Color(0x59FFFFFF),
                    modifier = Modifier
                        .size(40.dp)
                        .clickable { onToggleFavorito() },
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        if (favoritado) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = AppLanguage.text(R.string.ui_favoritar),
                        tint = if (favoritado) Color(0xFFE5484D) else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0x59FFFFFF),
                    modifier = Modifier
                        .size(40.dp)
                        .clickable { },
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = AppLanguage.text(R.string.ui_compartilhar),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                }
            }
        }
        // Badges bottom
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                spot.categories.take(1).forEach { categoria ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AppSurface
                    ) {
                        Text(
                            text = categoria.localizedName(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 16.sp,
                            color = NavyText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                if (visited) {
                    Surface(shape = RoundedCornerShape(50), color = Mint) {
                        Text(
                            text = AppLanguage.text(R.string.ui_visita_registrada_2),
                            fontSize = 11.sp,
                            color = NavyText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TitleBlock(spot: TouristSpotDetail) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = spot.name,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.55).sp,
            color = NavyText
        )
        Spacer(Modifier.height(2.dp))
        if (spot.address != null) {
            Text(
                text = spot.address,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
                color = BodyText
            )
        }
    }
}

@Composable
private fun CheckinCard(onCheckin: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = AppSurface,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Mint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.GpsFixed,
                            contentDescription = null,
                            tint = GreenPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = AppLanguage.text(R.string.ui_check_in_presencial),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 24.sp,
                            color = NavyText
                        )
                        Text(
                            text = AppLanguage.text(R.string.ui_aproxime_se_para_validar_sua_presenca),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            letterSpacing = 0.5.sp,
                            color = BodyText
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = DividerBlue
                ) {
                    Text(
                        text = AppLanguage.text(R.string.ui_disponivel),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 16.sp,
                        color = GreenPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = Sun,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable { onCheckin() },
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.GpsFixed,
                        contentDescription = null,
                        tint = OnSun,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = AppLanguage.text(R.string.ui_marcar_presenca_com_gps),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.sp,
                        color = OnSun
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun HorariosCard(spot: TouristSpotDetail) {
    val statusColor = if (spot.status == "open") GreenPrimary else BodyText
    val byDay = spot.schedule.groupBy { it.dayOfWeek }
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = AppSurface,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = spotStatusLabel(spot.status),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = statusColor,
            )
            Text(
                text = AppLanguage.text(R.string.ui_horarios_de_funcionamento),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = NavyText,
            )
            if (byDay.isEmpty()) {
                Text(AppLanguage.text(R.string.ui_horarios_nao_informados), color = BodyText)
            } else {
                Text(AppLanguage.text(R.string.ui_fuso, spot.timezone), fontSize = 12.sp, color = BodyText)
                Surface(shape = RoundedCornerShape(16.dp), color = FieldBlue) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (day in (1..6).toList() + 0) {
                            val windows = byDay[day].orEmpty().sortedBy { it.opensAt }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    DIAS_SEMANA[day],
                                    modifier = Modifier.weight(1f),
                                    fontSize = 14.sp,
                                    color = NavyText,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.End,
                                ) {
                                    if (windows.isEmpty()) {
                                        Text(AppLanguage.text(R.string.ui_sem_horario_cadastrado), fontSize = 14.sp, color = BodyText)
                                    } else {
                                        windows.forEach { window ->
                                            Text(janelaTexto(window), fontSize = 14.sp, color = RiverText)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (spot.status != "open") {
                    Text(AppLanguage.text(R.string.ui_a_condicao_de_fechamento_prevalece_sobre_a), fontSize = 12.sp, color = BodyText)
                }
            }
        }
    }
}

@Composable
private fun ComoChegarSection(latitude: Double, longitude: Double, directionsUrl: String) {
    val mapsUrl = Uri.parse("https://www.google.com/maps/search/").buildUpon()
        .appendQueryParameter("api", "1")
        .appendQueryParameter("query", "$latitude,$longitude")
        .build().toString()
    val handler = LocalUriHandler.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var openingDirections by remember { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val actionModifier = Modifier.fillMaxWidth().heightIn(min = 60.dp)
    val actionShape = RoundedCornerShape(16.dp)
    val actionPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Button(
            onClick = { failed = runCatching { handler.openUri(mapsUrl) }.isFailure },
            modifier = actionModifier,
            shape = actionShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.secondaryContainer,
                contentColor = colors.onSecondaryContainer,
            ),
            contentPadding = actionPadding,
        ) {
            Box(
                modifier = Modifier.size(36.dp).background(colors.secondary, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Place, contentDescription = null, tint = colors.onSecondary)
            }
            Spacer(Modifier.width(12.dp))
            Text(AppLanguage.text(R.string.ui_abrir_no_mapa), modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
        }
        Button(
            enabled = !openingDirections,
            onClick = {
                openingDirections = true
                failed = false
                scope.launch {
                    try {
                        val position = withTimeoutOrNull(2_000) { GpsLocator.current(context) }
                        val url = position?.let {
                            Uri.parse(directionsUrl).buildUpon()
                                .appendQueryParameter("origin", "${it.latitude},${it.longitude}")
                                .build().toString()
                        } ?: directionsUrl
                        failed = runCatching { handler.openUri(url) }.isFailure
                    } finally {
                        openingDirections = false
                    }
                }
            },
            modifier = actionModifier,
            shape = actionShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
                disabledContainerColor = colors.surfaceVariant,
                disabledContentColor = colors.onSurfaceVariant,
            ),
            contentPadding = actionPadding,
        ) {
            Box(
                modifier = Modifier.size(36.dp).background(
                    if (openingDirections) colors.surface else colors.onPrimary,
                    RoundedCornerShape(12.dp),
                ),
                contentAlignment = Alignment.Center,
            ) {
                if (openingDirections) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = colors.onSurfaceVariant,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(Icons.Rounded.Directions, contentDescription = null, tint = colors.primary)
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(AppLanguage.text(R.string.ui_tracar_trajeto_no_google_maps), modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
        }
        Text(
            AppLanguage.text(R.string.ui_o_trajeto_segue_as_vias_do_mapa),
            fontSize = 16.sp,
            lineHeight = 24.sp,
            color = BodyText,
        )
        if (failed) Text(AppLanguage.text(R.string.ui_nao_foi_possivel_abrir_o_google_maps), color = AppError)
    }
}

@Composable
private fun HistoriaSection(descricao: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.HistoryEdu,
                contentDescription = null,
                tint = NavyText,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = AppLanguage.text(R.string.ui_historia_arquitetura),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 24.sp,
                letterSpacing = 0.15.sp,
                color = NavyText
            )
        }
        Spacer(Modifier.height(8.dp))
        AttractionHistoryText(descricao)
    }
}

@Composable
private fun EventosSection(eventos: List<EventOut>, timezone: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Event,
                    contentDescription = null,
                    tint = NavyText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = AppLanguage.text(R.string.ui_programacao_eventos),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 24.sp,
                    letterSpacing = 0.15.sp,
                    color = NavyText
                )
            }
        }
        if (eventos.isEmpty()) {
            Text(
                text = AppLanguage.text(R.string.ui_nenhum_evento_programado),
                fontSize = 12.sp,
                letterSpacing = 0.5.sp,
                color = BodyText
            )
        } else {
            eventos.forEach { evento -> EventoDetalheCard(evento, timezone) }
        }
    }
}

@Composable
internal fun EventoDetalheCard(evento: EventOut, timezone: String = "America/Manaus") {
    val quando = formatarData(evento.startsAt ?: evento.occursAt, timezone)
    val fim = formatarData(evento.endsAt, timezone)
    val gratuito = evento.ticketPrice == 0.0
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = AppSurface,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = evento.title ?: AppLanguage.text(R.string.ui_evento),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 24.sp,
                        color = NavyText
                    )
                    if (quando != null) {
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = BodyText,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = AppLanguage.text(R.string.ui_inicio, quando),
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = BodyText
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (gratuito) Color(0xFFFFDCC3) else Mint
                ) {
                    Text(
                        text = formatarPreco(evento.ticketPrice),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 16.sp,
                        color = if (gratuito) Color(0xFF2F1500) else GreenDeep,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            if (fim != null) {
                Text(AppLanguage.text(R.string.ui_termino, fim), fontSize = 12.sp, color = BodyText)
            }
            Text(
                text = evento.description,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = BodyText
            )
        }
    }
}
