package app.climbing.copilot.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import app.climbing.copilot.R

val Ink = Color(0xFF0D0D14)
val Panel = Color(0xFF191923)
val Raised = Color(0xFF242331)
val Line = Color(0xFF373543)
val White = Color(0xFFF6F4FA)
val Soft = Color(0xFFB9B5C8)
val Lilac = Color(0xFFC9AAFF)
val Violet = Color(0xFF8353D9)
val Mint = Color(0xFF67E2B4)
val Gold = Color(0xFFFFCA78)
val Coral = Color(0xFFFF9B99)
val BodyFont = FontFamily(Font(R.font.barlow_regular), Font(R.font.barlow_semibold, FontWeight.SemiBold))
val DisplayFont = FontFamily(Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold))
@Composable fun CopilotTheme(content: @Composable () -> Unit) {
    val base = Typography()
    MaterialTheme(colorScheme = darkColorScheme(primary = Lilac, onPrimary = Ink, secondary = Mint,
        background = Ink, surface = Panel, surfaceVariant = Raised, onBackground = White, onSurface = White,
        onSurfaceVariant = Soft, outline = Line, error = Coral, primaryContainer = Color(0xFF43305D)),
        typography = Typography(bodyLarge = base.bodyLarge.copy(fontFamily = BodyFont), bodyMedium = base.bodyMedium.copy(fontFamily = BodyFont),
            labelLarge = TextStyle(fontFamily = BodyFont, fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
            titleLarge = base.titleLarge.copy(fontFamily = DisplayFont)), content = content)
}
