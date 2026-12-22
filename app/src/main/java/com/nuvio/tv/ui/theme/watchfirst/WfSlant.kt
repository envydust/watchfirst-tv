package com.nuvio.tv.ui.theme.watchfirst

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI

/** Tangent of 13 degrees, the slant of the stroke in the WF mark. Every slanted shape in the app uses it. */
const val WF_SLANT = 0.23087f

/** Rounded box leaning like the WF stroke. The content inside stays upright. */
class WfSlantShape(private val radius: Dp = 15.dp, private val slant: Float = WF_SLANT) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { radius.toPx() }.coerceAtMost(size.minDimension / 2f)
        val lean = size.height * slant
        val path = Path().apply {
            addRoundRect(RoundRect(Rect(lean / 2f, 0f, size.width - lean / 2f, size.height), CornerRadius(r)))
            transform(wfSkew(slant, size.height / 2f))
        }
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean = other is WfSlantShape && other.radius == radius && other.slant == slant
    override fun hashCode(): Int = radius.hashCode() * 31 + slant.hashCode()
}

/** Leans to the right around [pivotY]: the top moves right, the bottom moves left. */
internal fun wfSkew(slant: Float, pivotY: Float): Matrix = Matrix().apply {
    values[Matrix.SkewX] = -slant
    values[Matrix.TranslateX] = slant * pivotY
}

/** Spring described by how long it takes and how much it bounces, as in the approved preview. */
fun <T> wfSpring(response: Float, damping: Float = Spring.DampingRatioNoBouncy, threshold: T? = null): SpringSpec<T> {
    val speed = (2 * PI / response).toFloat()
    return spring(dampingRatio = damping, stiffness = speed * speed, visibilityThreshold = threshold)
}
