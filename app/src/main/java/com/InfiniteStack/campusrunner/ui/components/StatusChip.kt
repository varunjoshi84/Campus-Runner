package com.InfiniteStack.campusrunner.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.InfiniteStack.campusrunner.ui.theme.*

@Composable
fun StatusChip(status: String, modifier: Modifier = Modifier) {
    val (bgColor, textColor) = when (status.uppercase()) {
        "OPEN" -> NeoYellow to NeoDarkNavy
        "ACCEPTED" -> NeoPurple to NeoDarkNavy
        "SHOPPING" -> NeoBlue to Color.White
        "PURCHASED", "BOUGHT" -> NeoGreen to NeoDarkNavy
        "ON_THE_WAY" -> NeoBlue to Color.White
        "DELIVERED" -> NeoGreen to NeoDarkNavy
        "CANCELLED", "EXPIRED" -> Color(0xFFFF7052) to Color.White
        else -> NeoWhite to NeoDarkNavy
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(2.dp, NeoBorder),
        modifier = modifier
    ) {
        Text(
            text = status.uppercase().replace("_", " "),
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            letterSpacing = 0.5.sp
        )
    }
}
