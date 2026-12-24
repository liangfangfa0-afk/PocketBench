package com.ljj.PocketBench.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 关于应用页的流光背景。
 *
 * 结构参考 LSPosed 2.x 关于页的视觉：深蓝到紫色的斜向渐变底，叠加多团低透明度的
 * 径向柔光，按不同相位缓慢漂移。使用单个 Canvas 绘制，动画值只在绘制阶段读取，
 * 不触发逐帧重组；离开关于页后淡出并停止动画。
 */
@Composable
internal fun AboutPageFlowBackground(
    active: Boolean,
    dark: Boolean,
    modifier: Modifier = Modifier,
) {
    val alpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "aboutFlowBackgroundAlpha",
    )
    if (alpha <= 0.001f) return

    val transition = rememberInfiniteTransition(label = "aboutFlowBackground")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 19000, easing = LinearEasing),
        ),
        label = "aboutFlowBackgroundPhase",
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha }
            .clearAndSetSemantics {},
    ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        if (dark) drawDarkFlow(phase) else drawLightFlow(phase)
    }
}

private fun DrawScope.drawDarkFlow(phase: Float) {
    val w = size.width
    val h = size.height

    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFF0B1F58),
                0.32f to Color(0xFF13235B),
                0.58f to Color(0xFF1C2057),
                0.82f to Color(0xFF30163F),
                1.00f to Color(0xFF3B1638),
            ),
            start = Offset(0f, h * 0.12f),
            end = Offset(w, h * 0.62f),
        ),
    )
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0x0006194E), Color(0x0006194E), Color(0x8C06194E)),
            start = Offset(0f, h * 0.46f),
            end = Offset(0f, h),
        ),
    )

    drawFlowGlow(
        center = Offset(
            x = w * (0.12f + 0.065f * sin(phase + 0.4f)),
            y = h * (0.28f + 0.085f * sin(phase + 1.6f)),
        ),
        radius = w * 0.95f,
        color = Color(0xFF2E6BFF),
        peakAlpha = 0.42f,
        midAlpha = 0.14f,
    )
    drawFlowGlow(
        center = Offset(
            x = w * (0.88f + 0.060f * cos(phase + 0.7f)),
            y = h * (0.22f + 0.090f * sin(phase + 2.3f)),
        ),
        radius = w * 0.92f,
        color = Color(0xFF8A35D8),
        peakAlpha = 0.38f,
        midAlpha = 0.12f,
    )
    drawFlowGlow(
        center = Offset(
            x = w * (0.86f + 0.045f * sin(phase + 3.1f)),
            y = h * (0.08f + 0.035f * cos(phase + 0.2f)),
        ),
        radius = w * 0.66f,
        color = Color(0xFF9A315F),
        peakAlpha = 0.28f,
        midAlpha = 0.09f,
    )
    drawFlowGlow(
        center = Offset(
            x = w * (0.48f + 0.18f * sin(phase + 2.0f)),
            y = h * (0.80f + 0.060f * cos(phase + 1.0f)),
        ),
        radius = w * 0.98f,
        color = Color(0xFF2A4DFF),
        peakAlpha = 0.30f,
        midAlpha = 0.10f,
    )
    drawFlowGlow(
        center = Offset(
            x = w * (0.50f + 0.04f * sin(phase + 1.2f)),
            y = h * (0.33f + 0.04f * cos(phase + 2.7f)),
        ),
        radius = w * 0.56f,
        color = Color(0xFF6F8CFF),
        peakAlpha = 0.14f,
        midAlpha = 0.05f,
    )
}

private fun DrawScope.drawLightFlow(phase: Float) {
    val w = size.width
    val h = size.height

    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFFEAF2FF),
                0.34f to Color(0xFFF0ECFF),
                0.68f to Color(0xFFF9EAF4),
                1.00f to Color(0xFFE7EEFF),
            ),
            start = Offset(0f, h * 0.10f),
            end = Offset(w, h * 0.66f),
        ),
    )

    drawFlowGlow(
        center = Offset(
            x = w * (0.12f + 0.065f * sin(phase + 0.4f)),
            y = h * (0.28f + 0.085f * sin(phase + 1.6f)),
        ),
        radius = w * 0.95f,
        color = Color(0xFF7FB3FF),
        peakAlpha = 0.46f,
        midAlpha = 0.15f,
    )
    drawFlowGlow(
        center = Offset(
            x = w * (0.88f + 0.060f * cos(phase + 0.7f)),
            y = h * (0.22f + 0.090f * sin(phase + 2.3f)),
        ),
        radius = w * 0.92f,
        color = Color(0xFFC59BFF),
        peakAlpha = 0.40f,
        midAlpha = 0.13f,
    )
    drawFlowGlow(
        center = Offset(
            x = w * (0.86f + 0.045f * sin(phase + 3.1f)),
            y = h * (0.08f + 0.035f * cos(phase + 0.2f)),
        ),
        radius = w * 0.66f,
        color = Color(0xFFFFB2C8),
        peakAlpha = 0.32f,
        midAlpha = 0.10f,
    )
    drawFlowGlow(
        center = Offset(
            x = w * (0.48f + 0.18f * sin(phase + 2.0f)),
            y = h * (0.80f + 0.060f * cos(phase + 1.0f)),
        ),
        radius = w * 0.98f,
        color = Color(0xFF8CD8FF),
        peakAlpha = 0.36f,
        midAlpha = 0.12f,
    )
    drawFlowGlow(
        center = Offset(
            x = w * (0.50f + 0.04f * sin(phase + 1.2f)),
            y = h * (0.33f + 0.04f * cos(phase + 2.7f)),
        ),
        radius = w * 0.56f,
        color = Color.White,
        peakAlpha = 0.38f,
        midAlpha = 0.12f,
    )
}

private fun DrawScope.drawFlowGlow(
    center: Offset,
    radius: Float,
    color: Color,
    peakAlpha: Float,
    midAlpha: Float,
) {
    drawRect(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to color.copy(alpha = peakAlpha),
                0.42f to color.copy(alpha = midAlpha),
                1.00f to color.copy(alpha = 0f),
            ),
            center = center,
            radius = radius,
        ),
    )
}