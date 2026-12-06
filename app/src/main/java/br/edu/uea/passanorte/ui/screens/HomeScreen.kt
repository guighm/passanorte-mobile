package br.edu.uea.passanorte.ui.screens

import br.edu.uea.passanorte.ui.components.AttractionHistoryText
import br.edu.uea.passanorte.ui.localizedName
import br.edu.uea.passanorte.AppLanguage
import br.edu.uea.passanorte.ui.theme.GreenDeep
import br.edu.uea.passanorte.ui.theme.DividerBlue
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import br.edu.uea.passanorte.ui.theme.OnSun
import br.edu.uea.passanorte.ui.theme.Sun
import br.edu.uea.passanorte.ui.theme.HeroBrush
import br.edu.uea.passanorte.ui.theme.River
import br.edu.uea.passanorte.ui.theme.OnGreenPrimary
import br.edu.uea.passanorte.ui.theme.AppSurface
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import br.edu.uea.passanorte.data.EventOut
import br.edu.uea.passanorte.data.TouristSpot
import br.edu.uea.passanorte.ui.viewmodels.HomeViewModel
import coil.compose.AsyncImage
import br.edu.uea.passanorte.R
import br.edu.uea.passanorte.Routes
import br.edu.uea.passanorte.ui.components.PassaNorteBottomBar
import br.edu.uea.passanorte.ui.components.navigateFromBottomBar
import br.edu.uea.passanorte.ui.theme.AppBackground
import br.edu.uea.passanorte.ui.theme.BodyText
import br.edu.uea.passanorte.ui.theme.FieldBlue
import br.edu.uea.passanorte.ui.theme.GreenPrimary
import br.edu.uea.passanorte.ui.theme.LogoRing
import br.edu.uea.passanorte.ui.theme.Mint
import br.edu.uea.passanorte.ui.theme.NavyText

private val EventGreen = Color(0xFF00855D)
private val NightOverlay = Color(0xFF153825)
private val CardOverlay = Color(0xD9104552)


private data class Ponto(
    val spotId: String = "",
    val imageRes: Int? = null,
    val imageUrl: String? = null,
    val categoria: String,
    val distancia: String,
    val nota: String,
    val avaliacoes: String,
    val nome: String,
    val status: String,
    val statusBg: Color,
    val statusDot: Color,
    val statusText: Color,
    val descricao: String,
    val rodape: String,
    val rodapeIcon: ImageVector
)

@Composable
private fun TouristSpot.toPonto(distancia: String?): Ponto = Ponto(
    spotId = id,
    imageRes = R.drawable.ponto_teatro,
    imageUrl = imageUrl,
    categoria = categories.firstOrNull()?.localizedName() ?: AppLanguage.text(R.string.ui_ponto_turistico_2),
    distancia = distancia ?: AppLanguage.text(R.string.ui_toque_para_explorar),
    nota = "",
    avaliacoes = "",
    nome = name,
    status = spotStatusLabel(status),
    statusBg = if (status == "open") Mint else MaterialTheme.colorScheme.errorContainer,
    statusDot = if (status == "open") GreenPrimary else Color(0xFFBA1A1A),
    statusText = if (status == "open") GreenDeep else MaterialTheme.colorScheme.onErrorContainer,
    descricao = description,
    rodape = categories.joinToString(" • ") { it.localizedName() }.ifEmpty { AppLanguage.text(R.string.ui_ponto_turistico_de_manaus) },
    rodapeIcon = Icons.Rounded.Explore
)

@Composable
fun HomeScreen(navController: NavHostController) {
    val viewModel: HomeViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    val requestLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.reloadSpots()
    }
    LaunchedEffect(Unit) { viewModel.refresh() }

    var filtroSelecionado by rememberSaveable { mutableStateOf(0) }
    val categoryIds = listOf<String?>(null) + state.categories.map { it.id }
    val filtros = listOf(AppLanguage.text(R.string.ui_todos)) + state.categories.map { it.localizedName() }
    if (filtroSelecionado > filtros.lastIndex) filtroSelecionado = 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 88.dp, bottom = 120.dp)
        ) {
            SaldoGuaranas(state.balance?.balance)
            Spacer(Modifier.height(16.dp))
            SearchBar(state.query) { viewModel.onQueryChange(it) }
            FilterChips(filtros, filtroSelecionado) {
                filtroSelecionado = it
                viewModel.onSelectCategory(categoryIds.getOrNull(it))
            }
            EventAgenda(state.events) { navController.navigate(Routes.detalhe(it)) }
            SectionHeader()
            TextButton(onClick = { requestLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }) {
                Text(AppLanguage.text(R.string.ui_usar_minha_localizacao))
            }
            when {
                state.loadingSpots -> Text(AppLanguage.text(R.string.ui_carregando_pontos), modifier = Modifier.padding(horizontal = 16.dp))
                state.errorMessage != null -> {
                    Text(state.errorMessage.orEmpty(), modifier = Modifier.padding(horizontal = 16.dp))
                    TextButton(onClick = { viewModel.reloadSpots() }) { Text(AppLanguage.text(R.string.ui_tentar_novamente)) }
                }
                state.spots.isEmpty() -> Text(AppLanguage.text(R.string.ui_nenhum_ponto_encontrado), modifier = Modifier.padding(horizontal = 16.dp))
            }
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                state.spots.forEach { spot ->
                    val ponto = spot.toPonto(state.distances[spot.id])
                    PontoCard(ponto) { navController.navigate(Routes.detalhe(ponto.spotId)) }
                }
            }
        }
        Header(Modifier.align(Alignment.TopCenter)) { navController.navigate(Routes.NOTIFICATIONS) }
        Box(Modifier.align(Alignment.BottomCenter)) {
            PassaNorteBottomBar(currentRoute = Routes.HOME) { route ->
            navController.navigateFromBottomBar(route)
        }
        }
    }
}

@Composable
private fun Header(modifier: Modifier = Modifier, onNotifications: () -> Unit) {
    Surface(
        color = AppBackground.copy(alpha = 0.9f),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 16.dp),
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
                    text = AppLanguage.text(R.string.ui_descoberta),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp,
                    color = GreenPrimary
                )
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clickable(onClick = onNotifications),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.NotificationsNone,
                    contentDescription = AppLanguage.text(R.string.ui_notificacoes),
                    tint = NavyText,
                    modifier = Modifier.size(20.dp)
                )

            }
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clickable { },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.profile_marina),
                    contentDescription = AppLanguage.text(R.string.ui_perfil),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .border(2.dp, DividerBlue, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun SaldoGuaranas(saldo: Long?) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        color = AppSurface,
        shadowElevation = 1.dp,
    ) {
        Column(Modifier.background(HeroBrush).padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.a6_balance_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
            )
            Text(
                text = when (saldo) {
                    null -> stringResource(R.string.a6_balance_unavailable)
                    1L -> stringResource(R.string.a6_one_guarana)
                    else -> stringResource(R.string.a6_guaranas, saldo)
                },
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun SearchBar(value: String, onQueryChange: (String) -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = LogoRing,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 8.dp)
        ) {
            Icon(
                Icons.Rounded.Search,
                contentDescription = null,
                tint = BodyText,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(12.dp))
            BasicTextField(
                value = value,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    letterSpacing = 0.25.sp,
                    color = BodyText
                ),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                text = AppLanguage.text(R.string.ui_buscar_pontos_turisticos_rotas_eventos),
                                fontSize = 14.sp,
                                letterSpacing = 0.25.sp,
                                color = BodyText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        inner()
                    }
                },
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = CircleShape,
                modifier = Modifier
                    .size(32.dp)
                    .clickable { },
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = AppLanguage.text(R.string.ui_filtrar),
                        tint = NavyText,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChips(
    filtros: List<String>,
    selecionado: Int,
    onSelect: (Int) -> Unit
) {
    val chipIcons = listOf(
        Icons.Rounded.ConfirmationNumber,
        Icons.Rounded.Water,
        Icons.Rounded.AccountBalance,
        Icons.Rounded.Restaurant,
        Icons.Rounded.Schedule
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        filtros.forEachIndexed { index, filtro ->
            val ativo = index == selecionado
            Surface(
                shape = RoundedCornerShape(50),
                color = if (ativo) LogoRing else FieldBlue,
                modifier = Modifier.clickable { onSelect(index) }
            ) {
                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        chipIcons[index],
                        contentDescription = null,
                        tint = if (ativo) MaterialTheme.colorScheme.onSecondaryContainer else River,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = filtro,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp,
                        color = if (ativo) MaterialTheme.colorScheme.onSecondaryContainer else BodyText
                    )
                }
            }
        }
    }
}

@Composable
private fun EventAgenda(events: List<EventOut>, onOpenSpot: (String) -> Unit) {
    if (events.isEmpty()) {
        Text(AppLanguage.text(R.string.ui_nenhum_evento_programado_2), modifier = Modifier.padding(horizontal = 16.dp))
        return
    }

    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var detailsId by rememberSaveable { mutableStateOf<String?>(null) }
    val index = events.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
    val selected = events[index]

    EventCard(selected) { detailsId = selected.id }
    if (events.size > 1) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { selectedId = events[index - 1].id }, enabled = index > 0) {
                Text(AppLanguage.text(R.string.ui_anterior))
            }
            Text(AppLanguage.text(R.string.ui_evento_de, index + 1, events.size))
            TextButton(onClick = { selectedId = events[index + 1].id }, enabled = index < events.lastIndex) {
                Text(AppLanguage.text(R.string.ui_proximo))
            }
        }
    }

    events.firstOrNull { it.id == detailsId }?.let { event ->
        AlertDialog(
            onDismissRequest = { detailsId = null },
            text = {
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    EventoDetalheCard(event)
                }
            },
            confirmButton = {
                TextButton(onClick = { detailsId = null }) { Text(AppLanguage.text(R.string.ui_fechar)) }
            },
            dismissButton = {
                event.touristSpotId?.let { spotId ->
                    TextButton(onClick = {
                        detailsId = null
                        onOpenSpot(spotId)
                    }) { Text(AppLanguage.text(R.string.ui_ver_local)) }
                }
            },
        )
    }
}

@Composable
private fun EventCard(evento: EventOut, onOpen: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp)
            .heightIn(min = 176.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(HeroBrush)
    ) {
        Image(
            painter = painterResource(R.drawable.evento_festival),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.2f,
            modifier = Modifier.matchParentSize(),
        )
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(formatEventDay(evento), color = Color.White, fontSize = 12.sp)
            Text(
                text = evento.title ?: AppLanguage.text(R.string.ui_evento),
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
            Button(
                onClick = onOpen,
                colors = ButtonDefaults.buttonColors(containerColor = Sun, contentColor = OnSun),
            ) {
                Text(AppLanguage.text(R.string.ui_ver_evento))
            }
        }
    }
}

@Composable
private fun SectionHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = AppLanguage.text(R.string.ui_explorar_pontos_turisticos),
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold,
                color = NavyText
            )
            Text(
                text = AppLanguage.text(R.string.ui_confira_os_pontos_disponiveis_para_visita),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                color = BodyText
            )
        }
        Spacer(Modifier.width(12.dp))
        Surface(
            shape = CircleShape,
            color = LogoRing,
            modifier = Modifier
                .size(36.dp)
                .clickable { },
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = NavyText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun PontoCard(ponto: Ponto, onExplorar: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = AppSurface,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onExplorar() }
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(192.dp)
            ) {
                if (ponto.imageUrl != null) {
                    AsyncImage(
                        model = ponto.imageUrl,
                        contentDescription = ponto.nome,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(ponto.imageRes ?: R.drawable.ponto_teatro),
                        contentDescription = ponto.nome,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.5f to Color.Transparent,
                                1f to CardOverlay
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .padding(12.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AppSurface
                    ) {
                        Text(
                            text = ponto.categoria,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 16.sp,
                            letterSpacing = 0.5.sp,
                            color = NavyText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = AppSurface,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .size(40.dp)
                        .clickable { }
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.FavoriteBorder,
                            contentDescription = AppLanguage.text(R.string.ui_favoritar),
                            tint = NavyText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = AppBackground,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = ponto.distancia,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                            color = AppBackground
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AppSurface
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = null,
                                tint = Color(0xFFFFC846),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = ponto.nota,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                color = NavyText
                            )
                            Text(
                                text = ponto.avaliacoes,
                                fontSize = 11.sp,
                                letterSpacing = 0.5.sp,
                                color = BodyText
                            )
                        }
                    }
                }
            }
            Column(Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ponto.statusBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(ponto.statusDot)
                            )
                            Text(
                                text = ponto.status,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 16.sp,
                                letterSpacing = 0.5.sp,
                                color = ponto.statusText
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = ponto.nome,
                    fontSize = 24.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = NavyText
                )
                Spacer(Modifier.height(4.dp))
                AttractionHistoryText(ponto.descricao) { description ->
                    Text(
                        text = description,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        letterSpacing = 0.25.sp,
                        color = BodyText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(28.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            ponto.rodapeIcon,
                            contentDescription = null,
                            tint = BodyText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = ponto.rodape,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                            color = BodyText
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GreenPrimary,
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .height(40.dp)
                            .clickable { onExplorar() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = AppLanguage.text(R.string.ui_explorar_ponto),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.5.sp,
                                color = OnGreenPrimary
                            )
                            Icon(
                                Icons.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = OnGreenPrimary,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatEventDay(evento: EventOut): String = try {
    val startsAt = evento.startsAt ?: evento.occursAt ?: return AppLanguage.text(R.string.ui_agendado)
    val zone = java.time.ZoneId.of("America/Manaus")
    val parsed = java.time.OffsetDateTime.parse(startsAt).atZoneSameInstant(zone)
    val now = java.time.LocalDate.now(zone)
    val day = parsed.toLocalDate()
    if (day == now) {
        AppLanguage.text(R.string.ui_hoje_02dh, parsed.toLocalTime().hour)
    } else {
        day.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM", AppLanguage.locale())).uppercase()
    }
} catch (_: Exception) {
    AppLanguage.text(R.string.ui_agendado)
}
