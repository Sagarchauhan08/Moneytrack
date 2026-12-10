package com.moneytrack.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneytrack.ui.theme.LocalGlassTokens
import java.io.File

/**
 * Full-screen warm/dark ambient gradient background with soft ambient glow orbs.
 * Keeps content sharp and readable without muddy blur over text.
 */
@Composable
fun GlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = LocalGlassTokens.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    0.0f to tokens.bgTop,
                    0.55f to tokens.bgMid,
                    1.0f to tokens.bgBottom
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tokens.orbPrimary, Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.08f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.92f, size.height * 0.08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tokens.orbSecondary, Color.Transparent),
                    center = Offset(size.width * 0.08f, size.height * 0.38f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.08f, size.height * 0.38f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tokens.orbTertiary, Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.85f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.88f, size.height * 0.85f)
            )
        }
        content()
    }
}

/**
 * Frosted glass card container with top specular edge highlight and subtle elevation.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    radius: Dp = 24.dp,
    fillColor: Color? = null,
    borderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "cardPressScale"
    )

    val shape = RoundedCornerShape(radius)
    val resolvedFill = fillColor ?: tokens.cardFill
    val resolvedBorder = borderColor ?: tokens.borderColor

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (tokens.isDark) 8.dp else 4.dp,
                shape = shape,
                ambientColor = tokens.shadowColor,
                spotColor = tokens.shadowColor
            )
            .clip(shape)
            .background(resolvedFill)
            .border(1.dp, resolvedBorder, shape)
            .drawWithContent {
                drawContent()
                drawLine(
                    color = tokens.topHighlight,
                    start = Offset(radius.toPx() * 0.5f, 1f),
                    end = Offset(size.width - radius.toPx() * 0.5f, 1f),
                    strokeWidth = 1.5f
                )
            }
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(contentPadding)
    ) {
        Column(content = content)
    }
}

/**
 * Accent gradient hero card for Calendar balance & Reports summary.
 */
@Composable
fun AccentGlassCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = tokens.accentEnd.copy(alpha = 0.28f),
                spotColor = tokens.accentEnd.copy(alpha = 0.28f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(tokens.heroStart, tokens.heroEnd)
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.32f), shape)
            .padding(contentPadding)
    ) {
        Column(content = content)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalGlassTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = tokens.sheetFill,
        contentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            content = content
        )
    }
}

enum class GlassButtonVariant { PRIMARY, GLASS }

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: GlassButtonVariant = GlassButtonVariant.PRIMARY,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val tokens = LocalGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "btnScale"
    )
    val shape = RoundedCornerShape(24.dp)

    val bgModifier = when (variant) {
        GlassButtonVariant.PRIMARY -> Modifier.background(
            Brush.linearGradient(listOf(tokens.accentStart, tokens.accentEnd))
        )
        GlassButtonVariant.GLASS -> Modifier
            .background(tokens.cardFill)
            .border(1.dp, tokens.borderColor, shape)
    }
    val contentColor = when (variant) {
        GlassButtonVariant.PRIMARY -> Color.White
        GlassButtonVariant.GLASS -> tokens.textPrimary
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
            }
            .clip(shape)
            .then(bgModifier)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    containerColor: Color? = null
) {
    val tokens = LocalGlassTokens.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(containerColor ?: tokens.cardFill)
            .border(1.dp, tokens.borderColor, CircleShape)
            .semantics { this.contentDescription = contentDescription }
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint ?: tokens.textPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun GlassField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    isPassword: Boolean = false,
    isHeroAmount: Boolean = false,
    prefixText: String? = null,
    readOnly: Boolean = false,
    trailingIcon: ImageVector? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onClick: (() -> Unit)? = null
) {
    val tokens = LocalGlassTokens.current
    val shape = RoundedCornerShape(16.dp)

    if (onClick != null) {
        // Clickable selector field (Date, Time, Category, Account dropdown)
        Box(
            modifier = modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .clip(shape)
                .background(tokens.rowFill)
                .border(1.dp, tokens.borderColor, shape)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        color = tokens.textMuted
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = value.ifBlank { placeholder },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (value.isBlank()) tokens.textMuted else tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = trailingIcon ?: Icons.Rounded.KeyboardArrowDown,
                    contentDescription = label,
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    } else {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            readOnly = readOnly,
            singleLine = true,
            label = { Text(label, fontSize = 12.sp) },
            placeholder = if (placeholder.isNotEmpty()) {
                { Text(placeholder, color = tokens.textMuted) }
            } else null,
            prefix = if (prefixText != null) {
                {
                    Text(
                        text = prefixText,
                        fontSize = if (isHeroAmount) 28.sp else 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accentStart
                    )
                }
            } else null,
            textStyle = TextStyle(
                fontSize = if (isHeroAmount) 30.sp else 16.sp,
                fontWeight = if (isHeroAmount) FontWeight.Bold else FontWeight.Normal,
                color = tokens.textPrimary
            ),
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = keyboardOptions,
            shape = shape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = tokens.rowFill,
                unfocusedContainerColor = tokens.rowFill,
                focusedBorderColor = tokens.accentStart,
                unfocusedBorderColor = tokens.borderColor,
                focusedLabelColor = tokens.accentStart,
                unfocusedLabelColor = tokens.textMuted,
                cursorColor = tokens.accentStart
            ),
            modifier = modifier.fillMaxWidth()
        )
    }
}

@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val containerShape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(containerShape)
            .background(tokens.rowFill)
            .border(1.dp, tokens.borderColor, containerShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val pillBg by animateColorAsState(
                targetValue = if (selected) tokens.accentStart else Color.Transparent,
                animationSpec = tween(durationMillis = 200),
                label = "segmentBg"
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) Color.White else tokens.textSecondary,
                animationSpec = tween(durationMillis = 200),
                label = "segmentText"
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(pillBg)
                    .clickable { onSelect(index) }
            ) {
                Text(
                    text = label,
                    color = textColor,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Top-left front-screen profile badge with user name and stored photo.
 */
@Composable
fun ProfileHeaderBadge(
    userName: String,
    photoPath: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val bitmap = remember(photoPath) {
        if (photoPath.isNotBlank() && File(photoPath).exists()) {
            runCatching { BitmapFactory.decodeFile(photoPath)?.asImageBitmap() }.getOrNull()
        } else null
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(tokens.cardFill)
            .border(1.dp, tokens.borderColor, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(tokens.accentStart.copy(alpha = 0.16f))
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "Profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = "Profile photo",
                    tint = tokens.accentStart,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = userName.ifBlank { "Money Track" },
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Personal Ledger",
                fontSize = 11.sp,
                color = tokens.textMuted
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = "Edit profile",
            tint = tokens.textMuted,
            modifier = Modifier.size(13.dp)
        )
    }
}

@Composable
fun AmountPill(
    formattedAmount: String,
    isIncome: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val bg = if (isIncome) tokens.incomePillBg else tokens.expensePillBg
    val fg = if (isIncome) tokens.incomePillText else tokens.expensePillText

    Surface(
        color = bg,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Text(
            text = formattedAmount,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun GlassProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    fillColor: Color? = null,
    height: Dp = 8.dp
) {
    val tokens = LocalGlassTokens.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "progressAnim"
    )
    val shape = RoundedCornerShape(height / 2)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(if (tokens.isDark) Color.White.copy(alpha = 0.18f) else Color(0xFFD6CEC2).copy(alpha = 0.45f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .height(height)
                .clip(shape)
                .background(fillColor ?: tokens.accentStart)
        )
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    subValue: String? = null,
    containerColor: Color? = null,
    textColor: Color = Color.White,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(containerColor ?: tokens.rowFill)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = textColor.copy(alpha = 0.82f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!subValue.isNullOrBlank()) {
            Text(
                text = subValue,
                fontSize = 11.sp,
                color = textColor.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
