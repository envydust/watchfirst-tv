package com.nuvio.tv.ui.theme.watchfirst

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.tv.material3.MaterialTheme
import com.nuvio.tv.ui.theme.NuvioTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

/** The opening belongs to the app starting from zero: once per process. */
internal object WfLaunch {
    var played by mutableStateOf(false)

    /** The two halves are parting: the hand of posters can open. */
    var revealed by mutableStateOf(false)
}

/** WF is drawn, waits for the app if needed, then the screen parts along its stroke. */
@Composable
internal fun WfOpening(ready: Boolean, modifier: Modifier = Modifier) {
    if (WfLaunch.played) return
    val look = NuvioTheme.wfLook
    val background = NuvioTheme.colors.Background
    val calm = false
    val isReady by rememberUpdatedState(ready)
    val mark = remember { WfMarkPath() }
    val brush = remember(look) { wfMarkBrush(look.line) }
    val glint = remember(look) { SolidColor(if (look.light) Color.White else Color.White.copy(alpha = 0.75f)) }
    var drawn by remember { mutableFloatStateOf(0f) }
    var waiting by remember { mutableFloatStateOf(-1f) }
    var parting by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        var opened = -1L
        while (true) {
            val now = withFrameNanos { it }
            val elapsed = (now - start) / 1e6f
            drawn = elapsed
            if (opened < 0) {
                // Never holds the app hostage: after a while the home screen shows its own loading.
                if (elapsed >= DRAWN_MS && (isReady || elapsed > MAX_WAIT_MS)) {
                    opened = now
                    waiting = -1f
                } else if (elapsed > DRAWN_MS + 250f) {
                    waiting = ((elapsed - DRAWN_MS - 250f) % RUN_MS) / RUN_MS
                }
            } else {
                parting = (now - opened) / 1e6f
                if (parting >= SPLIT_DELAY_MS) WfLaunch.revealed = true
                if (parting >= SPLIT_DELAY_MS + (if (calm) CALM_FADE_MS else SPLIT_MS)) break
            }
        }
        WfLaunch.played = true
    }
    Canvas(
        modifier
            .fillMaxSize()
            .clearAndSetSemantics { }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                }
            },
    ) {
        val split = eased((parting - SPLIT_DELAY_MS) / SPLIT_MS, SplitEasing)
        if (calm) {
            drawRect(background, alpha = 1f - ((parting - SPLIT_DELAY_MS) / CALM_FADE_MS).coerceIn(0f, 1f))
        } else {
            val lean = size.height / 2f * WF_SLANT
            val top = size.width / 2f + lean
            val bottom = size.width / 2f - lean
            val away = (size.width / 2f + lean + 40.dp.toPx()) * split
            val left = Path().apply { moveTo(0f, 0f); lineTo(top, 0f); lineTo(bottom, size.height); lineTo(0f, size.height); close() }
            val right = Path().apply {
                moveTo(top - 1f, 0f); lineTo(size.width, 0f); lineTo(size.width, size.height); lineTo(bottom - 1f, size.height); close()
            }
            val lineAlpha = ((parting + LINE_LEAD_MS) / 105f).coerceIn(0f, 1f).takeIf { parting > 0f } ?: 0f
            val lineBrush = Brush.verticalGradient(look.line)
            withTransform({ translate(-away, 0f) }) {
                drawPath(left, background)
                drawLine(lineBrush, Offset(top, 0f), Offset(bottom, size.height), 7.dp.toPx(), alpha = lineAlpha)
            }
            withTransform({ translate(away, 0f) }) {
                drawPath(right, background)
                drawLine(lineBrush, Offset(top, 0f), Offset(bottom, size.height), 7.dp.toPx(), alpha = lineAlpha)
            }
        }
        val gone = eased(parting / MARK_LEAVE_MS, MarkLeaveEasing)
        if (gone < 1f) {
            val markWidth = if (size.width > size.height) 250.dp.toPx() else 168.dp.toPx()
            val scale = markWidth / WF_MARK_WIDTH * (1f + 0.9f * gone)
            withTransform({
                translate((size.width - WF_MARK_WIDTH * scale) / 2f, (size.height - WF_MARK_HEIGHT * scale) / 2f)
                scale(scale, scale, Offset.Zero)
            }) {
                with(mark) {
                    val main = eased(drawn / 640f, StrokeEasing)
                    val bar = eased((drawn - 520f) / 240f, LinearOutSlowInEasing)
                    part(brush, 0f, main, 0f, bar, alpha = 1f - gone)
                    if (waiting >= 0f) {
                        val at = -0.3f + waiting * 1.35f
                        part(glint, at, at + 0.26f, at, at + 0.26f)
                    }
                }
            }
        }
    }
}

internal fun eased(fraction: Float, easing: Easing): Float = easing.transform(fraction.coerceIn(0f, 1f))

private const val DRAWN_MS = 800f
private const val RUN_MS = 1500f
private const val MAX_WAIT_MS = 12_000f
private const val LINE_LEAD_MS = 0f
private const val SPLIT_DELAY_MS = 60f
private const val SPLIT_MS = 720f
private const val CALM_FADE_MS = 260f
private const val MARK_LEAVE_MS = 380f
private val StrokeEasing = CubicBezierEasing(.6f, .05f, .2f, 1f)
private val SplitEasing = CubicBezierEasing(.7f, 0f, .15f, 1f)
private val MarkLeaveEasing = CubicBezierEasing(.5f, 0f, .6f, 1f)
