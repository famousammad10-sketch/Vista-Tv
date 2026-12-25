package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalVistaTokens

/**
 * Remote-control & touch optimized focusable card with smooth spring scale,
 * glowing border ring, hover highlight, and optional long-press / Menu key action.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TvFocusableSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onFocused: (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(18.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    focusedContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    borderWidth: Dp = 2.dp,
    focusScale: Float = 1.045f,
    content: @Composable BoxScope.(isFocused: Boolean) -> Unit
) {
    val tokens = LocalVistaTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val active = isFocused || isHovered

    val scale by animateFloatAsState(
        targetValue = if (active) focusScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tv_tile_scale"
    )
    val elevation by animateDpAsState(
        targetValue = if (active) 14.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "tv_tile_elevation"
    )
    val borderColor by animateColorAsState(
        targetValue = if (active) tokens.focusRing else tokens.glassBorder.copy(alpha = 0.55f),
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "tv_tile_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (active) focusedContainerColor else containerColor,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "tv_tile_bg"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = if (active) tokens.focusRing.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.35f),
                spotColor = if (active) tokens.focusRing.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(bgColor, shape)
            .border(
                border = BorderStroke(if (active) borderWidth else 1.dp, borderColor),
                shape = shape
            )
            .onFocusChanged { focusState ->
                if (focusState.isFocused) {
                    onFocused?.invoke()
                }
            }
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.Menu || event.key == Key.ButtonY) &&
                    onLongClick != null
                ) {
                    onLongClick()
                    true
                } else {
                    false
                }
            }
            .hoverable(interactionSource)
            .focusable(interactionSource = interactionSource)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(
                    color = tokens.focusRing.copy(alpha = 0.35f)
                ),
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        content(active)
    }
}
