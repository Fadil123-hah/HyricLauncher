package com.dilzx.hyrify.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.dilzx.hyrify.ui.theme.HyrifyPrimary
import com.dilzx.hyrify.ui.theme.HyrifyPrimaryDark
import com.dilzx.hyrify.ui.theme.HyrifyPrimaryLight
import com.dilzx.hyrify.ui.theme.LocalClayPalette
import com.dilzx.hyrify.ui.theme.claySurface

enum class MainTab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Home", Icons.Rounded.Home),
    SEARCH("search", "Search", Icons.Rounded.Search),
    LIBRARY("library", "Library", Icons.Rounded.LibraryMusic),
    PROFILE("profile", "Profile", Icons.Rounded.Person)
}

/**
 * Glossy claymorphic floating bubble bottom bar matching bnf-app + approved v2 mockup.
 */
@Composable
fun BubbleBottomNav(
    activeTab: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalClayPalette.current
    val tabs = MainTab.entries
    val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .height(82.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        val barWidth = maxWidth
        val slotWidth = barWidth / tabs.size
        val bubbleSize = 56.dp
        val targetOffsetX = slotWidth * selectedIndex + (slotWidth - bubbleSize) / 2

        val animatedOffsetX by animateDpAsState(
            targetValue = targetOffsetX,
            animationSpec = spring(
                dampingRatio = 0.65f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "bubbleOffsetX"
        )

        // Floating clay dock
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .claySurface(cornerRadius = 32.dp, elevation = 16.dp)
        )

        // Raised glossy 3D bubble
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = animatedOffsetX, y = 0.dp)
                .size(bubbleSize)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = HyrifyPrimary.copy(alpha = 0.65f),
                    spotColor = HyrifyPrimaryDark.copy(alpha = 0.70f)
                )
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF66EAE2), HyrifyPrimary, HyrifyPrimaryDark),
                        center = Offset(28f, 18f),
                        radius = 120f
                    )
                )
                .border(3.dp, palette.bg, CircleShape)
                .border(1.5.dp, HyrifyPrimaryLight.copy(alpha = 0.8f), CircleShape)
                .drawWithContent {
                    drawContent()
                    // Soft top glossy specular dot
                    drawCircle(
                        color = Color.White.copy(alpha = 0.28f),
                        radius = size.minDimension * 0.22f,
                        center = Offset(size.width * 0.36f, size.height * 0.24f)
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = activeTab.icon,
                contentDescription = activeTab.label,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }

        // Tab hit areas & labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val isSelected = tab == activeTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = if (isSelected) Arrangement.Bottom else Arrangement.Center
                ) {
                    if (!isSelected) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) palette.primary else palette.textSecondary,
                        modifier = Modifier.padding(
                            top = if (isSelected) 0.dp else 3.dp,
                            bottom = if (isSelected) 9.dp else 0.dp
                        )
                    )
                }
            }
        }
    }
}
