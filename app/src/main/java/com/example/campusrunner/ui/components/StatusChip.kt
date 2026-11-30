package com.example.campusrunner.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StatusChip(status: String, modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val (bgColor, textColor, borderColor) = when (status.uppercase()) {
        "OPEN" -> chipColors(dark, Color(0xFF2563EB), Color(0xFF1D4ED8), Color(0xFF93C5FD))
        "ACCEPTED" -> chipColors(dark, Color(0xFFD97706), Color(0xFFB45309), Color(0xFFFCD34D))
        "SHOPPING" -> chipColors(dark, Color(0xFFD97706), Color(0xFF92400E), Color(0xFFFDE68A))
        "PURCHASED", "BOUGHT" -> chipColors(dark, Color(0xFF7C3AED), Color(0xFF6D28D9), Color(0xFFDDD6FE))
        "ON_THE_WAY" -> chipColors(dark, Color(0xFFE85D04), Color(0xFFC2410C), Color(0xFFFFD0B5))
        "DELIVERED" -> chipColors(dark, Color(0xFF059669), Color(0xFF047857), Color(0xFF6EE7B7))
        "CANCELLED", "EXPIRED" -> chipColors(dark, Color(0xFFDC2626), Color(0xFFB91C1C), Color(0xFFFECACA))
        else -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.outline
        )
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Text(
            text = status.uppercase().replace("_", " "),
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

private fun chipColors(dark: Boolean, accent: Color, lightText: Color, darkText: Color): Triple<Color, Color, Color> {
    return if (dark) {
        Triple(accent.copy(alpha = 0.22f), darkText, accent.copy(alpha = 0.45f))
    } else {
        Triple(accent.copy(alpha = 0.12f), lightText, accent.copy(alpha = 0.28f))
    }
}
