package com.nuvio.tv.ui.theme.watchfirst

import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.tv.material3.MaterialTheme
import com.nuvio.tv.ui.theme.NuvioTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp

internal const val WF_MARK_WIDTH = 932f
internal const val WF_MARK_HEIGHT = 712f
private val MarkStroke = Stroke(width = 112f, cap = StrokeCap.Round, join = StrokeJoin.Round)

/** The two strokes of the WF mark, ready to be drawn whole or a piece at a time. */
internal class WfMarkPath {
    private val main = Path().apply {
        moveTo(56f, 206f); lineTo(204f, 656f); lineTo(364f, 336f); lineTo(524f, 656f); lineTo(666f, 56f); lineTo(876f, 56f)
    }
    private val bar = Path().apply { moveTo(601f, 331f); lineTo(796f, 331f) }
    private val mainMeasure = PathMeasure().apply { setPath(main, false) }
    private val barMeasure = PathMeasure().apply { setPath(bar, false) }
    private val piece = Path()

    fun DrawScope.whole(brush: Brush) {
        drawPath(main, brush, style = MarkStroke)
        drawPath(bar, brush, style = MarkStroke)
    }

    fun DrawScope.part(brush: Brush, mainFrom: Float, mainTo: Float, barFrom: Float, barTo: Float, alpha: Float = 1f) {
        segment(mainMeasure, brush, mainFrom, mainTo, alpha)
        segment(barMeasure, brush, barFrom, barTo, alpha)
    }

    private fun DrawScope.segment(measure: PathMeasure, brush: Brush, from: Float, to: Float, alpha: Float) {
        val start = from.coerceIn(0f, 1f)
        val end = to.coerceIn(0f, 1f)
        if (end - start <= 0.001f) return
        piece.reset()
        measure.getSegment(start * measure.length, end * measure.length, piece, true)
        drawPath(piece, brush, alpha = alpha, style = MarkStroke)
    }
}

internal fun wfMarkBrush(line: List<Color>): Brush =
    Brush.linearGradient(line, start = Offset(56f, 56f), end = Offset(766f, 656f))

/** Draws in the mark's own 932 x 712 space, fitted to the canvas. */
internal inline fun DrawScope.inMarkSpace(crossinline block: DrawScope.() -> Unit) {
    val scale = minOf(size.width / WF_MARK_WIDTH, size.height / WF_MARK_HEIGHT)
    withTransform({
        translate((size.width - WF_MARK_WIDTH * scale) / 2f, (size.height - WF_MARK_HEIGHT * scale) / 2f)
        scale(scale, scale, Offset.Zero)
    }) { block() }
}

/** The wait inside the app: one light running along the WF stroke. */
@Composable
internal fun WfRunningMark(modifier: Modifier = Modifier, line: List<Color> = NuvioTheme.wfLook.line) {
    val mark = remember { WfMarkPath() }
    val brush = remember(line) { wfMarkBrush(line) }
    val base = remember { SolidColor(Color.White.copy(alpha = 0.2f)) }
    val run = rememberInfiniteTransition(label = "wf_run").animateFloat(
        initialValue = -0.45f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1500, easing = CubicBezierEasing(.5f, .1f, .4f, .95f)), RepeatMode.Restart),
        label = "wf_run_position",
    )
    Canvas(modifier.aspectRatio(WF_MARK_WIDTH / WF_MARK_HEIGHT)) {
        inMarkSpace {
            with(mark) {
                whole(base)
                val at = run.value
                part(brush, at, at + 0.42f, at, at + 0.42f)
            }
        }
    }
}

private const val WORDMARK_RATIO = 6.02f

/** WF + WATCHFIRST, drawn so it takes the colours of any theme. */
@Composable
internal fun WfWordmark(modifier: Modifier = Modifier, contentDescription: String? = null, look: WfLook = NuvioTheme.wfLook) {
    val mark = remember { WfMarkPath() }
    val brush = remember(look) { wfMarkBrush(look.line) }
    val family = MaterialTheme.typography.titleLarge.fontFamily
    val measurer = rememberTextMeasurer()
    val text = remember(look, family, measurer) {
        measurer.measure(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = look.wordmark)) { append("WATCH") }
                withStyle(SpanStyle(color = look.wordmarkAccent)) { append("FIRST") }
            },
            style = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 100.sp, letterSpacing = (-1).sp),
            density = Density(1f, 1f),
            softWrap = false,
        )
    }
    Canvas(
        modifier
            .layout { measurable, limits ->
                // As tall as allowed, but never wider than the room: the drawing shrinks to fit.
                val wanted = if (limits.hasBoundedHeight) limits.maxHeight * WORDMARK_RATIO else limits.maxWidth.toFloat()
                val width = limits.constrainWidth(wanted.toInt())
                val height = limits.constrainHeight((width / WORDMARK_RATIO).toInt())
                val placeable = measurable.measure(Constraints.fixed(width, height))
                layout(width, height) { placeable.place(0, 0) }
            }
            .semantics { contentDescription?.let { this.contentDescription = it } },
    ) {
        // Laid out for a height of 140 and scaled to whatever room there is.
        val markWidth = 140f * WF_MARK_WIDTH / WF_MARK_HEIGHT
        val total = markWidth + 38f + text.size.width
        val scale = minOf(size.width / total, size.height / 140f)
        withTransform({
            translate((size.width - total * scale) / 2f, (size.height - 140f * scale) / 2f)
            scale(scale, scale, Offset.Zero)
        }) {
            withTransform({ scale(140f / WF_MARK_HEIGHT, 140f / WF_MARK_HEIGHT, Offset.Zero) }) {
                with(mark) { whole(brush) }
            }
            drawText(text, topLeft = Offset(markWidth + 38f, (140f - text.size.height) / 2f))
        }
    }
}
