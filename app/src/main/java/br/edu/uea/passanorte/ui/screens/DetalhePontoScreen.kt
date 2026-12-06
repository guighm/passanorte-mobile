package br.edu.uea.passanorte.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Approval
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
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
import br.edu.uea.passanorte.ui.theme.MutedText
import br.edu.uea.passanorte.ui.theme.NavyText
import br.edu.uea.passanorte.ui.viewmodels.SpotDetailViewModel
import coil.compose.AsyncImage
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Orange = Color(0xFFFE932C)
private val OrangeDarkText = Color(0xFF663500)
private val BlueLink = Color(0xFF006194)
private val MintSoft = Color(0x4D68DBA9)
private val MintSoft30 = Color(0x4D68DBA9)
private val ErrorRed = Color(0xFF93000A)

private val DIAS_SEMANA = listOf(
    "Domingo", "Segunda-feira", "Terça-feira", "Quarta-feira",
    "Quinta-feira", "Sexta-feira", "Sábado"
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
    valor == null -> "Preço não informado"
    valor == 0.0 -> "Entrada gratuita"
    else -> "Ingresso: " + String.format(Locale("pt", "BR"), "R$ %,.2f", valor)
}

internal fun spotStatusLabel(status: String): String = when (status) {
    "open" -> "Aberto"
    "temporarily_closed" -> "Fechado temporariamente"
    "permanently_closed" -> "Fechado permanentemente"
    else -> "Status não informado"
}

private fun janelaTexto(janela: ScheduleWindow): String = when {
    janela.allDay -> "Aberto 24 h"
    janela.opensAt != null && janela.closesAt != null -> "${janela.opensAt} às ${janela.closesAt}"
    else -> "Horário não informado"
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
                text = "Ponto turístico não encontrado.",
                fontSize = 13.sp,
                color = ErrorRed,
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
                        text = state.errorMessage ?: "Não foi possível carregar este ponto.",
                        fontSize = 13.sp,
                        color = ErrorRed,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    TextButton(onClick = { viewModel.load(spotId) }) { Text("Tentar novamente") }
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
                    HorariosCard(spot)
                    ComoChegarSection(spot.latitude, spot.longitude, spot.mapsUrl)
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
                        0f to Color(0xFF213145).copy(alpha = 0.55f),
                        0.5f to Color.Transparent,
                        1f to Color(0xB30B1C30)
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
                    contentDescription = "Voltar",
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
                        contentDescription = "Favoritar",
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
                        contentDescription = "Compartilhar",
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
                        color = Color(0xE6F8F9FF)
                    ) {
                        Text(
                            text = categoria.name,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 16.sp,
                            color = NavyText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (visited) GreenPrimary else Orange,
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Approval,
                            contentDescription = null,
                            tint = if (visited) Color(0xFF002114) else OrangeDarkText,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (visited) "Carimbo coletado ✓" else "Vale Carimbo",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 16.sp,
                            color = if (visited) Color(0xFF002114) else OrangeDarkText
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
        color = Color.White,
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
                            .background(MintSoft30),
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
                            text = "Selo Presencial",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 24.sp,
                            color = NavyText
                        )
                        Text(
                            text = "Aproxime-se para validar sua presença",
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
                        text = "Disponível",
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
                color = GreenPrimary,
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
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Marcar Presença com GPS",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.sp,
                        color = Color.White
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
        color = Color.White,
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
                text = "Horários de funcionamento",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = NavyText,
            )
            if (byDay.isEmpty()) {
                Text("Horários não informados.", color = BodyText)
            } else {
                Text("Fuso: ${spot.timezone}", fontSize = 12.sp, color = BodyText)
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
                                        Text("Sem horário cadastrado", fontSize = 14.sp, color = BodyText)
                                    } else {
                                        windows.forEach { window ->
                                            Text(janelaTexto(window), fontSize = 14.sp, color = BlueLink)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (spot.status != "open") {
                    Text("A condição de fechamento prevalece sobre a agenda cadastrada.", fontSize = 12.sp, color = BodyText)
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
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        TextButton(onClick = { failed = runCatching { handler.openUri(mapsUrl) }.isFailure }) {
            Text("Abrir no mapa")
        }
        TextButton(enabled = !openingDirections, onClick = {
            openingDirections = true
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
        }) {
            Text("Traçar trajeto no Google Maps")
        }
        Text("O trajeto segue as vias do mapa. O check-in mede a distância em linha reta.")
        if (failed) Text("Não foi possível abrir o Google Maps ou o navegador.")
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
                text = "História & Arquitetura",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 24.sp,
                letterSpacing = 0.15.sp,
                color = NavyText
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = descricao,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = BodyText
        )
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
                    text = "Programação & Eventos",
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
                text = "Nenhum evento programado",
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
        color = Color.White,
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
                        text = evento.title ?: "Evento",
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
                                text = "Início: $quando",
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = BodyText
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (gratuito) Color(0xFFFFDCC3) else MintSoft
                ) {
                    Text(
                        text = formatarPreco(evento.ticketPrice),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 16.sp,
                        color = if (gratuito) Color(0xFF2F1500) else Color(0xFF002114),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            if (fim != null) {
                Text("Término: $fim", fontSize = 12.sp, color = BodyText)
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
