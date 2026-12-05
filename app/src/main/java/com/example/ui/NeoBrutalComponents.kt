package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ArchivoBlackFontFamily
import com.example.ui.theme.NeoBlack
import com.example.ui.theme.NeoBlue
import com.example.ui.theme.NeoPink
import com.example.ui.theme.NeoRed
import com.example.ui.theme.NeoWhite
import com.example.ui.theme.NeoYellow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun Modifier.neoBrutalBox(
    backgroundColor: Color = NeoWhite,
    borderColor: Color = NeoBlack,
    borderWidth: Dp = 3.dp,
    shadowOffset: Dp = 6.dp,
    cornerRadius: Dp = 6.dp,
    isPressed: Boolean = false
): Modifier {
    val activeShadow = if (isPressed) 0.dp else shadowOffset
    val pressShift = if (isPressed) 4.dp else 0.dp
    val shape = RoundedCornerShape(cornerRadius)

    return this
        .graphicsLayer {
            translationX = pressShift.toPx()
            translationY = pressShift.toPx()
        }
        .drawBehind {
            if (activeShadow > 0.dp) {
                val off = activeShadow.toPx()
                val rad = cornerRadius.toPx()
                drawRoundRect(
                    color = NeoBlack,
                    topLeft = Offset(off, off),
                    size = size,
                    cornerRadius = CornerRadius(rad, rad)
                )
            }
        }
        .clip(shape)
        .background(backgroundColor, shape)
        .border(borderWidth, borderColor, shape)
}

@Composable
fun NeoBrutalCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = NeoWhite,
    borderWidth: Dp = 3.dp,
    shadowOffset: Dp = 6.dp,
    cornerRadius: Dp = 6.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
            .neoBrutalBox(
                backgroundColor = backgroundColor,
                borderWidth = borderWidth,
                shadowOffset = shadowOffset,
                cornerRadius = cornerRadius,
                isPressed = false
            ),
        content = content
    )
}

@Composable
fun NeoBrutalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = NeoYellow,
    borderWidth: Dp = 3.dp,
    shadowOffset: Dp = 6.dp,
    cornerRadius: Dp = 6.dp,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
            .neoBrutalBox(
                backgroundColor = if (enabled) backgroundColor else Color(0xFFD6D6D6),
                borderWidth = borderWidth,
                shadowOffset = shadowOffset,
                cornerRadius = cornerRadius,
                isPressed = isPressed && enabled
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NeoBrutalSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    fillColor: Color,
    modifier: Modifier = Modifier
) {
    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start))
        .coerceIn(0f, 1f)

    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        modifier = modifier.fillMaxWidth(),
        thumb = {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .neoBrutalBox(
                        backgroundColor = NeoYellow,
                        borderWidth = 3.dp,
                        shadowOffset = 3.dp,
                        cornerRadius = 2.dp
                    )
            )
        },
        track = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .border(3.dp, NeoBlack, RoundedCornerShape(2.dp))
                    .background(NeoWhite, RoundedCornerShape(2.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(14.dp)
                        .background(fillColor)
                        .border(2.dp, NeoBlack)
                )
            }
        }
    )
}

@Composable
fun NeoStarSticker(
    color: Color = NeoPink,
    size: Dp = 28.dp,
    points: Int = 8,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val outerR = this.size.minDimension * 0.46f
        val innerR = outerR * 0.48f
        val path = Path()
        val total = points * 2
        for (i in 0 until total) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = (i * PI / points) - PI / 2.0
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path = path, color = color)
        drawPath(
            path = path,
            color = NeoBlack,
            style = Stroke(width = 2.5.dp.toPx(), join = StrokeJoin.Miter)
        )
    }
}

@Composable
fun NeoPrankBurstBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .rotate(-7f)
            .neoBrutalBox(
                backgroundColor = NeoRed,
                borderWidth = 3.dp,
                shadowOffset = 4.dp,
                cornerRadius = 0.dp
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "PRANK!",
            fontFamily = ArchivoBlackFontFamily,
            fontWeight = FontWeight.Black,
            color = NeoYellow,
            fontSize = 11.sp
        )
    }
}

@Composable
fun NeoTiltedLabel(
    text: String,
    backgroundColor: Color = NeoBlue,
    rotationDegrees: Float = 5f,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .rotate(rotationDegrees)
            .neoBrutalBox(
                backgroundColor = backgroundColor,
                borderWidth = 2.5.dp,
                shadowOffset = 3.dp,
                cornerRadius = 2.dp
            )
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = ArchivoBlackFontFamily,
            fontWeight = FontWeight.Black,
            color = NeoBlack,
            fontSize = 10.sp
        )
    }
}
