package com.nuvio.tv.ui.components

import com.nuvio.tv.R
import androidx.compose.ui.draw.alpha
import com.nuvio.tv.ui.theme.watchfirst.WfWordmark
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.brandWordmarkResource

@Composable
fun BrandWordmark(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    drawableOverride: Int? = null
) {
    val resource = drawableOverride ?: NuvioTheme.currentTheme.brandWordmarkResource
    if (resource == R.drawable.app_logo_wordmark) {
        WfWordmark(modifier.alpha(alpha), contentDescription)
        return
    }
    Image(
        painter = painterResource(id = resource),
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        alpha = alpha
    )
}
