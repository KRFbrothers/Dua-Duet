package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DuaThemeTokens

@Composable
internal fun DuaTraceTimeline(
    steps: List<DuaTraceStep>,
    lineColor: Color,
    completedColor: Color,
    failedColor: Color,
    cancelledColor: Color,
    modifier: Modifier = Modifier,
) {
    val spacing = DuaThemeTokens.spacing
    val strokes = DuaThemeTokens.strokes
    val colorScheme = MaterialTheme.colorScheme

    Column(modifier = modifier) {
        steps.forEachIndexed { index, step ->
            val isFirst = index == 0
            val isLast = index == steps.lastIndex
            val dotColor = when (step.outcome) {
                DuaStepOutcome.COMPLETED -> completedColor
                DuaStepOutcome.FAILED -> failedColor
                DuaStepOutcome.CANCELLED -> cancelledColor
            }
            val labelColor = when (step.outcome) {
                DuaStepOutcome.FAILED -> colorScheme.error
                DuaStepOutcome.COMPLETED,
                DuaStepOutcome.CANCELLED,
                -> colorScheme.onSurfaceVariant
            }

            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(spacing.space3),
            ) {
                Canvas(
                    modifier = Modifier
                        .width(spacing.space3)
                        .fillMaxHeight()
                        .clearAndSetSemantics {},
                ) {
                    val centerX = size.width / 2f
                    val dotY = 9.dp.toPx().coerceAtMost(size.height / 2f)
                    val dotRadius = 3.dp.toPx()

                    if (!isFirst) {
                        drawLine(
                            color = lineColor,
                            start = Offset(centerX, 0f),
                            end = Offset(centerX, (dotY - dotRadius - 2.dp.toPx()).coerceAtLeast(0f)),
                            strokeWidth = strokes.hairline.toPx(),
                        )
                    }
                    if (!isLast) {
                        drawLine(
                            color = lineColor,
                            start = Offset(centerX, (dotY + dotRadius + 2.dp.toPx()).coerceAtMost(size.height)),
                            end = Offset(centerX, size.height),
                            strokeWidth = strokes.hairline.toPx(),
                        )
                    }
                    drawCircle(
                        color = dotColor,
                        radius = dotRadius,
                        center = Offset(centerX, dotY),
                    )
                }

                Row(
                    modifier = Modifier.padding(vertical = spacing.space1),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space3),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = step.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = labelColor,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!step.durationLabel.isNullOrBlank()) {
                        Text(
                            text = step.durationLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
