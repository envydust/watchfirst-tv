package com.nuvio.tv.ui.theme.watchfirst

import androidx.compose.ui.unit.toSize
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.LayoutDirection
import android.content.res.Resources
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.nuvio.tv.R
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

@DrawableRes
internal fun WfScene.picture(): Int = when (this) {
    WfScene.PADRAO -> R.drawable.wf_cena_padrao
    WfScene.NEON -> R.drawable.wf_cena_neon
    WfScene.CINEMA -> R.drawable.wf_cena_cinema
    WfScene.VERDE -> R.drawable.wf_cena_verde
    WfScene.AERO -> R.drawable.wf_cena_aero
}

@DrawableRes
internal fun WfScene.cover(): Int = when (this) {
    WfScene.PADRAO -> R.drawable.wf_capa_padrao
    WfScene.NEON -> R.drawable.wf_capa_neon
    WfScene.CINEMA -> R.drawable.wf_capa_cinema
    WfScene.VERDE -> R.drawable.wf_capa_verde
    WfScene.AERO -> R.drawable.wf_capa_aero
}

/** The scene in use, decoded once at screen size; TV boxes have little memory, so never two at the same time. */
private object SceneCache {
    private val entries = LruCache<Int, ImageBitmap>(1)
    fun peek(id: Int): ImageBitmap? = entries.get(id)
    fun load(resources: Resources, id: Int): ImageBitmap? = entries.get(id) ?: run {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(resources, id, bounds)
        val options = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
            if (bounds.outWidth >= resources.displayMetrics.widthPixels * 2) inSampleSize = 2
        }
        BitmapFactory.decodeResource(resources, id, options)?.asImageBitmap()?.also { entries.put(id, it) }
    }
}

/**
 * Background of a screen: the theme's scene, still. The scene fills the window, so any full-size box can use it.
 * Themes without a scene (Preto puro, the older colours, "Preto AMOLED") keep the plain colour.
 */
fun Modifier.wfScreenBackground(): Modifier = composed {
    val background = NuvioTheme.colors.Background
    val look = NuvioTheme.wfLook
    val scene = look.scene.takeUnless { !look.light && background == Color.Black }
        ?: return@composed background(background)
    val resources = LocalContext.current.resources
    val id = scene.picture()
    val picture by produceState(SceneCache.peek(id), id) {
        value = SceneCache.peek(id) ?: withContext(Dispatchers.IO) { runCatching { SceneCache.load(resources, id) }.getOrNull() }
    }
    // Several full-size boxes paint it (window, menu, page): aligned to the window, they show one single picture.
    var origin by remember { mutableStateOf(Offset.Zero) }
    var window by remember { mutableStateOf(IntSize.Zero) }
    onGloballyPositioned {
        origin = it.positionInRoot()
        window = it.findRootCoordinates().size
    }.clipToBounds().drawBehind {
        drawRect(background)
        val image = picture ?: return@drawBehind
        val area = if (window == IntSize.Zero) size else window.toSize()
        val scale = max(area.width / image.width, area.height / image.height)
        val width = (image.width * scale).toInt() + 1
        val height = (image.height * scale).toInt() + 1
        drawImage(
            image = image,
            dstOffset = IntOffset(((area.width - width) / 2f - origin.x).toInt(), ((area.height - height) / 2f - origin.y).toInt()),
            dstSize = IntSize(width, height),
            filterQuality = FilterQuality.Low,
        )
        if (!look.light) {
            drawRect(
                Brush.verticalGradient(
                    0f to background.copy(alpha = 0.20f),
                    0.30f to background.copy(alpha = 0.06f),
                    0.82f to background.copy(alpha = 0.60f),
                    1f to background.copy(alpha = 0.66f),
                    startY = -origin.y,
                    endY = area.height - origin.y,
                ),
            )
        }
    }
}

/** Light glass behind text in the bright theme; nothing in the others. */
@Composable
internal fun Modifier.wfGlassWhenLight(radius: Dp = 24.dp, horizontal: Dp = 22.dp, vertical: Dp = 14.dp): Modifier {
    if (!NuvioTheme.wfLook.light) return this
    val shape = RoundedCornerShape(radius)
    return clip(shape)
        .background(NuvioTheme.colors.BackgroundCard.copy(alpha = 0.84f))
        .border(1.dp, Color.White, shape)
        .padding(horizontal = horizontal, vertical = vertical)
}

/** Colour of a primary button, drawn by its content: the TV button itself only takes a flat colour. */
@Composable
internal fun Modifier.wfPrimaryFill(enabled: Boolean, shape: androidx.compose.ui.graphics.Shape): Modifier {
    if (!enabled) return this
    val look = NuvioTheme.wfLook
    val filled = background(look.buttonBrush, shape)
    return if (look.buttonBorder == Color.Transparent) filled else filled.border(1.dp, look.buttonBorder, shape)
}

/** Slanted brand stroke in front of section titles. */
@Composable
internal fun WfSectionMark(modifier: Modifier = Modifier, height: Dp = 18.dp) {
    Box(modifier.padding(end = 9.dp).width(6.dp + height * WF_SLANT).height(height).clip(MarkShape).background(NuvioTheme.wfLook.lineBrush))
}

private val MarkShape = WfSlantShape(2.5.dp)

/** A short slanted stroke of the brand line. */
@Composable
internal fun WfProgressLine(line: List<Color>, modifier: Modifier = Modifier) {
    Box(modifier.height(5.dp).clip(MarkShape).background(Brush.horizontalGradient(line)))
}
