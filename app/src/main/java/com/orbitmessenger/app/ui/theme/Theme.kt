package com.orbitmessenger.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Purple = Color(0xFF6C5CE7)
private val DarkPurple = Color(0xFF4036A8)
private val SoftPurple = Color(0xFFF1EFFC)
private val TextPrimary = Color(0xFF1C1B25)

private val OrbitColors = lightColorScheme(
    primary = Purple,
    onPrimary = Color.White,
    primaryContainer = SoftPurple,
    onPrimaryContainer = DarkPurple,
    secondary = Color(0xFF00A884),
    background = Color(0xFFF8F8FC),
    surface = Color.White,
    onSurface = TextPrimary
)

private val OrbitTypography = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    labelSmall = TextStyle(fontSize = 11.sp)
)

@Composable
fun OrbitMessengerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OrbitColors,
        typography = OrbitTypography,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(18.dp),
            large = RoundedCornerShape(24.dp)
        ),
        content = content
    )
}
