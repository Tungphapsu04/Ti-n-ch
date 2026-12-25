package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalBrowserTheme

fun extensionIconFor(key: String): ImageVector = when (key) {
    "shield" -> Icons.Rounded.Shield
    "dark_mode" -> Icons.Rounded.DarkMode
    "visibility" -> Icons.Rounded.Visibility
    "movie" -> Icons.Rounded.Movie
    "swap_vert" -> Icons.Rounded.SwapVert
    "speed" -> Icons.Rounded.Speed
    "translate" -> Icons.Rounded.Translate
    "cleaning_services" -> Icons.Rounded.CleaningServices
    "code" -> Icons.Rounded.Code
    else -> Icons.Rounded.Extension
}

/**
 * VR-friendly icon button with guaranteed 48.dp touch target,
 * crisp hover feedback for Meta Quest 3S laser pointer, and hand cursor support.
 */
@Composable
fun VrIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color? = null,
    activeBg: Color? = null,
    iconSize: Dp = 20.dp,
    testTag: String? = null,
) {
    val theme = LocalBrowserTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val bgColor = when {
        activeBg != null -> activeBg
        isHovered && enabled -> theme.textPrimary.copy(alpha = 0.12f)
        else -> Color.Transparent
    }
    val finalTint = when {
        !enabled -> theme.textSecondary.copy(alpha = 0.35f)
        tint != null -> tint
        else -> theme.textPrimary.copy(alpha = 0.9f)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .hoverable(interactionSource = interactionSource, enabled = enabled)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = finalTint,
            modifier = Modifier.size(iconSize),
        )
    }
}
