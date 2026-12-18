package com.example.ui.theme

import android.graphics.BlurMaskFilter
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.UiSurfaceStyle

/**
 * Crisp zero-glow backdrop so both 3D Claymorphism and iPhone Liquid Glass sit cleanly on #FFFFFF / #000000.
 */
fun Modifier.hyrifyAtmosphericBackdrop(palette: HyrifyClayPalette): Modifier = drawBehind {
    drawRect(color = palette.background)
}

/**
 * Physical 3D Claymorphism vs iPhone Liquid Glass renderer.
 */
fun Modifier.claySurface(
    cornerRadius: Dp = 24.dp,
    surfaceColor: Color? = null,
    palette: HyrifyClayPalette,
    isAccent: Boolean = false
): Modifier = drawBehind {
    val radiusPx = cornerRadius.toPx()

    if (palette.surfaceStyle == UiSurfaceStyle.IPHONE_GLASS) {
        val baseGlass = when {
            isAccent -> palette.primary.copy(alpha = if (palette.isDark) 0.88f else 0.92f)
            surfaceColor == null -> palette.glassSurface
            surfaceColor.alpha < 0.99f -> surfaceColor.compositeOver(palette.glassSurface)
            else -> surfaceColor.copy(alpha = if (palette.isDark) 0.78f else 0.86f)
        }
        val bottomGlass = when {
            isAccent -> palette.primaryDark.copy(alpha = if (palette.isDark) 0.92f else 0.95f)
            else -> baseGlass.copy(alpha = (baseGlass.alpha * 0.86f).coerceIn(0.45f, 0.95f))
        }
        // Soft diffused iOS ambient drop shadow
        drawIntoCanvas { canvas ->
            val shadowPaint = Paint().apply {
                val fw = asFrameworkPaint()
                fw.color = (if (palette.isDark) Color.Black.copy(alpha = 0.70f) else palette.shadowAmbient).toArgb()
                fw.maskFilter = BlurMaskFilter(14.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawRoundRect(
                left = 0f,
                top = 6.dp.toPx(),
                right = size.width,
                bottom = size.height + 6.dp.toPx(),
                radiusX = radiusPx,
                radiusY = radiusPx,
                paint = shadowPaint
            )
        }
        // Translucent frosted glass body
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(baseGlass, bottomGlass),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            ),
            cornerRadius = CornerRadius(radiusPx, radiusPx)
        )
        // Top specular glass sheen
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.45f),
                    Color.Transparent
                )
            ),
            size = size.copy(height = size.height * 0.45f),
            cornerRadius = CornerRadius(radiusPx, radiusPx)
        )
        // Crisp iPhone Liquid Glass rim highlight
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    if (isAccent) Color.White.copy(alpha = 0.45f) else palette.glassBorderTop,
                    palette.glassBorderBottom
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            ),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(width = 1.2.dp.toPx())
        )
    } else {
        // Real 3D Claymorphism (strictly opaque convex body so outer shadow never bleeds through):
        val topColor: Color
        val bottomColor: Color
        when {
            isAccent -> {
                topColor = palette.primaryBright
                bottomColor = palette.primaryDark
            }
            surfaceColor != null && surfaceColor.alpha < 0.99f -> {
                topColor = surfaceColor.compositeOver(palette.surfaceConvexTop)
                bottomColor = surfaceColor.compositeOver(palette.surfaceConvexBottom)
            }
            surfaceColor != null -> {
                topColor = lerp(surfaceColor, Color.White, if (palette.isDark) 0.05f else 0.35f)
                bottomColor = lerp(surfaceColor, Color.Black, if (palette.isDark) 0.22f else 0.05f)
            }
            else -> {
                topColor = palette.surfaceConvexTop
                bottomColor = palette.surfaceConvexBottom
            }
        }

        drawIntoCanvas { canvas ->
            val outerDarkPaint = Paint().apply {
                val fw = asFrameworkPaint()
                fw.color = palette.shadowDark.toArgb()
                fw.maskFilter = BlurMaskFilter(10.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawRoundRect(
                left = 2.dp.toPx(),
                top = 6.dp.toPx(),
                right = size.width + 1.dp.toPx(),
                bottom = size.height + 8.dp.toPx(),
                radiusX = radiusPx,
                radiusY = radiusPx,
                paint = outerDarkPaint
            )
        }

        // Convex 3D clay body fill (100% opaque)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(topColor, bottomColor),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            ),
            cornerRadius = CornerRadius(radiusPx, radiusPx)
        )

        // Subtle outer crisp rim on pure #000000 Dark Mode so clay pieces detach cleanly from black
        if (palette.isDark) {
            drawRoundRect(
                color = if (isAccent) palette.primaryLight.copy(alpha = 0.25f) else palette.border.copy(alpha = 0.72f),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // Puffy inner top-left highlight pillow
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isAccent) 0.34f else if (palette.isDark) 0.16f else 0.85f),
                    Color.Transparent
                ),
                start = Offset.Zero,
                end = Offset(size.width * 0.55f, size.height * 0.55f)
            ),
            topLeft = Offset(1.5.dp.toPx(), 1.5.dp.toPx()),
            size = size.copy(
                width = (size.width - 3.dp.toPx()).coerceAtLeast(1f),
                height = (size.height - 3.dp.toPx()).coerceAtLeast(1f)
            ),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(width = 2.8.dp.toPx())
        )

        // Puffy inner bottom-right depth shadow
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    palette.innerShadow
                ),
                start = Offset(size.width * 0.45f, size.height * 0.45f),
                end = Offset(size.width, size.height)
            ),
            topLeft = Offset(1.5.dp.toPx(), 1.5.dp.toPx()),
            size = size.copy(
                width = (size.width - 3.dp.toPx()).coerceAtLeast(1f),
                height = (size.height - 3.dp.toPx()).coerceAtLeast(1f)
            ),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(width = 2.8.dp.toPx())
        )
    }
}

@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    containerColor: Color? = null,
    isAccent: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val clay = LocalHyrifyClayPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "clay_press_scale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .claySurface(
                cornerRadius = cornerRadius,
                surfaceColor = containerColor,
                palette = clay,
                isAccent = isAccent
            )
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun ClayButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    isSecondary: Boolean = false
) {
    val clay = LocalHyrifyClayPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 550f),
        label = "button_press_scale"
    )

    val fgColor = when {
        !enabled -> clay.textSecondary
        isSecondary -> clay.textPrimary
        else -> Color.White
    }
    val customBg = when {
        !enabled -> clay.surfaceSecondary
        isSecondary -> if (clay.surfaceStyle == UiSurfaceStyle.IPHONE_GLASS) clay.glassSecondary else clay.surfaceSecondary
        else -> null
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .claySurface(
                cornerRadius = 22.dp,
                surfaceColor = customBg,
                palette = clay,
                isAccent = enabled && !isSecondary
            )
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingContent != null) {
                leadingContent()
                Spacer(modifier = Modifier.width(10.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = fgColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ClayIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    tint: Color = LocalHyrifyClayPalette.current.textPrimary,
    containerColor: Color? = null,
    iconSize: Dp = 22.dp
) {
    val clay = LocalHyrifyClayPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 550f),
        label = "icon_press_scale"
    )
    Box(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .claySurface(
                cornerRadius = 24.dp,
                surfaceColor = containerColor,
                palette = clay
            )
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun ClayChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val clay = LocalHyrifyClayPalette.current
    val fg by animateColorAsState(
        targetValue = if (selected) Color.White else clay.textPrimary,
        animationSpec = tween(160),
        label = "chip_fg"
    )
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .claySurface(
                cornerRadius = 22.dp,
                surfaceColor = if (selected) null else if (clay.surfaceStyle == UiSurfaceStyle.IPHONE_GLASS) clay.glassSurface else clay.surface,
                palette = clay,
                isAccent = selected
            )
            .clip(RoundedCornerShape(22.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ClaySkeleton(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    reduceMotion: Boolean = false
) {
    val clay = LocalHyrifyClayPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    if (reduceMotion) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(clay.surfaceSecondary.copy(alpha = 0.65f))
        )
        return
    }
    val baseColor = clay.surfaceSecondary.copy(alpha = if (clay.isDark) 0.55f else 0.78f)
    val highlightColor = if (clay.isDark) {
        clay.primary.copy(alpha = 0.20f)
    } else {
        Color.White.copy(alpha = 0.90f)
    }
    val transition = rememberInfiniteTransition(label = "clay_shimmer")
    val progress by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_progress"
    )
    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                val width = size.width.coerceAtLeast(1f)
                val height = size.height.coerceAtLeast(1f)
                val startX = width * progress
                val endX = startX + width * 0.75f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(baseColor, highlightColor, baseColor),
                        start = Offset(startX, 0f),
                        end = Offset(endX, height * 0.6f)
                    )
                )
            }
    )
}

data class HyrifyNavItem(
    val routeId: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun ClayFloatingBottomNav(
    items: List<HyrifyNavItem>,
    selectedRouteId: String,
    onSelect: (HyrifyNavItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val clay = LocalHyrifyClayPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .claySurface(
                    cornerRadius = 30.dp,
                    palette = clay
                )
                .clip(RoundedCornerShape(30.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val isSelected = item.routeId == selectedRouteId
                    val pillColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            clay.primary.copy(alpha = if (clay.surfaceStyle == UiSurfaceStyle.IPHONE_GLASS) 0.24f else 0.18f)
                        } else Color.Transparent,
                        animationSpec = spring(dampingRatio = 0.75f),
                        label = "nav_pill"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) clay.primary else clay.textSecondary,
                        animationSpec = tween(160),
                        label = "nav_tint"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(pillColor)
                            .then(
                                if (isSelected && clay.surfaceStyle == UiSurfaceStyle.IPHONE_GLASS) {
                                    Modifier.border(
                                        1.dp,
                                        clay.primary.copy(alpha = 0.35f),
                                        RoundedCornerShape(24.dp)
                                    )
                                } else Modifier
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab
                            ) { onSelect(item) }
                            .testTag(item.testTag)
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HyrifyEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.MusicNote,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val clay = LocalHyrifyClayPalette.current
    ClayCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .claySurface(cornerRadius = 29.dp, palette = clay, isAccent = true),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = clay.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = clay.textSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(14.dp))
                ClayButton(
                    text = actionLabel,
                    onClick = onAction,
                    modifier = Modifier.testTag("empty_state_action_button")
                )
            }
        }
    }
}

@Composable
fun HyrifyErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Gagal memuat data"
) {
    val clay = LocalHyrifyClayPalette.current
    ClayCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(HyrifyError.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = HyrifyError,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = clay.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = clay.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            ClayButton(
                text = "Coba Lagi",
                onClick = onRetry,
                icon = Icons.Rounded.Refresh,
                modifier = Modifier.testTag("retry_button")
            )
        }
    }
}
