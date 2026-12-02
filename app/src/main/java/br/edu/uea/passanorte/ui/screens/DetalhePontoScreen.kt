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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material.icons.rounded.Air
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import br.edu.uea.passanorte.ui.theme.AppBackground
import br.edu.uea.passanorte.ui.theme.BodyText
import br.edu.uea.passanorte.ui.theme.DividerBlue
import br.edu.uea.passanorte.ui.theme.FieldBlue
import br.edu.uea.passanorte.ui.theme.GreenPrimary
import br.edu.uea.passanorte.ui.theme.MutedText
import br.edu.uea.passanorte.ui.theme.NavyText
import br.edu.uea.passanorte.ui.viewmodels.SpotDetailViewModel
import coil.compose.AsyncImage
import java.time.LocalDateTime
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

private fun formatarData(iso: String?): String? {
    if (iso.isNullOrEmpty()) return null
    val clean = iso.removeSuffix("Z").substringBefore('.')
    return try {
        LocalDateTime.parse(clean)
            .format(DateTimeFormatter.ofPattern("dd/MM HH:mm"))
    } catch (e: Exception) {
        null
    }
}

private fun formatarPreco(valor: Double?): String = when {
    valor == null || valor <= 0.0 -> "Entrada gratuita"
    else -> "Ingresso: " + String.format(Locale("pt", "BR"), "R$ %,.2f", valor)
}

private fun janelaTexto(j: ScheduleWindow): String = when {
    j.allDay -> "Aberto 24h"
    j.opensAt != null && j.closesAt != null -> "${j.opensAt} às ${j.closesAt}"
    else -> "Fechado"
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
                Text(
                    text = state.errorMessage ?: "Não foi possível carregar este ponto.",
                    fontSize = 13.sp,
                    color = ErrorRed,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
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
                    CheckinCard { navController.navigate(Routes.checkin(spot.id)) }
                    HorariosCard(spot)
                    ComoChegarSection()
                    HistoriaSection(spot.description)
                    EventosSection(spot.events)
                    Spacer(Modifier.height(16.dp))
                }
                PassaNorteBottomBar(currentRoute = Routes.DETALHE) { route ->
                    navController.navigate(route) {
                        popUpTo(Routes.HOME) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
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
    val aberto = spot.status == "open"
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp)) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(
                                    (if (aberto) GreenPrimary else MutedText).copy(alpha = 0.25f)
                                )
                        )
                        Box(
                            Modifier
                                .size(8.dp)
                                .align(Alignment.Center)
                                .clip(CircleShape)
                                .background(if (aberto) GreenPrimary else MutedText)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (aberto) "Aberto agora" else "Fechado",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 24.sp,
                        letterSpacing = 0.15.sp,
                        color = if (aberto) GreenPrimary else MutedText
                    )
                }
            }
            if (spot.schedule.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = FieldBlue
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        spot.schedule
                            .sortedBy { it.dayOfWeek % 7 }
                            .forEach { janela ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = NavyText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = DIAS_SEMANA.getOrNull(
                                                janela.dayOfWeek % 7
                                            ) ?: "",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            lineHeight = 20.sp,
                                            letterSpacing = 0.5.sp,
                                            color = NavyText
                                        )
                                    }
                                    Text(
                                        text = janelaTexto(janela),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 20.sp,
                                        letterSpacing = 0.5.sp,
                                        color = BlueLink
                                    )
                                }
                            }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FeatureChip(icon = { Icon(Icons.Rounded.Accessibility, null, tint = BodyText, modifier = Modifier.size(16.dp)) }, label = "Acessibilidade\nTotal", modifier = Modifier.weight(1f))
                FeatureChip(icon = { Icon(Icons.Rounded.Air, null, tint = BodyText, modifier = Modifier.size(16.dp)) }, label = "Climatizado", modifier = Modifier.weight(1f))
                FeatureChip(icon = { Icon(Icons.Rounded.HistoryEdu, null, tint = BodyText, modifier = Modifier.size(16.dp)) }, label = "Sem Flash", modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun FeatureChip(icon: @Composable () -> Unit, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = FieldBlue,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            icon()
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                lineHeight = 13.75.sp,
                letterSpacing = 0.5.sp,
                color = BodyText,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ComoChegarSection() {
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
                    Icons.Rounded.Navigation,
                    contentDescription = null,
                    tint = NavyText,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Como Chegar (Atalhos Rápidos)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 24.sp,
                    letterSpacing = 0.15.sp,
                    color = NavyText
                )
            }
            Text(
                text = "Ao vivo",
                fontSize = 11.sp,
                letterSpacing = 0.5.sp,
                color = BodyText
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TransportCard(icon = { Icon(Icons.Rounded.Navigation, null, tint = BlueLink, modifier = Modifier.size(17.dp)) }, nome = "Maps", detalhe = "1,2 km • 5m", modifier = Modifier.weight(1f))
            TransportCard(icon = { Text("🚗", fontSize = 17.sp) }, nome = "Uber", detalhe = "~R$ 14 (4m)", modifier = Modifier.weight(1f))
            TransportCard(icon = { Text("🚕", fontSize = 17.sp) }, nome = "99 Pop", detalhe = "~R$ 12 (Perto)", modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun TransportCard(
    icon: @Composable () -> Unit,
    nome: String,
    detalhe: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = Color.White,
        shadowElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = DividerBlue,
                modifier = Modifier.size(40.dp),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                icon()
            }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = nome,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 16.sp,
                color = NavyText
            )
            Text(
                text = detalhe,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = BodyText
            )
        }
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
private fun EventosSection(eventos: List<EventOut>) {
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
            eventos.forEach { evento -> EventoDetalheCard(evento) }
        }
    }
}

@Composable
private fun EventoDetalheCard(evento: EventOut) {
    val quando = formatarData(evento.startsAt ?: evento.occursAt)
    val gratuito = evento.ticketPrice == null || evento.ticketPrice <= 0.0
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
                                text = quando,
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
            Text(
                text = evento.description,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = BodyText
            )
        }
    }
}
