package com.sagarchauhan.moneytrack.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset

object GlassMotion {
    val LiquidSpring = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = 380f
    )

    val LiquidDpSpring = spring<Dp>(
        dampingRatio = 0.82f,
        stiffness = 380f
    )

    val LiquidOffsetSpring = spring<IntOffset>(
        dampingRatio = 0.84f,
        stiffness = 360f
    )

    val TactileBounce = spring<Float>(
        dampingRatio = 0.65f,
        stiffness = 500f
    )
}

fun Modifier.glassPressEffect(
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = GlassMotion.TactileBounce,
        label = "glassCardScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null
        ) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}
