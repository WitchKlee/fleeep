package app.fleeep.android.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.fleeep.android.ui.theme.SoftStandardEasing
import app.fleeep.android.ui.theme.SoftTheme

object SoftMotion {
    const val FastMs = 100
    const val NormalMs = 220
    const val PanelMs = 300
}

/**
 * Soft Agent UI 100ms subtle press-scale (0.97) + slight opacity feedback.
 * Automatically respects system reduced-motion preference.
 */
fun Modifier.softClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    shape: Shape? = null,
    role: Role? = null,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val reduced = SoftTheme.reducedMotion

    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) pressedScale else 1f,
        animationSpec = tween(
            durationMillis = if (reduced) 0 else SoftMotion.FastMs,
            easing = SoftStandardEasing
        ),
        label = "soft_press_scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = tween(
            durationMillis = if (reduced) 0 else SoftMotion.FastMs,
            easing = SoftStandardEasing
        ),
        label = "soft_press_alpha"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
        }
        .then(if (shape != null) Modifier.clip(shape) else Modifier)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = onClick
        )
}

/**
 * Floating matte circular icon button (48dp touch target, hairline border, soft shadow, 100ms press scale).
 */
@Composable
fun SoftCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    iconSize: Dp = 21.dp,
    containerColor: Color = SoftTheme.colors.bgSurface,
    iconTint: Color = SoftTheme.colors.textPrimary,
    borderColor: Color? = SoftTheme.colors.border,
    elevation: Dp = 1.5.dp
) {
    Surface(
        modifier = modifier
            .size(size)
            .softClickable(pressedScale = 0.94f, shape = CircleShape, role = Role.Button, onClick = onClick),
        shape = CircleShape,
        color = containerColor,
        border = borderColor?.let { BorderStroke(1.dp, it) },
        shadowElevation = elevation
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Shared large-radius grouped container (28dp radius, hairline border, matte surface)
 * used in Settings and grouped menus per Soft Agent UI spec.
 */
@Composable
fun SoftGroupedCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = SoftTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = c.bgSurface,
        border = BorderStroke(1.dp, c.border),
        shadowElevation = 0.5.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
fun SoftHairlineDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.75.dp,
        color = SoftTheme.colors.divider
    )
}
