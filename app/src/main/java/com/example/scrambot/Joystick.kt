package com.example.scrambot

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.pow
import kotlin.math.sqrt

@Composable
fun Joystick(
    modifier: Modifier = Modifier,
    size: Float = 240f, // Increased default size
    thumbSize: Float = 70f, // Increased thumb size
    isVerticalOnly: Boolean = false,
    isHorizontalOnly: Boolean = false,
    onValueChange: (Offset) -> Unit
) {
    var dotOffset by remember { mutableStateOf(Offset.Zero) }
    val radius = size / 2

    Box(
        modifier = modifier
            .size(size.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        dotOffset = Offset.Zero
                        onValueChange(Offset.Zero)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val newOffset = dotOffset + dragAmount
                        
                        val x = if (isVerticalOnly) 0f else newOffset.x
                        val y = if (isHorizontalOnly) 0f else newOffset.y
                        
                        val distanceFromCenter = sqrt(x.pow(2) + y.pow(2))
                        
                        if (distanceFromCenter <= radius) {
                            dotOffset = Offset(x, y)
                        } else {
                            val ratio = radius / distanceFromCenter
                            dotOffset = Offset(x * ratio, y * ratio)
                        }
                        
                        onValueChange(Offset(dotOffset.x / radius, dotOffset.y / radius))
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            // Futuristic outer ring with neon glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF00E5FF).copy(alpha = 0.1f), Color.Transparent),
                    center = center,
                    radius = radius * 1.2f
                ),
                radius = radius * 1.1f
            )
            
            drawCircle(
                color = Color(0xFF00E5FF).copy(alpha = 0.5f),
                radius = radius,
                style = Stroke(width = 4f)
            )

            // Inner technical rings
            drawCircle(
                color = Color(0xFF00E5FF).copy(alpha = 0.2f),
                radius = radius * 0.7f,
                style = Stroke(width = 2f)
            )
            
            // Axis indicators
            if (isVerticalOnly) {
                drawLine(
                    color = Color(0xFF00E5FF).copy(alpha = 0.3f),
                    start = Offset(center.x, center.y - radius),
                    end = Offset(center.x, center.y + radius),
                    strokeWidth = 2f
                )
            } else if (isHorizontalOnly) {
                drawLine(
                    color = Color(0xFF00E5FF).copy(alpha = 0.3f),
                    start = Offset(center.x - radius, center.y),
                    end = Offset(center.x + radius, center.y),
                    strokeWidth = 2f
                )
            }

            // Glowing Red thumb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF1744), Color(0xFFFF1744).copy(alpha = 0.5f), Color.Transparent),
                    center = center + dotOffset,
                    radius = thumbSize * 1.5f
                ),
                radius = thumbSize * 1.2f,
                center = center + dotOffset
            )
            
            drawCircle(
                color = Color(0xFFFF1744),
                radius = thumbSize,
                center = center + dotOffset
            )
            
            // Thumb surface detail
            drawCircle(
                color = Color.White.copy(alpha = 0.4f),
                radius = thumbSize * 0.8f,
                center = center + dotOffset,
                style = Stroke(width = 3f)
            )
        }
    }
}
