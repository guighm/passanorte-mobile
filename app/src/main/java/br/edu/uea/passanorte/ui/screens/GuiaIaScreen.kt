package br.edu.uea.passanorte.ui.screens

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
import androidx.compose.material.icons.rounded.NotificationsNone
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
import androidx.compose.ui.text.TextStyle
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
private val ChatDivider = Color(0xFFD3E4FE)
private val GreenTint = GreenPrimary.copy(alpha = 0.1f)
private val TimeText = BodyText.copy(alpha = 0.7f)
private val PlaceholderText = BodyText.copy(alpha = 0.6f)
private val ErrorRed = Color(0xFFB3261E)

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
            modifier = Modifier.size(width = 59.dp, height = 32.dp)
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
                text = "Perfil",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
                color = GreenPrimary
            )
        }
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(44.dp)
                .clickable { },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.NotificationsNone,
                contentDescription = "Notificações",
                tint = NavyText,
                modifier = Modifier.size(20.dp)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-10).dp, y = 10.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(CompassBrown)
            )
        }
        Box(
            modifier = Modifier.size(44.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.profile_marina),
                contentDescription = "Perfil",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .border(2.dp, ChatDivider, CircleShape)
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
                            contentDescription = "Guia IA",
                            tint = Color.White,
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
                        text = "Guia IA PassaNorte",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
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
                        text = "Online • Especialista Amazônico",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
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
                        contentDescription = "Limpar histórico",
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
                        contentDescription = "Opções do assistente",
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
                        append("Baseado no seu perfil: ")
                        withStyle(SpanStyle(color = NavyText)) {
                            append("Ecoturismo, História e Gastronomia")
                        }
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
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
                        texto = "Olá, Marina! 🌿 Sou seu Guia IA de bolso. Como posso montar seu dia perfeito em Manaus hoje? Me conte o que você procura: horários, faixa de orçamento, transporte ou ritmo do passeio!",
                        hora = "Agora"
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
                text = "Ideias de partida rápida:",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
                color = BodyText
            )
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PromptChip("Roteiro cultural até R$ 50", Icons.Rounded.Tune) { onSend("Roteiro cultural até R$ 50") }
            PromptChip("Passeio de 1 dia a pé", Icons.Rounded.DirectionsWalk) { onSend("Passeio de 1 dia a pé") }
            PromptChip("Onde comer tacacá perto", Icons.Rounded.Place) { onSend("Onde comer tacacá perto") }
            PromptChip("Trilha com sombra à tarde", Icons.Rounded.Park) { onSend("Trilha com sombra à tarde") }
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
            tint = Color.White,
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
                fontWeight = FontWeight.Medium,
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
                        color = Color.White,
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
                        fontWeight = FontWeight.Medium,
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
                    .background(ChatDivider),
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
                fontWeight = FontWeight.Medium,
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
                        fontWeight = FontWeight.Medium,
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
                    color = ErrorRed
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
                    color = ErrorRed,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            // Chips de Modificadores Rápidos de Busca
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModificadorChip("+ Orçamento max.", Icons.Rounded.Paid) { onSend("+ Orçamento max.") }
                ModificadorChip("+ Transporte fluvial", Icons.Rounded.DirectionsBoat) { onSend("+ Transporte fluvial") }
                ModificadorChip("+ Roteiro sem plástico", Icons.Rounded.Eco) { onSend("+ Roteiro sem plástico") }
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
                        textStyle = TextStyle(
                            fontSize = 14.sp,
                            letterSpacing = 0.25.sp,
                            color = NavyText
                        ),
                        modifier = Modifier.weight(1f)
                    ) { innerTextField ->
                        if (texto.isEmpty()) {
                            Text(
                                text = "Pergunte ao Guia IA sobre roteiros, locais...",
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
                            contentDescription = "Comando por voz",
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
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                Icons.Rounded.Send,
                                contentDescription = "Enviar mensagem",
                                tint = Color.White,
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
                fontWeight = FontWeight.Medium,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
                color = BodyText
            )
        }
    }
}
