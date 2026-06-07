package com.example.orlyn.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = AccentBlue,
    secondary = AccentGreen,
    tertiary = AccentPurple,
    background = SystemBackground,
    surface = CardBackground,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

@Composable
fun OrlynTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Keep it exclusively dark theme for premium look, matching iOS version's styling
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}

/**
 * Standard frosted glassmorphic card modifier
 */
fun Modifier.frostedGlass(
    cornerRadius: Dp = 16.dp,
    borderWidth: Dp = 1.dp
): Modifier = this.then(
    Modifier
        .clip(RoundedCornerShape(cornerRadius))
        .background(
            color = Color(0x1F1F1F24)
        )
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0x1FFFFFFF),
                    Color(0x08FFFFFF)
                )
            ),
            shape = RoundedCornerShape(cornerRadius)
        )
        .border(
            width = borderWidth,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0x2BFFFFFF),
                    Color(0x08FFFFFF)
                )
            ),
            shape = RoundedCornerShape(cornerRadius)
        )
)

/**
 * Tinted glassmorphic card modifier
 */
fun Modifier.tintedGlass(
    color: Color,
    cornerRadius: Dp = 16.dp,
    borderWidth: Dp = 1.dp
): Modifier = this.then(
    Modifier
        .clip(RoundedCornerShape(cornerRadius))
        .background(
            color = color.copy(alpha = 0.08f)
        )
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    color.copy(alpha = 0.12f),
                    color.copy(alpha = 0.02f)
                )
            ),
            shape = RoundedCornerShape(cornerRadius)
        )
        .border(
            width = borderWidth,
            brush = Brush.linearGradient(
                colors = listOf(
                    color.copy(alpha = 0.25f),
                    color.copy(alpha = 0.05f)
                )
            ),
            shape = RoundedCornerShape(cornerRadius)
        )
)
