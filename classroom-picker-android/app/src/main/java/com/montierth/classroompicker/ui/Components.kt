package com.montierth.classroompicker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/**
 * The web app's hard-shadow "card": solid ink offset shadow, thick border,
 * and a press-down translate toward the shadow. The shadow is drawn outside
 * the layout bounds, matching CSS box-shadow behavior.
 */
@Composable
fun HardCard(
    modifier: Modifier = Modifier,
    background: Color = SurfaceC,
    borderWidth: Dp = 3.dp,
    shadowOffset: Dp = 5.dp,
    cornerRadius: Dp = 18.dp,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressDown = pressed && enabled && onClick != null && shadowOffset > 0.dp
    val press = if (pressDown) shadowOffset - 2.dp else 0.dp

    // Outer box wraps the surface; the shadow matches its size and is drawn
    // offset behind it. Sizing modifiers (fillMaxWidth, size) belong to the
    // surface via [modifier].
    Box {
        if (shadowOffset > 0.dp) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset { IntOffset(shadowOffset.roundToPx(), shadowOffset.roundToPx()) }
                    .background(Ink, shape)
            )
        }
        Box(
            Modifier
                .offset { IntOffset(press.roundToPx(), press.roundToPx()) }
                .then(modifier)
                .clip(shape)
                .background(background)
                .border(borderWidth, Ink, shape)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interaction,
                            indication = null,
                            enabled = enabled,
                            onClick = onClick,
                        )
                    } else Modifier
                ),
            content = content,
        )
    }
}

/** Dashed rounded-rect border, like the web app's manage/clear links. */
fun Modifier.dashedBorder(color: Color, strokeWidth: Dp = 2.dp, cornerRadius: Dp = 12.dp): Modifier =
    drawBehind {
        val stroke = Stroke(
            width = strokeWidth.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
        )
        drawRoundRect(
            color = color,
            style = stroke,
            cornerRadius = CornerRadius(cornerRadius.toPx()),
        )
    }

/** Click without ripple (the design uses press-translate instead). */
@Composable
fun Modifier.plainClickable(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    return clickable(
        interactionSource = interaction,
        indication = null,
        enabled = enabled,
        onClick = onClick,
    )
}
