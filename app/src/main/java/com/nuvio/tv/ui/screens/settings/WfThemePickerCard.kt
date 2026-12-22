package com.nuvio.tv.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.domain.model.AppTheme
import com.nuvio.tv.domain.model.watchfirstThemes
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.ThemeColors
import com.nuvio.tv.ui.theme.watchfirst.WfProgressLine
import com.nuvio.tv.ui.theme.watchfirst.WfSlantShape
import com.nuvio.tv.ui.theme.watchfirst.WfWordmark
import com.nuvio.tv.ui.theme.watchfirst.cover
import com.nuvio.tv.ui.theme.watchfirst.wfLook

/** The complete themes as small screens. On the Básico plan the MAX ones show what they are and stay locked. */
@Composable
internal fun WfThemePickerCard(
    selected: AppTheme,
    max: Boolean,
    firstFocusRequester: FocusRequester,
    onSelect: (AppTheme) -> Unit,
) {
    val context = LocalContext.current
    SettingsGroupCard(
        modifier = Modifier.fillMaxWidth(),
        title = "Temas",
        subtitle = if (max) "Mudam o fundo, os cards, os botões e o brilho." else "O tema Padrão é seu. Os outros fazem parte do plano MAX.",
    ) {
        LazyRow(
            modifier = Modifier.fillMaxWidth().settingsOptionRow(firstFocusRequester),
            contentPadding = PaddingValues(NuvioTheme.spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(listOf(AppTheme.WHITE) + watchfirstThemes, key = { it.name }) { theme ->
                val locked = !max && theme != AppTheme.WHITE
                ThemeCover(
                    theme = theme,
                    chosen = theme == selected,
                    locked = locked,
                    modifier = if (theme == AppTheme.WHITE) Modifier.focusRequester(firstFocusRequester) else Modifier,
                    onClick = {
                        if (locked) {
                            Toast.makeText(context, "Os temas fazem parte do plano MAX. Chame a WATCHFIRST no WhatsApp para mudar de plano.", Toast.LENGTH_LONG).show()
                        } else {
                            onSelect(theme)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun ThemeCover(theme: AppTheme, chosen: Boolean, locked: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val palette = ThemeColors.getColorPalette(theme)
    val look = wfLook(theme, palette)
    val shape = RoundedCornerShape(16.dp)
    Card(
        onClick = onClick,
        modifier = modifier.width(168.dp).clearAndSetSemantics {
            contentDescription = if (locked) "${theme.displayName}, do plano MAX" else theme.displayName
            role = Role.RadioButton
            this.selected = chosen
        },
        colors = CardDefaults.colors(containerColor = palette.background, focusedContainerColor = palette.background),
        border = CardDefaults.border(
            border = if (chosen) Border(NuvioTheme.focusRing.border(1.dp), shape = shape) else Border.None,
            focusedBorder = Border(NuvioTheme.focusRing.border(3.dp), shape = shape),
        ),
        shape = CardDefaults.shape(shape),
        scale = CardDefaults.scale(focusedScale = 1.04f, pressedScale = 1f),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f)) {
            look.scene?.let { Image(painterResource(it.cover()), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to palette.background.copy(alpha = 0.9f))))
            WfWordmark(Modifier.align(Alignment.TopStart).padding(10.dp).height(11.dp), look = look)
            Box(
                Modifier.align(Alignment.Center).width(56.dp).height(18.dp).clip(WfSlantShape(6.dp)).background(look.buttonBrush),
            )
            WfProgressLine(look.line, Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 32.dp).width(60.dp))
            Text(
                theme.displayName,
                Modifier.align(Alignment.BottomStart).padding(horizontal = 12.dp, vertical = 9.dp),
                color = palette.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            if (locked) {
                Text(
                    "MAX",
                    Modifier.align(Alignment.TopEnd).padding(8.dp).clip(WfSlantShape(5.dp)).background(Color(0xFF39FF14)).padding(horizontal = 10.dp, vertical = 3.dp),
                    color = Color(0xFF071108),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            } else if (chosen) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(8.dp).size(20.dp).clip(RoundedCornerShape(10.dp)).background(look.buttonBrush),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Default.Check, null, Modifier.size(14.dp), tint = look.onButton) }
            }
        }
    }
}
