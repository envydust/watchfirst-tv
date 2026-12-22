@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.watchfirst

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.BorderStroke
import androidx.tv.material3.Border
import com.nuvio.tv.ui.theme.watchfirst.wfPrimaryFill
import com.nuvio.tv.ui.theme.watchfirst.WfSlantShape
import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.qr.QrCodeGenerator
import com.nuvio.tv.core.watchfirst.WATCHFIRST_EMAIL
import com.nuvio.tv.core.watchfirst.WATCHFIRST_WHATSAPP
import com.nuvio.tv.core.watchfirst.watchfirstRenewalLink
import com.nuvio.tv.core.watchfirst.WatchfirstAccess
import com.nuvio.tv.core.watchfirst.WatchfirstAccessState
import com.nuvio.tv.core.watchfirst.WatchfirstGate
import com.nuvio.tv.core.watchfirst.WatchfirstRequest
import com.nuvio.tv.ui.screens.account.InputField
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.watchfirst.wfLook
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal val WatchfirstErrorText: Color @Composable get() = if (NuvioTheme.wfLook.light) Color(0xFFA3172B) else Color(0xFFFF9AA9)
internal val WatchfirstAmber: Color @Composable get() = if (NuvioTheme.wfLook.light) Color(0xFF8A5200) else Color(0xFFFFC857)
internal val WatchfirstAmberText: Color @Composable get() = if (NuvioTheme.wfLook.light) Color(0xFF5E3A00) else Color(0xFFFFDF9C)

/**
 * Everything a person without access sees on the TV: the form (typed with the remote, or filled in on the phone
 * through the QR code), the wait, the refusal and the end of the access. Focus always starts on the first target.
 */
@Composable
fun WatchfirstAccessScreen(
    access: WatchfirstAccess,
    state: WatchfirstAccessState,
    onConnected: () -> Unit,
) {
    val colors = NuvioTheme.colors
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val connected by rememberUpdatedState(onConnected)
    var offline by remember { mutableStateOf(false) }
    val gate = state.gate
    val waitingId = (gate as? WatchfirstGate.Waiting)?.request?.id

    LaunchedEffect(gate::class, waitingId, lifecycle) {
        offline = false
        if (gate is WatchfirstGate.Denied) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var round = 0
            while (true) {
                when (gate) {
                    is WatchfirstGate.Form ->
                        offline = !(if (access.state.value.pairing == null) access.openPairing() else access.poll { connected() })
                    is WatchfirstGate.Waiting -> offline = !access.poll { connected() }
                    else -> access.refreshNow()
                }
                // Quick while the owner is likely answering; calmer when the TV is left on this screen.
                val quick = gate is WatchfirstGate.Form && !offline || gate is WatchfirstGate.Waiting && round++ < 60
                delay(if (quick) 4_000L else 12_000L)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.Background)
            .background(
                Brush.radialGradient(
                    colors = listOf(colors.Secondary.copy(alpha = 0.10f), Color.Transparent),
                    radius = 1400f,
                    center = Offset(0f, 0f),
                ),
            ),
    ) {
        when (gate) {
            is WatchfirstGate.Form -> RequestForm(gate.notice, state.pairing?.pairUrl, offline, access)
            is WatchfirstGate.Waiting -> WaitingPanel(gate.request, offline, access)
            is WatchfirstGate.Denied -> DeniedPanel(access)
            is WatchfirstGate.Stopped -> StoppedPanel(gate, access)
            // Only the PC app uses this one.
            is WatchfirstGate.Checking -> Unit
        }
    }
}

/** Text and buttons on the left; on the right, what the phone camera reads. */
@Composable
private fun TvPage(title: String, body: String, side: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = NuvioTheme.colors
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 64.dp, vertical = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
            Image(
                painter = painterResource(R.drawable.app_logo_wordmark),
                contentDescription = "WATCHFIRST",
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
                modifier = Modifier.height(34.dp).width(220.dp),
            )
            Spacer(Modifier.height(22.dp))
            Text(title, color = colors.TextPrimary, fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(body, color = colors.TextSecondary, fontSize = 17.sp, lineHeight = 24.sp, modifier = Modifier.widthIn(max = 520.dp))
            Spacer(Modifier.height(20.dp))
            content()
        }
        side?.invoke()
    }
}

@Composable
private fun RequestForm(notice: String?, pairUrl: String?, offline: Boolean, access: WatchfirstAccess) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    var name by rememberSaveable { mutableStateOf(access.savedName) }
    var email by rememberSaveable { mutableStateOf(access.savedEmail) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }

    fun send() {
        if (busy) return
        error = when {
            name.trim().length < 2 -> "Digite seu nome."
            !WATCHFIRST_EMAIL.matches(email.trim()) -> "Digite um e-mail válido."
            else -> ""
        }
        if (error.isNotEmpty()) return
        busy = true
        scope.launch {
            try {
                access.request(name, email)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (failure: Exception) {
                error = failure.message?.takeIf { it.isNotBlank() } ?: "Não foi possível enviar. Tente novamente."
            } finally {
                busy = false
            }
        }
    }

    TvPage(
        title = "Peça seu acesso",
        body = "Informe seus dados. Seu acesso abre assim que for aprovado.",
        side = {
            QrPanel(
                url = pairUrl,
                title = "Peça pelo celular",
                caption = "Aponte a câmera para o código e preencha por lá.",
                waiting = if (offline) "Sem internet. Tentando de novo…" else "Preparando o código…",
            )
        },
    ) {
        val message = error.ifBlank { notice.orEmpty() }
        if (message.isNotBlank()) {
            Text(message, color = if (error.isBlank()) WatchfirstAmberText else WatchfirstErrorText, fontSize = 15.sp, lineHeight = 20.sp)
            Spacer(Modifier.height(12.dp))
        }
        FieldLabel("Seu nome")
        InputField(
            value = name,
            onValueChange = { name = it.take(100); error = "" },
            placeholder = "Nome e sobrenome",
            imeAction = ImeAction.Next,
            onImeAction = { focusManager.moveFocus(FocusDirection.Down) },
            modifier = Modifier.fillMaxWidth().focusRequester(first),
        )
        Spacer(Modifier.height(12.dp))
        FieldLabel("Seu e-mail")
        InputField(
            value = email,
            onValueChange = { email = it.trim().take(254); error = "" },
            placeholder = "voce@exemplo.com",
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Done,
            onImeAction = { focusManager.moveFocus(FocusDirection.Down) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(18.dp))
        WatchfirstPrimaryButton(if (busy) "Enviando…" else "Pedir acesso", enabled = !busy, onClick = ::send)
    }
}

@Composable
private fun WaitingPanel(request: WatchfirstRequest, offline: Boolean, access: WatchfirstAccess) {
    val colors = NuvioTheme.colors
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    TvPage(
        title = if (request.paid) "Pagamento recebido, aguardando aprovação" else "Aguardando aprovação",
        body = "Pode deixar esta tela aberta. Você entra sozinho quando for aceito.",
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(26.dp),
            modifier = Modifier
                .width(620.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.BackgroundElevated)
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                .padding(horizontal = 26.dp, vertical = 20.dp),
        ) {
            request.number?.let {
                Text("$it", color = colors.Secondary, fontSize = 84.sp, lineHeight = 84.sp, fontWeight = FontWeight.Bold, letterSpacing = (-2).sp)
            }
            Text("Este é o seu número. Informe quando a WATCHFIRST perguntar.", color = colors.TextSecondary, fontSize = 18.sp, lineHeight = 25.sp, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(20.dp))
        Sweep(Modifier.width(620.dp))
        Spacer(Modifier.height(14.dp))
        Text(
            if (offline) "Sem internet. Tentando de novo…" else request.email,
            color = if (offline) WatchfirstAmber else colors.TextTertiary,
            fontSize = 15.sp,
        )
        Spacer(Modifier.height(18.dp))
        WatchfirstQuietButton("Corrigir nome ou e-mail", modifier = Modifier.focusRequester(first), onClick = access::backToForm)
    }
}

@Composable
private fun DeniedPanel(access: WatchfirstAccess) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    TvPage(
        title = "Pedido não aprovado",
        body = "Confira se o e-mail está certo ou fale com a WATCHFIRST antes de pedir de novo.",
        side = { WhatsappPanel(WATCHFIRST_WHATSAPP) },
    ) {
        WatchfirstQuietButton("Pedir novamente", modifier = Modifier.focusRequester(first), onClick = access::backToForm)
    }
}

@Composable
private fun StoppedPanel(stopped: WatchfirstGate.Stopped, access: WatchfirstAccess) {
    val colors = NuvioTheme.colors
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val expired = stopped.reason == "expired"
    val renewal = stopped.access?.renewal
    val first = remember { FocusRequester() }
    // Once the renewal is asked its button leaves the screen, and the focus moves to the one that stays.
    LaunchedEffect(renewal != null) { runCatching { first.requestFocus() } }
    val (title, body) = when {
        expired -> "Seu acesso terminou" to "Sua lista e seu progresso continuam guardados. Renove para voltar de onde parou."
        stopped.reason == "paused" -> "Seu acesso está pausado" to "Sua lista e seu progresso continuam guardados. Fale com a WATCHFIRST para voltar a assistir."
        else -> "Seu acesso está bloqueado" to "Fale com a WATCHFIRST para entender o motivo."
    }
    val whatsapp = stopped.access?.whatsapp ?: WATCHFIRST_WHATSAPP
    val asked = expired && renewal != null
    TvPage(title, body, side = { if (asked) RenewalQr(watchfirstRenewalLink(whatsapp, access.savedEmail)) else WhatsappPanel(whatsapp) }) {
        val canRenew = expired && renewal == null
        if (expired) {
            WatchfirstRenewal(renewal, access::renew, if (canRenew) Modifier.focusRequester(first) else Modifier)
            Spacer(Modifier.height(12.dp))
        }
        WatchfirstQuietButton(
            "Entrar com outro e-mail",
            enabled = !busy,
            modifier = if (canRenew) Modifier else Modifier.focusRequester(first),
        ) {
            busy = true
            scope.launch { try { access.signOut() } finally { busy = false } }
        }
        if (access.savedEmail.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Text(access.savedEmail, color = colors.TextTertiary, fontSize = 15.sp)
        }
    }
}

/** "Pedir renovação" and, after asking, what the person is waiting for. */
@Composable
internal fun WatchfirstRenewal(renewal: String?, onRenew: suspend () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    if (renewal != null) {
        Text(
            if (renewal == "paid") "Pagamento recebido, aguardando aprovação." else "Renovação pedida. Assim que for aceita, tudo volta sozinho.",
            color = WatchfirstAmberText,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(WatchfirstAmber.copy(alpha = 0.1f))
                .border(1.dp, WatchfirstAmber.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
        return
    }
    if (error.isNotBlank()) {
        Text(error, color = WatchfirstErrorText, fontSize = 15.sp, lineHeight = 20.sp)
        Spacer(Modifier.height(10.dp))
    }
    WatchfirstPrimaryButton(if (busy) "Enviando…" else "Pedir renovação", modifier = modifier) {
        if (busy) return@WatchfirstPrimaryButton
        busy = true
        error = ""
        scope.launch {
            try {
                onRenew()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (failure: Exception) {
                error = failure.message?.takeIf { it.isNotBlank() } ?: "Não foi possível enviar. Tente novamente."
            } finally {
                busy = false
            }
        }
    }
}

@Composable
private fun WhatsappPanel(link: String) = QrPanel(link, "Falar no WhatsApp", "Aponte a câmera do celular ou chame (13) 99611-5219.")

/** After asking: the same request, now as a WhatsApp message ready on the phone that reads the code. */
@Composable
internal fun RenewalQr(link: String) = QrPanel(link, "Avise no WhatsApp", "Aponte a câmera do celular: a mensagem já vai pronta.")

@Composable
private fun QrPanel(url: String?, title: String, caption: String, waiting: String = "") {
    val colors = NuvioTheme.colors
    val image by produceState<Bitmap?>(null, url) {
        value = url?.let { withContext(Dispatchers.Default) { runCatching { QrCodeGenerator.generate(it, size = 512, margin = 2) }.getOrNull() } }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(290.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.BackgroundElevated)
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
            .padding(24.dp),
    ) {
        Box(Modifier.size(210.dp), contentAlignment = Alignment.Center) {
            val code = image
            if (code != null) {
                Image(code.asImageBitmap(), contentDescription = title, modifier = Modifier.fillMaxSize())
            } else {
                Text(waiting, color = colors.TextTertiary, fontSize = 15.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(title, color = colors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            caption,
            color = colors.TextSecondary,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

/** A light bar crossing the track: the TV is really waiting for the answer. */
@Composable
private fun Sweep(modifier: Modifier) {
    val green = NuvioTheme.colors.Secondary
    val position by rememberInfiniteTransition(label = "sweep").animateFloat(
        initialValue = -0.34f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "sweep_position",
    )
    Box(
        modifier.height(4.dp).clipToBounds().drawBehind {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(Color(0x14FFFFFF), cornerRadius = r)
            drawRoundRect(green, topLeft = Offset(size.width * position, 0f), size = Size(size.width * 0.34f, size.height), cornerRadius = r)
        },
    )
}

@Composable
private fun FieldLabel(text: String) {
    Text(text = text, color = NuvioTheme.colors.TextSecondary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(6.dp))
}

private val SlantedButton = WfSlantShape(12.dp)

@Composable
internal fun WatchfirstPrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = NuvioTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(52.dp),
        colors = ButtonDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = NuvioTheme.wfLook.onButton,
            focusedContainerColor = Color.Transparent,
            focusedContentColor = NuvioTheme.wfLook.onButton,
        ),
        shape = ButtonDefaults.shape(SlantedButton),
        border = ButtonDefaults.border(focusedBorder = Border(BorderStroke(3.dp, if (NuvioTheme.wfLook.light) colors.TextPrimary else Color.White), shape = SlantedButton)),
        contentPadding = PaddingValues(0.dp),
    ) { Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.wfPrimaryFill(enabled, SlantedButton).padding(horizontal = 30.dp).fillMaxHeight().wrapContentHeight()) }
}

@Composable
internal fun WatchfirstQuietButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = NuvioTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        colors = ButtonDefaults.colors(
            containerColor = colors.BackgroundCard,
            contentColor = colors.TextPrimary,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black,
        ),
        shape = ButtonDefaults.shape(SlantedButton),
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp).fillMaxHeight().wrapContentHeight()) }
}
