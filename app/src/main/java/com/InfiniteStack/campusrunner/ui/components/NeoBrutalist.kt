package com.InfiniteStack.campusrunner.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.InfiniteStack.campusrunner.ui.theme.*

/**
 * Custom modifier that draws a hard solid offset drop shadow for Neo-Brutalist elements.
 */
fun Modifier.neoShadow(
    color: Color = NeoDarkNavy,
    offsetX: Dp = 4.dp,
    offsetY: Dp = 4.dp,
    shape: Shape = RoundedCornerShape(20.dp)
): Modifier = this.drawBehind {
    val shadowPxX = offsetX.toPx()
    val shadowPxY = offsetY.toPx()
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = Path().apply { addOutline(outline) }
    translate(shadowPxX, shadowPxY) {
        drawPath(path, color = color)
    }
}

/**
 * Draws the signature soft cream background with faint dot grid.
 */
fun Modifier.neoDotBackground(
    bgColor: Color = NeoBackground,
    dotColor: Color = NeoDot,
    dotRadius: Dp = 1.5.dp,
    spacing: Dp = 16.dp
): Modifier = this.then(
    Modifier
        .background(bgColor)
        .drawBehind {
            val rPx = dotRadius.toPx()
            val spacingPx = spacing.toPx()
            var x = spacingPx / 2
            while (x < size.width) {
                var y = spacingPx / 2
                while (y < size.height) {
                    drawCircle(
                        color = dotColor,
                        radius = rPx,
                        center = Offset(x, y)
                    )
                    y += spacingPx
                }
                x += spacingPx
            }
        }
)

/**
 * Neo-Brutalist Container / Card with heavy dark border and solid offset shadow.
 */
@Composable
fun NeoCard(
    modifier: Modifier = Modifier,
    containerColor: Color = NeoWhite,
    borderColor: Color = NeoBorder,
    borderWidth: Dp = 2.5.dp,
    shape: Shape = RoundedCornerShape(20.dp),
    shadowOffset: Dp = 4.dp,
    shadowColor: Color = NeoDarkNavy,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier.padding(end = shadowOffset, bottom = shadowOffset)
    ) {
        // Hard shadow layer behind
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .background(shadowColor, shape)
        )
        // Foreground Card surface
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            shape = shape,
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor)
        ) {
            Column(
                modifier = Modifier.padding(0.dp),
                content = content
            )
        }
    }
}

/**
 * Neo-Brutalist Action Button.
 */
@Composable
fun NeoButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = NeoBlue,
    contentColor: Color = Color.White,
    borderColor: Color = NeoBorder,
    borderWidth: Dp = 2.5.dp,
    shadowOffset: Dp = 4.dp,
    shape: Shape = RoundedCornerShape(14.dp),
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val effectiveContainerColor = if (enabled) containerColor else containerColor.copy(alpha = 0.6f)
    Box(
        modifier = modifier.padding(end = if (enabled) shadowOffset else 0.dp, bottom = if (enabled) shadowOffset else 0.dp)
    ) {
        if (enabled && shadowOffset > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shadowOffset, y = shadowOffset)
                    .background(NeoDarkNavy, shape)
            )
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
            shape = shape,
            color = effectiveContainerColor,
            contentColor = contentColor,
            border = BorderStroke(borderWidth, borderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}

/**
 * Neo-Brutalist Badge / Pill element.
 */
@Composable
fun NeoPill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = NeoGreen,
    contentColor: Color = NeoDarkNavy,
    borderColor: Color = NeoBorder,
    borderWidth: Dp = 2.dp,
    fontSize: TextUnit = 11.sp,
    fontWeight: FontWeight = FontWeight.Bold
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Text(
            text = text.uppercase(),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            fontSize = fontSize,
            fontWeight = fontWeight,
            letterSpacing = 0.5.sp
        )
    }
}

/**
 * Neo-Brutalist Dotted Horizontal Line.
 */
@Composable
fun NeoDottedLine(
    modifier: Modifier = Modifier,
    color: Color = NeoBorder,
    strokeWidth: Dp = 2.dp,
    dashLength: Dp = 6.dp,
    spaceLength: Dp = 4.dp
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(strokeWidth)
    ) {
        val dashPx = dashLength.toPx()
        val spacePx = spaceLength.toPx()
        val strokePx = strokeWidth.toPx()
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2),
            end = Offset(size.width, size.height / 2),
            strokeWidth = strokePx,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashPx, spacePx), 0f)
        )
    }
}

/**
 * Tilted Angled Stamp Graphic (e.g. PAID or STUDENTS HELPING STUDENTS).
 */
@Composable
fun NeoStamp(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xFFFF7052),
    contentColor: Color = NeoDarkNavy,
    borderColor: Color = NeoBorder,
    rotationDegrees: Float = -6f
) {
    Box(
        modifier = modifier
            .rotate(rotationDegrees)
            .border(2.dp, borderColor, RoundedCornerShape(8.dp))
            .background(containerColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text.uppercase(),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            color = contentColor,
            letterSpacing = 1.sp
        )
    }
}

/**
 * Neo-Brutalist Popup Dialog Container.
 */
@Composable
fun NeoDialog(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest) {
        NeoCard(
            containerColor = NeoWhite,
            shadowOffset = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                content = content
            )
        }
    }
}
