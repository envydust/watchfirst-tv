package com.nuvio.tv.ui.theme.watchfirst

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.nuvio.tv.domain.model.AppTheme
import com.nuvio.tv.ui.theme.LocalNuvioTextStyles
import com.nuvio.tv.ui.theme.NuvioTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.tv.material3.MaterialTheme

/** Leans like the WF stroke along the start edge. */
private val SlantedStart = GenericShape { size, direction ->
    val lean = size.height * WF_SLANT
    if (direction == LayoutDirection.Rtl) {
        moveTo(0f, 0f); lineTo(size.width - lean, 0f); lineTo(size.width, size.height); lineTo(0f, size.height)
    } else {
        moveTo(lean, 0f); lineTo(size.width, 0f); lineTo(size.width, size.height); lineTo(0f, size.height)
    }
    close()
}

/** The film cut along the slant of the brand, with the line of light over the cut. */
@Composable
internal fun WfSlantedFrame(modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    val line = NuvioTheme.wfLook.line
    val brush = remember(line) { Brush.verticalGradient(line) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        modifier.drawWithContent {
            drawContent()
            val lean = size.height * WF_SLANT
            val top = if (rtl) size.width - lean else lean
            val bottom = if (rtl) size.width else 0f
            drawLine(brush, Offset(top, 0f), Offset(bottom, size.height), 6.dp.toPx(), StrokeCap.Round)
        },
    ) {
        Box(Modifier.fillMaxSize().clip(SlantedStart), content = content)
    }
}

/** Video, stream lists and the entry screen stay dark in the bright theme. */
@Composable
fun WfDarkTheme(content: @Composable () -> Unit) {
    if (!NuvioTheme.wfLook.light) return content()
    // The chosen letter stays; only the colours change.
    val typography = MaterialTheme.typography
    val textStyles = LocalNuvioTextStyles.current
    NuvioTheme(appTheme = AppTheme.WHITE, settingsUiStyle = NuvioTheme.settingsUiStyle) {
        CompositionLocalProvider(LocalNuvioTextStyles provides textStyles) {
            MaterialTheme(colorScheme = MaterialTheme.colorScheme, typography = typography, content = content)
        }
    }
}
