package com.nuvio.tv.ui.theme.watchfirst

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.font.Font
import com.nuvio.tv.R

/** Letters arrive one by one along the slant of the brand; the old title leaves the same way. */
@Composable
internal fun WfRollTitle(
    text: String,
    direction: Int,
    fontSize: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
    centered: Boolean = true,
) {
    val family = wfTitleFamily()
    val measurer = rememberTextMeasurer(cacheSize = 4)
    val density = LocalDensity.current
    val calm = false
    val lineHeight = with(density) { (fontSize * 1.1f).toDp() }
    BoxWithConstraints(modifier.fillMaxWidth().height(lineHeight).semantics { heading(); contentDescription = text }) {
        val width = constraints.maxWidth
        val layout = remember(text, width, fontSize, color, family) {
            val style = TextStyle(fontFamily = family, fontSize = fontSize, lineHeight = fontSize * 1.1f, color = color)
            val natural = measurer.measure(text, style, softWrap = false, maxLines = 1).size.width
            val fitted = if (natural > width) fontSize * (width.toFloat() / natural).coerceAtLeast(0.55f) else fontSize
            measurer.measure(
                text = text,
                style = style.copy(fontSize = fitted),
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
                maxLines = 1,
                constraints = Constraints(maxWidth = width),
            )
        }
        val previous = remember { arrayOfNulls<Roll>(1) }
        val roll = remember(text) { Roll(layout, previous[0]?.layout, direction, still = calm || previous[0] == null) }
        roll.layout = layout
        SideEffect { previous[0] = roll }
        LaunchedEffect(roll) {
            if (roll.time.value < roll.total) roll.time.animateTo(roll.total, tween(roll.total.toInt(), easing = LinearEasing))
        }
        Canvas(Modifier.fillMaxWidth().height(lineHeight).clipToBounds()) {
            val time = roll.time.value
            if (time >= roll.total) {
                drawTitle(roll.layout, centered)
                return@Canvas
            }
            roll.leaving?.let { old ->
                val gone = LeaveEasing.transform((time / LEAVE_MS).coerceIn(0f, 1f))
                if (gone < 1f) {
                    withTransform({
                        translate(0f, -0.6f * size.height * gone * roll.direction)
                        transform(wfSkew(WF_SLANT * gone, size.height / 2f))
                    }) { drawTitle(old, centered, alpha = 1f - gone) }
                }
            }
            val left = titleLeft(roll.layout, centered)
            val top = (size.height - roll.layout.size.height) / 2f
            for (index in 0 until roll.letters) {
                val progress = ((time - DELAY_MS - index * roll.step) / LETTER_MS).coerceIn(0f, 1f)
                if (progress <= 0f) continue
                val missing = 1f - ArriveEasing.transform(progress)
                val box = roll.layout.getBoundingBox(index)
                withTransform({
                    translate(left, top + 1.05f * size.height * missing * roll.direction)
                    transform(wfSkew(WF_SLANT * missing, size.height / 2f))
                    clipRect(box.left, -size.height, box.right, size.height * 2f)
                }) { drawText(roll.layout) }
            }
        }
    }
}

private val TitleFamily = FontFamily(Font(R.font.antonsc_regular))

internal fun wfTitleFamily(): FontFamily = TitleFamily

private class Roll(var layout: TextLayoutResult, val leaving: TextLayoutResult?, val direction: Int, still: Boolean) {
    val letters = layout.getLineEnd(0, visibleEnd = true)
    val step = minOf(22f, 240f / letters.coerceAtLeast(1))
    val total = DELAY_MS + step * letters + LETTER_MS
    val time = Animatable(if (still) total else 0f)
}

private fun DrawScope.titleLeft(layout: TextLayoutResult, centered: Boolean) =
    if (centered) (size.width - layout.size.width) / 2f else 0f

private fun DrawScope.drawTitle(layout: TextLayoutResult, centered: Boolean, alpha: Float = 1f) =
    drawText(layout, topLeft = Offset(titleLeft(layout, centered), (size.height - layout.size.height) / 2f), alpha = alpha)

private const val DELAY_MS = 60f
private const val LETTER_MS = 430f
private const val LEAVE_MS = 170f
private val ArriveEasing = CubicBezierEasing(.16f, 1f, .3f, 1f)
private val LeaveEasing = CubicBezierEasing(.5f, 0f, .8f, .4f)
