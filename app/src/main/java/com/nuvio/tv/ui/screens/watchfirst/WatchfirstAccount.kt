@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.watchfirst

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.core.watchfirst.WatchfirstAccess
import com.nuvio.tv.core.watchfirst.WatchfirstAccessInfo
import com.nuvio.tv.core.watchfirst.WatchfirstDevice
import com.nuvio.tv.core.watchfirst.watchfirstDate
import com.nuvio.tv.core.watchfirst.watchfirstDaysText
import com.nuvio.tv.core.watchfirst.watchfirstPlanName
import com.nuvio.tv.core.watchfirst.watchfirstRenewalLink
import com.nuvio.tv.core.watchfirst.watchfirstSeen
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@HiltViewModel
class WatchfirstAccountViewModel @Inject constructor(val access: WatchfirstAccess) : ViewModel()

/** "Conta": plan, end date, renewal, devices (view only) and leaving this access. */
@Composable
internal fun WatchfirstAccountContent(plan: String, access: WatchfirstAccessInfo?, email: String, onRenew: suspend (asked: () -> Unit) -> Unit, onSignOut: () -> Unit, initialFocusRequester: FocusRequester?) {
    val colors = NuvioTheme.colors
    val now = remember(access) { System.currentTimeMillis() }
    var leaving by remember { mutableStateOf(false) }
    var qr by remember { mutableStateOf(false) }
    var closed by remember { mutableIntStateOf(0) }
    val notify = remember { FocusRequester() }
    val focus = if (initialFocusRequester != null) Modifier.focusRequester(initialFocusRequester) else Modifier
    val end = access?.expiresAt
    val canRenew = end != null && access.renewal == null
    val asked = end != null && access.renewal == "pending"
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Seu acesso", color = colors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            if (plan.isNotBlank()) {
                val max = plan == "max"
                Text(
                    watchfirstPlanName(plan).uppercase(),
                    color = if (max) colors.OnSecondary else colors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(if (max) colors.Secondary else colors.BackgroundCard).padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            if (access?.trial == true) Text("Teste grátis", color = colors.TextSecondary, fontSize = 14.sp)
        }
        Spacer(Modifier.height(10.dp))
        when {
            access == null -> Text("Conecte-se à internet para ver os detalhes.", color = colors.TextSecondary, fontSize = 15.sp)
            end == null -> Text("Sem data de fim", color = colors.TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
            else -> {
                val days = access.daysLeft ?: 0
                val tone = if (days <= 7) WatchfirstAmber else colors.Secondary
                Text(watchfirstDaysText(days), color = if (days <= 7) WatchfirstAmber else colors.TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                val left = ((end - now).toFloat() / (end - access.startedAt).coerceAtLeast(1)).coerceIn(0f, 1f)
                Box(
                    Modifier.fillMaxWidth().height(8.dp).drawBehind {
                        val r = CornerRadius(size.height / 2)
                        drawRoundRect(Color(0x14FFFFFF), cornerRadius = r)
                        if (left > 0f) drawRoundRect(tone, size = Size((size.width * left).coerceAtLeast(size.height), size.height), cornerRadius = r)
                    },
                )
                Spacer(Modifier.height(8.dp))
                Text("Termina em " + watchfirstDate(end), color = colors.TextSecondary, fontSize = 15.sp)
                Spacer(Modifier.height(14.dp))
                WatchfirstRenewal(access.renewal, { onRenew { qr = true } }, if (canRenew) focus else Modifier)
                if (asked) {
                    Spacer(Modifier.height(10.dp))
                    WatchfirstQuietButton("Avisar no WhatsApp", modifier = focus.focusRequester(notify)) { qr = true }
                }
            }
        }
        if (access != null) {
            Spacer(Modifier.height(20.dp))
            Text("Aparelhos · ${access.devices.size} de ${access.maxDevices}", color = colors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            access.devices.forEach { DeviceRow(it, now) }
            Spacer(Modifier.height(6.dp))
            Text("Para usar em outro aparelho, abra o WATCHFIRST nele e peça acesso com o mesmo e-mail.", color = colors.TextTertiary, fontSize = 14.sp, lineHeight = 19.sp)
        }
        Spacer(Modifier.height(18.dp))
        WatchfirstQuietButton("Sair deste acesso", modifier = if (canRenew || asked) Modifier else focus) { leaving = true }
    }
    if (qr && access != null) WatchfirstRenewalDialog(access, email) { qr = false; closed++ }
    // The button that asked is gone by now: without this the focus would fall back to the menu.
    LaunchedEffect(closed) {
        if (closed > 0) {
            delay(150) // the dialog window has to leave first
            runCatching { notify.requestFocus() }
        }
    }
    if (leaving) {
        val stay = remember { FocusRequester() }
        NuvioDialog(onDismiss = { leaving = false }, title = "Sair deste acesso?", subtitle = "Para voltar a usar nesta TV, será preciso pedir acesso e esperar a aprovação.") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WatchfirstPrimaryButton("Continuar aqui", modifier = Modifier.focusRequester(stay)) { leaving = false }
                WatchfirstQuietButton("Sair") { leaving = false; onSignOut() }
            }
            LaunchedEffect(Unit) { runCatching { stay.requestFocus() } }
        }
    }
}

/** The request is already with the owner; the code also takes it to WhatsApp, from the phone. */
@Composable
internal fun WatchfirstRenewalDialog(access: WatchfirstAccessInfo, email: String, onClose: () -> Unit) {
    val first = remember { FocusRequester() }
    NuvioDialog(onDismiss = onClose, title = "Renovação pedida", width = 660.dp, suppressFirstKeyUp = false, usePlatformDefaultWidth = false) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            RenewalQr(watchfirstRenewalLink(access.whatsapp, email))
            Column(Modifier.weight(1f)) {
                Text("Seu pedido já foi enviado. Assim que for aceito, tudo continua sozinho.", color = NuvioTheme.colors.TextSecondary, fontSize = 17.sp, lineHeight = 24.sp)
                Spacer(Modifier.height(20.dp))
                WatchfirstPrimaryButton("Pronto", modifier = Modifier.focusRequester(first), onClick = onClose)
            }
        }
        LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    }
}

@Composable
private fun DeviceRow(device: WatchfirstDevice, now: Long) {
    val colors = NuvioTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(colors.BackgroundCard).border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                when (device.kind) { "tv" -> Icons.Rounded.Tv; "pc" -> Icons.Rounded.Computer; else -> Icons.Rounded.Smartphone },
                contentDescription = null, tint = colors.Secondary, modifier = Modifier.size(18.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(device.name, color = colors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(if (device.current) "esta TV" else watchfirstSeen(device.lastSeen, now), color = if (device.current) colors.Secondary else colors.TextTertiary, fontSize = 14.sp)
        }
    }
}

/** The warning 7, 2 and 1 day before the end. The caller keeps it off the screen during a video. */
@Composable
internal fun WatchfirstReminderDialog(access: WatchfirstAccessInfo, onRenew: suspend () -> Unit, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val first = remember { FocusRequester() }
    NuvioDialog(
        onDismiss = onClose,
        title = watchfirstDaysText(access.daysLeft ?: 1) + " para o seu acesso terminar",
        subtitle = "Renove para continuar assistindo sem parar.",
        suppressFirstKeyUp = false,
        containerBorderColor = WatchfirstAmber.copy(alpha = 0.35f),
    ) {
        if (error.isNotBlank()) Text(error, color = WatchfirstErrorText, fontSize = 15.sp, lineHeight = 20.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WatchfirstPrimaryButton(if (busy) "Enviando…" else "Pedir renovação", modifier = Modifier.focusRequester(first)) {
                if (busy) return@WatchfirstPrimaryButton
                busy = true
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
            WatchfirstQuietButton("Agora não", onClick = onClose)
        }
        LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    }
}
