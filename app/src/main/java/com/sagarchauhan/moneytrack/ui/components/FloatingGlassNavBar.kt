package com.sagarchauhan.moneytrack.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sagarchauhan.moneytrack.ui.theme.GlassMotion

data class NavTabItem(
    val label: String,
    val icon: ImageVector
)

@Composable
fun FloatingGlassNavBar(
    tabs: List<NavTabItem>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val navShape = RoundedCornerShape(32.dp)

    BoxWithConstraints(
        modifier = modifier
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .fillMaxWidth()
            .height(68.dp)
            .shadow(
                elevation = 16.dp,
                shape = navShape,
                ambientColor = Color(0x268C6D53),
                spotColor = Color(0x338C6D53)
            )
            .clip(navShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xF5FFFDF9),
                        Color(0xE8F7EFE5)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.90f),
                        Color(0xFFDCCBB8).copy(alpha = 0.35f)
                    )
                ),
                shape = navShape
            )
            .padding(6.dp)
    ) {
        val tabWidth = maxWidth / tabs.size

        val indicatorOffset by animateDpAsState(
            targetValue = tabWidth * selectedIndex,
            animationSpec = GlassMotion.LiquidDpSpring,
            label = "glassPillOffset"
        )

        // Sliding Glass Pill
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(tabWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.96f),
                            Color(0xFFF3E6D8).copy(alpha = 0.88f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.95f),
                    shape = RoundedCornerShape(26.dp)
                )
        )

        Row(modifier = Modifier.fillMaxSize()) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = index == selectedIndex
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                val scale by animateFloatAsState(
                    targetValue = when {
                        isPressed -> 0.89f
                        isSelected -> 1.04f
                        else -> 0.96f
                    },
                    animationSpec = GlassMotion.TactileBounce,
                    label = "tabScale"
                )

                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) Color(0xFF2C221E) else Color(0xFF8C7A6B),
                    label = "tabColor"
                )

                Column(
                    modifier = Modifier
                        .width(tabWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            if (!isSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTabSelected(index)
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        color = contentColor,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun GlassScreenTransition(
    selectedTab: Int,
    modifier: Modifier = Modifier,
    content: @Composable (Int) -> Unit
) {
    AnimatedContent(
        targetState = selectedTab,
        modifier = modifier,
        transitionSpec = {
            val direction = if (targetState > initialState) 1 else -1
            (slideInHorizontally(
                animationSpec = GlassMotion.LiquidOffsetSpring,
                initialOffsetX = { fullWidth -> (fullWidth * 0.14f * direction).toInt() }
            ) + fadeIn(animationSpec = GlassMotion.LiquidSpring)) togetherWith
            (slideOutHorizontally(
                animationSpec = GlassMotion.LiquidOffsetSpring,
                targetOffsetX = { fullWidth -> (-fullWidth * 0.14f * direction).toInt() }
            ) + fadeOut(animationSpec = GlassMotion.LiquidSpring))
        },
        label = "screenGlassTransition"
    ) { tabIndex ->
        content(tabIndex)
    }
}
