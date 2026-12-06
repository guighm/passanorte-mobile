package br.edu.uea.passanorte.ui.screens

import br.edu.uea.passanorte.AppLanguage
import br.edu.uea.passanorte.ui.theme.AppError
import br.edu.uea.passanorte.ui.theme.OnGreenPrimary
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsBoat
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.font.FontWeight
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
import br.edu.uea.passanorte.ui.theme.LogoRing
import br.edu.uea.passanorte.ui.theme.NavyText
import br.edu.uea.passanorte.ui.viewmodels.ChatMessage
import br.edu.uea.passanorte.ui.viewmodels.ChatViewModel

private val OnlineGreen = Color(0xFF00855D)
private val Orange = Color(0xFFFE932C)

private val GreenTint @Composable get() = GreenPrimary.copy(alpha = 0.1f)
private val TimeText @Composable get() = BodyText
private val PlaceholderText @Composable get() = BodyText


@Composable
fun GuiaIaScreen(navController: NavHostController) {
    var mensagem by rememberSaveable { mutableStateOf("") }

    val chatViewModel: ChatViewModel = viewModel()
    val state by chatViewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { chatViewModel.start() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        ChatHeader()
        SubHeader()
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (!state.conversationLoaded) {
                ConnectionBanner(
                    errorMessage = state.errorMessage,
                    onRetry = { chatViewModel.start() }
                )
            }
            ChatBody(
                messages = state.messages,
                onSend = { chatViewModel.send(it) }
            )
        }
        InputBar(
            texto = mensagem,
            onTextoChange = { mensagem = it },
            sending = state.sending,
            errorMessage = state.errorMessage.takeIf { state.conversationLoaded },
            onSend = { content ->
                chatViewModel.send(content)
                mensagem = ""
            }
        )
        PassaNorteBottomBar(currentRoute = Routes.GUIA_IA) { route ->
            navController.navigateFromBottomBar(route)
        }
    }
}

@Composable
private fun ChatHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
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
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
                color = GreenPrimary
            )
        }
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier.size(44.dp),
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

@Composable
private fun SubHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                Surface(
                    shape = CircleShape,
                    color = OnlineGreen,
                    shadowElevation = 1.dp,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.SmartToy,
                            contentDescription = AppLanguage.text(R.string.ui_guia_ia),
                            tint = OnGreenPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Orange,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 2.dp, y = 2.dp)
                        .size(16.dp)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(9.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = AppLanguage.text(R.string.ui_guia_ia_passanorte),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 24.sp,
                        letterSpacing = 0.15.sp,
                        color = NavyText
                    )
                    Spacer(Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GreenTint
                    ) {
                        Text(
                            text = "v2.4",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 16.sp,
                            letterSpacing = 0.5.sp,
                            color = GreenPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(OnlineGreen)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = AppLanguage.text(R.string.ui_online_especialista_amazonico),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 16.sp,
                        letterSpacing = 0.5.sp,
                        color = BodyText
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clickable { },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = AppLanguage.text(R.string.ui_limpar_historico),
                        tint = NavyText,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clickable { },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = AppLanguage.text(R.string.ui_opcoes_do_assistente),
                        tint = NavyText,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
        // Banner sutil de contexto do viajante
        Surface(
            shape = RoundedCornerShape(50),
            color = LogoRing
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Person,
                    contentDescription = null,
                    tint = BodyText,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = buildAnnotatedString {
                        append(AppLanguage.text(R.string.ui_baseado_no_seu_perfil))
                        withStyle(SpanStyle(color = NavyText)) {
                            append(AppLanguage.text(R.string.ui_ecoturismo_historia_e_gastronomia))
                        }
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 16.sp,
                    letterSpacing = 0.5.sp,
                    color = BodyText
                )
            }
        }
    }
}

@Composable
private fun ChatBody(
    messages: List<ChatMessage>,
    onSend: (String) -> Unit
) {
    val listState = rememberLazyListState()

    // Rola para a última mensagem sempre que a conversa cresce.
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp)
    ) {
        if (messages.isEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    IaBubble(
                        texto = AppLanguage.text(R.string.ui_ola_marina_sou_seu_guia_ia_de),
                        hora = AppLanguage.text(R.string.ui_agora)
                    )
                    SugestoesRapidas(onSend = onSend)
                }
            }
        }
        items(messages) { message ->
            if (message.role == "user") {
                UserBubble(hora = message.time, texto = message.content)
            } else {
                IaBubble(texto = message.content, hora = message.time)
            }
        }
    }
}

@Composable
private fun SugestoesRapidas(onSend: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Rounded.TipsAndUpdates,
                contentDescription = null,
                tint = BodyText,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = AppLanguage.text(R.string.ui_ideias_de_partida_rapida),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
                color = BodyText
            )
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PromptChip(AppLanguage.text(R.string.ui_roteiro_cultural_ate_r_50), Icons.Rounded.Tune) { onSend(AppLanguage.text(R.string.ui_roteiro_cultural_ate_r_50)) }
            PromptChip(AppLanguage.text(R.string.ui_passeio_de_1_dia_a_pe), Icons.Rounded.DirectionsWalk) { onSend(AppLanguage.text(R.string.ui_passeio_de_1_dia_a_pe)) }
            PromptChip(AppLanguage.text(R.string.ui_onde_comer_tacaca_perto), Icons.Rounded.Place) { onSend(AppLanguage.text(R.string.ui_onde_comer_tacaca_perto)) }
            PromptChip(AppLanguage.text(R.string.ui_trilha_com_sombra_a_tarde), Icons.Rounded.Park) { onSend(AppLanguage.text(R.string.ui_trilha_com_sombra_a_tarde)) }
        }
    }
}

@Composable
private fun IaAvatar() {
    Box(
        modifier = Modifier
            .padding(top = 4.dp)
            .size(32.dp)
            .clip(CircleShape)
            .background(GreenPrimary),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Rounded.SmartToy,
            contentDescription = null,
            tint = OnGreenPrimary,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun IaBubble(texto: String, hora: String) {
    Row(verticalAlignment = Alignment.Top) {
        IaAvatar()
        Spacer(Modifier.width(8.dp))
        Column {
            Surface(
                shape = RoundedCornerShape(topStart = 2.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
                color = FieldBlue,
                shadowElevation = 1.dp,
                modifier = Modifier.widthIn(max = 290.dp)
            ) {
                Text(
                    text = texto,
                    fontSize = 14.sp,
                    lineHeight = 22.75.sp,
                    letterSpacing = 0.25.sp,
                    color = NavyText,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = hora,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
                color = TimeText,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
private fun UserBubble(hora: String, texto: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 2.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
                    color = GreenPrimary,
                    shadowElevation = 1.dp,
                    modifier = Modifier.widthIn(max = 300.dp)
                ) {
                    Text(
                        text = texto,
                        fontSize = 14.sp,
                        lineHeight = 22.75.sp,
                        letterSpacing = 0.25.sp,
                        color = OnGreenPrimary,
                        modifier = Modifier
                            .padding(start = 16.dp, end = 27.dp, top = 16.dp, bottom = 16.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(end = 4.dp)
                ) {
                    Text(
                        text = hora,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 16.sp,
                        letterSpacing = 0.5.sp,
                        color = TimeText
                    )
                    Icon(
                        Icons.Rounded.DoneAll,
                        contentDescription = null,
                        tint = TimeText,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(DividerBlue),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.profile_marina),
                    contentDescription = "Marina",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun PromptChip(
    texto: String,
    icone: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = LogoRing,
        shadowElevation = 1.dp,
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icone,
                contentDescription = null,
                tint = NavyText,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = texto,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
                color = NavyText
            )
        }
    }
}

@Composable
private fun ConnectionBanner(
    errorMessage: String?,
    onRetry: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = FieldBlue,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (errorMessage == null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = GreenPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.a6_guide_connecting),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.25.sp,
                        color = BodyText
                    )
                }
            }
            errorMessage?.let { mensagemErro ->
                Text(
                    text = mensagemErro,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = AppError
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = LogoRing,
                    modifier = Modifier.clickable { onRetry() }
                ) {
                    Text(
                        text = stringResource(R.string.a6_guide_retry),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 16.sp,
                        letterSpacing = 0.5.sp,
                        color = GreenPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun InputBar(
    texto: String,
    onTextoChange: (String) -> Unit,
    sending: Boolean,
    errorMessage: String?,
    onSend: (String) -> Unit
) {
    Surface(
        color = AppBackground.copy(alpha = 0.95f),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).padding(bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Erro da última ação (acima do campo de entrada)
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = AppError,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            // Chips de Modificadores Rápidos de Busca
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModificadorChip(AppLanguage.text(R.string.ui_orcamento_max), Icons.Rounded.Paid) { onSend(AppLanguage.text(R.string.ui_orcamento_max)) }
                ModificadorChip(AppLanguage.text(R.string.ui_transporte_fluvial), Icons.Rounded.DirectionsBoat) { onSend(AppLanguage.text(R.string.ui_transporte_fluvial)) }
                ModificadorChip(AppLanguage.text(R.string.ui_roteiro_sem_plastico), Icons.Rounded.Eco) { onSend(AppLanguage.text(R.string.ui_roteiro_sem_plastico)) }
            }
            // Campo de Entrada
            Surface(
                shape = RoundedCornerShape(50),
                color = LogoRing
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = texto,
                        onValueChange = onTextoChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            letterSpacing = 0.25.sp,
                            color = NavyText
                        ),
                        modifier = Modifier.weight(1f)
                    ) { innerTextField ->
                        if (texto.isEmpty()) {
                            Text(
                                text = AppLanguage.text(R.string.ui_pergunte_ao_guia_ia_sobre_roteiros_locais),
                                fontSize = 14.sp,
                                letterSpacing = 0.25.sp,
                                color = PlaceholderText
                            )
                        } else {
                            innerTextField()
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clickable { },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Mic,
                            contentDescription = AppLanguage.text(R.string.ui_comando_por_voz),
                            tint = BodyText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(GreenPrimary)
                            .clickable {
                                if (!sending && texto.isNotBlank()) onSend(texto)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (sending) {
                            CircularProgressIndicator(
                                color = OnGreenPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                Icons.Rounded.Send,
                                contentDescription = AppLanguage.text(R.string.ui_enviar_mensagem),
                                tint = OnGreenPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModificadorChip(
    texto: String,
    icone: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = DividerBlue,
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                icone,
                contentDescription = null,
                tint = BodyText,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = texto,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
                color = BodyText
            )
        }
    }
}
