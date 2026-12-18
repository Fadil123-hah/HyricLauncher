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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.shadow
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
 * Floating rounded bottom navigation inspired by the approved bnf-app HTML:
 * a raised claymorphic turquoise bubble slides smoothly to center over the active tab.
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
            .height(78.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        val barWidth = maxWidth
        val slotWidth = barWidth / tabs.size
        val bubbleSize = 52.dp
        val targetOffsetX = slotWidth * selectedIndex + (slotWidth - bubbleSize) / 2

        val animatedOffsetX by animateDpAsState(
            targetValue = targetOffsetX,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "bubbleOffsetX"
        )

        // Pill dock base
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .claySurface(cornerRadius = 28.dp, elevation = 12.dp)
        )

        // Sliding raised bubble
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = animatedOffsetX, y = 0.dp)
                .size(bubbleSize)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = HyrifyPrimaryDark.copy(alpha = 0.55f),
                    spotColor = HyrifyPrimaryDark.copy(alpha = 0.55f)
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(listOf(HyrifyPrimary, HyrifyPrimaryDark))
                )
                .border(2.dp, palette.bg, CircleShape)
                .border(1.dp, HyrifyPrimaryLight.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = activeTab.icon,
                contentDescription = activeTab.label,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        // Tab targets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val isSelected = tab == activeTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(62.dp)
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
                            top = if (isSelected) 0.dp else 2.dp,
                            bottom = if (isSelected) 8.dp else 0.dp
                        )
                    )
                }
            }
        }
    }
}
