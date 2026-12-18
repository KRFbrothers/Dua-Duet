package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

internal fun DrawScope.drawDuotoneChannelIcon(
    icon: DuaChannelIcon,
    fillColor: Color,
    strokeColor: Color,
) {
    val w = size.width
    val h = size.height
    val s = Stroke(
        width = (w * 0.068f).coerceAtLeast(1.4f),
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
    )

    fun p(x: Float, y: Float) = Offset(x * w, y * h)

    fun fillAndStroke(path: Path, fill: Boolean = true) {
        if (fill) drawPath(path = path, color = fillColor)
        drawPath(path = path, color = strokeColor, style = s)
    }

    when (icon) {
        DuaChannelIcon.CHECK -> {
            val topLeft = p(0.16f, 0.18f)
            val boxSize = Size(w * 0.66f, h * 0.66f)
            val cr = CornerRadius(w * 0.08f, h * 0.08f)
            drawRoundRect(color = fillColor, topLeft = topLeft, size = boxSize, cornerRadius = cr)
            drawRoundRect(color = strokeColor, topLeft = topLeft, size = boxSize, cornerRadius = cr, style = s)
            val check = Path().apply {
                moveTo(w * 0.30f, h * 0.50f)
                lineTo(w * 0.45f, h * 0.64f)
                lineTo(w * 0.84f, h * 0.24f)
            }
            drawPath(check, color = strokeColor, style = s)
        }

        DuaChannelIcon.CALENDAR -> {
            val body = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        rect = Rect(w * 0.15f, h * 0.22f, w * 0.85f, h * 0.84f),
                        cornerRadius = CornerRadius(w * 0.10f, h * 0.10f),
                    )
                )
            }
            drawPath(body, color = fillColor)
            // White/clear bottom body with tinted top header band
            drawRect(
                color = fillColor,
                topLeft = Offset(w * 0.16f, h * 0.23f),
                size = Size(w * 0.68f, h * 0.19f),
            )
            drawPath(body, color = strokeColor, style = s)
            drawLine(strokeColor, p(0.16f, 0.42f), p(0.84f, 0.42f), strokeWidth = s.width, cap = StrokeCap.Round)
            drawLine(strokeColor, p(0.34f, 0.13f), p(0.34f, 0.29f), strokeWidth = s.width, cap = StrokeCap.Round)
            drawLine(strokeColor, p(0.66f, 0.13f), p(0.66f, 0.29f), strokeWidth = s.width, cap = StrokeCap.Round)
        }

        DuaChannelIcon.MAIL -> {
            val env = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        rect = Rect(w * 0.13f, h * 0.24f, w * 0.87f, h * 0.76f),
                        cornerRadius = CornerRadius(w * 0.08f, h * 0.08f),
                    )
                )
            }
            val flap = Path().apply {
                moveTo(w * 0.15f, h * 0.27f)
                lineTo(w * 0.50f, h * 0.55f)
                lineTo(w * 0.85f, h * 0.27f)
            }
            drawPath(flap, color = fillColor)
            drawPath(env, color = strokeColor, style = s)
            drawPath(flap, color = strokeColor, style = s)
        }

        DuaChannelIcon.FINANCE -> {
            val r = w * 0.36f
            drawCircle(color = fillColor, radius = r, center = p(0.50f, 0.50f))
            drawCircle(color = strokeColor, radius = r, center = p(0.50f, 0.50f), style = s)
            drawLine(strokeColor, p(0.50f, 0.28f), p(0.50f, 0.72f), strokeWidth = s.width, cap = StrokeCap.Round)
            val dollar = Path().apply {
                moveTo(w * 0.60f, h * 0.36f)
                cubicTo(w * 0.57f, h * 0.31f, w * 0.39f, h * 0.31f, w * 0.39f, h * 0.41f)
                cubicTo(w * 0.39f, h * 0.50f, w * 0.61f, h * 0.49f, w * 0.61f, h * 0.59f)
                cubicTo(w * 0.61f, h * 0.69f, w * 0.42f, h * 0.69f, w * 0.39f, h * 0.63f)
            }
            drawPath(dollar, color = strokeColor, style = s)
        }

        DuaChannelIcon.ANALYTICS -> {
            val bars = listOf(
                Rect(w * 0.17f, h * 0.56f, w * 0.33f, h * 0.82f),
                Rect(w * 0.42f, h * 0.38f, w * 0.58f, h * 0.82f),
                Rect(w * 0.67f, h * 0.20f, w * 0.83f, h * 0.82f),
            )
            bars.forEach { rect ->
                val cr = CornerRadius(w * 0.04f, h * 0.04f)
                drawRoundRect(fillColor, rect.topLeft, rect.size, cr)
                drawRoundRect(strokeColor, rect.topLeft, rect.size, cr, style = s)
            }
        }

        DuaChannelIcon.GLOBE -> {
            val r = w * 0.36f
            drawCircle(color = fillColor, radius = r, center = p(0.50f, 0.50f))
            drawCircle(color = strokeColor, radius = r, center = p(0.50f, 0.50f), style = s)
            drawOval(
                color = strokeColor,
                topLeft = p(0.32f, 0.14f),
                size = Size(w * 0.36f, h * 0.72f),
                style = s,
            )
            drawLine(strokeColor, p(0.15f, 0.50f), p(0.85f, 0.50f), strokeWidth = s.width, cap = StrokeCap.Round)
        }

        DuaChannelIcon.LOCATION -> {
            val pin = Path().apply {
                moveTo(w * 0.50f, h * 0.86f)
                cubicTo(w * 0.24f, h * 0.62f, w * 0.22f, h * 0.46f, w * 0.22f, h * 0.39f)
                cubicTo(w * 0.22f, h * 0.22f, w * 0.35f, h * 0.13f, w * 0.50f, h * 0.13f)
                cubicTo(w * 0.65f, h * 0.13f, w * 0.78f, h * 0.22f, w * 0.78f, h * 0.39f)
                cubicTo(w * 0.78f, h * 0.46f, w * 0.76f, h * 0.62f, w * 0.50f, h * 0.86f)
                close()
            }
            fillAndStroke(pin)
            drawCircle(color = strokeColor, radius = w * 0.10f, center = p(0.50f, 0.39f), style = s)
        }

        DuaChannelIcon.HOME -> {
            val house = Path().apply {
                moveTo(w * 0.15f, h * 0.46f)
                lineTo(w * 0.50f, h * 0.16f)
                lineTo(w * 0.85f, h * 0.46f)
                lineTo(w * 0.80f, h * 0.46f)
                lineTo(w * 0.80f, h * 0.83f)
                lineTo(w * 0.58f, h * 0.83f)
                lineTo(w * 0.58f, h * 0.58f)
                lineTo(w * 0.42f, h * 0.58f)
                lineTo(w * 0.42f, h * 0.83f)
                lineTo(w * 0.20f, h * 0.83f)
                lineTo(w * 0.20f, h * 0.46f)
                close()
            }
            fillAndStroke(house)
        }

        DuaChannelIcon.CUBE -> {
            val hex = Path().apply {
                moveTo(w * 0.50f, h * 0.14f)
                lineTo(w * 0.82f, h * 0.32f)
                lineTo(w * 0.82f, h * 0.68f)
                lineTo(w * 0.50f, h * 0.86f)
                lineTo(w * 0.18f, h * 0.68f)
                lineTo(w * 0.18f, h * 0.32f)
                close()
            }
            val rightFace = Path().apply {
                moveTo(w * 0.50f, h * 0.50f)
                lineTo(w * 0.82f, h * 0.32f)
                lineTo(w * 0.82f, h * 0.68f)
                lineTo(w * 0.50f, h * 0.86f)
                close()
            }
            drawPath(rightFace, color = fillColor)
            drawPath(hex, color = strokeColor, style = s)
            drawLine(strokeColor, p(0.18f, 0.32f), p(0.50f, 0.50f), strokeWidth = s.width, cap = StrokeCap.Round)
            drawLine(strokeColor, p(0.82f, 0.32f), p(0.50f, 0.50f), strokeWidth = s.width, cap = StrokeCap.Round)
            drawLine(strokeColor, p(0.50f, 0.50f), p(0.50f, 0.86f), strokeWidth = s.width, cap = StrokeCap.Round)
        }

        DuaChannelIcon.MEDIA -> {
            val card = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        rect = Rect(w * 0.14f, h * 0.24f, w * 0.78f, h * 0.72f),
                        cornerRadius = CornerRadius(w * 0.08f, h * 0.08f),
                    )
                )
            }
            val play = Path().apply {
                moveTo(w * 0.40f, h * 0.37f)
                lineTo(w * 0.59f, h * 0.48f)
                lineTo(w * 0.40f, h * 0.59f)
                close()
            }
            val backLine = Path().apply {
                moveTo(w * 0.26f, h * 0.82f)
                lineTo(w * 0.86f, h * 0.82f)
                lineTo(w * 0.86f, h * 0.34f)
            }
            drawPath(play, color = fillColor)
            drawPath(card, color = strokeColor, style = s)
            drawPath(play, color = strokeColor, style = s)
            drawPath(backLine, color = strokeColor, style = s)
        }

        DuaChannelIcon.FOLDER -> {
            val folder = Path().apply {
                moveTo(w * 0.14f, h * 0.26f)
                lineTo(w * 0.42f, h * 0.26f)
                lineTo(w * 0.50f, h * 0.36f)
                lineTo(w * 0.86f, h * 0.36f)
                lineTo(w * 0.86f, h * 0.78f)
                lineTo(w * 0.14f, h * 0.78f)
                close()
            }
            fillAndStroke(folder)
        }

        DuaChannelIcon.WRITE -> {
            val pen = Path().apply {
                moveTo(w * 0.20f, h * 0.80f)
                lineTo(w * 0.26f, h * 0.58f)
                lineTo(w * 0.68f, h * 0.16f)
                lineTo(w * 0.84f, h * 0.32f)
                lineTo(w * 0.42f, h * 0.74f)
                close()
            }
            fillAndStroke(pen)
            drawLine(strokeColor, p(0.58f, 0.26f), p(0.74f, 0.42f), strokeWidth = s.width, cap = StrokeCap.Round)
        }

        DuaChannelIcon.SEARCH -> {
            val c = p(0.42f, 0.42f)
            val r = w * 0.25f
            drawCircle(color = fillColor, radius = r, center = c)
            drawCircle(color = strokeColor, radius = r, center = c, style = s)
            drawLine(strokeColor, p(0.60f, 0.60f), p(0.84f, 0.84f), strokeWidth = s.width * 1.15f, cap = StrokeCap.Round)
        }

        DuaChannelIcon.HEART -> {
            val heart = Path().apply {
                moveTo(w * 0.50f, h * 0.82f)
                cubicTo(w * 0.18f, h * 0.62f, w * 0.12f, h * 0.36f, w * 0.28f, h * 0.24f)
                cubicTo(w * 0.39f, h * 0.16f, w * 0.49f, h * 0.25f, w * 0.50f, h * 0.33f)
                cubicTo(w * 0.51f, h * 0.25f, w * 0.61f, h * 0.16f, w * 0.72f, h * 0.24f)
                cubicTo(w * 0.88f, h * 0.36f, w * 0.82f, h * 0.62f, w * 0.50f, h * 0.82f)
                close()
            }
            fillAndStroke(heart)
        }

        DuaChannelIcon.PEOPLE -> {
            drawCircle(fillColor, radius = w * 0.13f, center = p(0.38f, 0.33f))
            drawCircle(strokeColor, radius = w * 0.13f, center = p(0.38f, 0.33f), style = s)
            drawCircle(fillColor, radius = w * 0.10f, center = p(0.67f, 0.38f))
            drawCircle(strokeColor, radius = w * 0.10f, center = p(0.67f, 0.38f), style = s)
            val body1 = Path().apply {
                moveTo(w * 0.16f, h * 0.78f)
                cubicTo(w * 0.16f, h * 0.56f, w * 0.60f, h * 0.56f, w * 0.60f, h * 0.78f)
            }
            val body2 = Path().apply {
                moveTo(w * 0.60f, h * 0.60f)
                cubicTo(w * 0.74f, h * 0.60f, w * 0.84f, h * 0.66f, w * 0.84f, h * 0.78f)
            }
            drawPath(body1, color = fillColor)
            drawPath(body1, color = strokeColor, style = s)
            drawPath(body2, color = strokeColor, style = s)
        }

        DuaChannelIcon.WORK -> {
            val cr = CornerRadius(w * 0.08f, h * 0.08f)
            drawRoundRect(fillColor, p(0.14f, 0.32f), Size(w * 0.72f, h * 0.48f), cr)
            drawRoundRect(strokeColor, p(0.14f, 0.32f), Size(w * 0.72f, h * 0.48f), cr, style = s)
            val handle = Path().apply {
                moveTo(w * 0.36f, h * 0.32f)
                lineTo(w * 0.36f, h * 0.21f)
                lineTo(w * 0.64f, h * 0.21f)
                lineTo(w * 0.64f, h * 0.32f)
            }
            drawPath(handle, color = strokeColor, style = s)
            drawLine(strokeColor, p(0.14f, 0.52f), p(0.86f, 0.52f), strokeWidth = s.width, cap = StrokeCap.Round)
        }

        DuaChannelIcon.BOOK -> {
            val book = Path().apply {
                moveTo(w * 0.14f, h * 0.24f)
                cubicTo(w * 0.30f, h * 0.22f, w * 0.44f, h * 0.25f, w * 0.50f, h * 0.33f)
                cubicTo(w * 0.56f, h * 0.25f, w * 0.70f, h * 0.22f, w * 0.86f, h * 0.24f)
                lineTo(w * 0.86f, h * 0.76f)
                cubicTo(w * 0.70f, h * 0.74f, w * 0.56f, h * 0.76f, w * 0.50f, h * 0.82f)
                cubicTo(w * 0.44f, h * 0.76f, w * 0.30f, h * 0.74f, w * 0.14f, h * 0.76f)
                close()
            }
            fillAndStroke(book)
            drawLine(strokeColor, p(0.50f, 0.33f), p(0.50f, 0.82f), strokeWidth = s.width, cap = StrokeCap.Round)
        }

        DuaChannelIcon.TRAVEL -> {
            val plane = Path().apply {
                moveTo(w * 0.50f, h * 0.14f)
                lineTo(w * 0.57f, h * 0.38f)
                lineTo(w * 0.86f, h * 0.56f)
                lineTo(w * 0.86f, h * 0.65f)
                lineTo(w * 0.57f, h * 0.56f)
                lineTo(w * 0.56f, h * 0.76f)
                lineTo(w * 0.67f, h * 0.84f)
                lineTo(w * 0.67f, h * 0.89f)
                lineTo(w * 0.50f, h * 0.84f)
                lineTo(w * 0.33f, h * 0.89f)
                lineTo(w * 0.33f, h * 0.84f)
                lineTo(w * 0.44f, h * 0.76f)
                lineTo(w * 0.43f, h * 0.56f)
                lineTo(w * 0.14f, h * 0.65f)
                lineTo(w * 0.14f, h * 0.56f)
                lineTo(w * 0.43f, h * 0.38f)
                close()
            }
            fillAndStroke(plane)
        }

        DuaChannelIcon.CAR -> {
            val car = Path().apply {
                moveTo(w * 0.22f, h * 0.48f)
                lineTo(w * 0.32f, h * 0.28f)
                lineTo(w * 0.68f, h * 0.28f)
                lineTo(w * 0.78f, h * 0.48f)
                lineTo(w * 0.86f, h * 0.52f)
                lineTo(w * 0.86f, h * 0.74f)
                lineTo(w * 0.14f, h * 0.74f)
                lineTo(w * 0.14f, h * 0.52f)
                close()
            }
            fillAndStroke(car)
            drawLine(strokeColor, p(0.22f, 0.48f), p(0.78f, 0.48f), strokeWidth = s.width, cap = StrokeCap.Round)
            drawCircle(fillColor, radius = w * 0.08f, center = p(0.30f, 0.74f))
            drawCircle(strokeColor, radius = w * 0.08f, center = p(0.30f, 0.74f), style = s)
            drawCircle(fillColor, radius = w * 0.08f, center = p(0.70f, 0.74f))
            drawCircle(strokeColor, radius = w * 0.08f, center = p(0.70f, 0.74f), style = s)
        }

        DuaChannelIcon.DINING -> {
            drawCircle(fillColor, radius = w * 0.12f, center = p(0.68f, 0.31f))
            drawLine(strokeColor, p(0.30f, 0.16f), p(0.70f, 0.84f), strokeWidth = s.width, cap = StrokeCap.Round)
            drawLine(strokeColor, p(0.70f, 0.16f), p(0.30f, 0.84f), strokeWidth = s.width, cap = StrokeCap.Round)
            val fork = Path().apply {
                moveTo(w * 0.24f, h * 0.16f)
                lineTo(w * 0.34f, h * 0.34f)
                moveTo(w * 0.38f, h * 0.16f)
                lineTo(w * 0.34f, h * 0.34f)
            }
            drawPath(fork, color = strokeColor, style = s)
        }

        DuaChannelIcon.SHOPPING -> {
            val bag = Path().apply {
                moveTo(w * 0.22f, h * 0.36f)
                lineTo(w * 0.78f, h * 0.36f)
                lineTo(w * 0.84f, h * 0.84f)
                lineTo(w * 0.16f, h * 0.84f)
                close()
            }
            fillAndStroke(bag)
            val handle = Path().apply {
                moveTo(w * 0.36f, h * 0.36f)
                cubicTo(w * 0.36f, h * 0.16f, w * 0.64f, h * 0.16f, w * 0.64f, h * 0.36f)
            }
            drawPath(handle, color = strokeColor, style = s)
        }

        DuaChannelIcon.GIFT -> {
            val cr = CornerRadius(w * 0.05f, h * 0.05f)
            drawRoundRect(fillColor, p(0.18f, 0.38f), Size(w * 0.64f, h * 0.46f), cr)
            drawRoundRect(strokeColor, p(0.18f, 0.38f), Size(w * 0.64f, h * 0.46f), cr, style = s)
            drawLine(strokeColor, p(0.14f, 0.48f), p(0.86f, 0.48f), strokeWidth = s.width, cap = StrokeCap.Round)
            drawLine(strokeColor, p(0.50f, 0.38f), p(0.50f, 0.84f), strokeWidth = s.width, cap = StrokeCap.Round)
            val bow = Path().apply {
                moveTo(w * 0.50f, h * 0.38f)
                cubicTo(w * 0.32f, h * 0.38f, w * 0.26f, h * 0.22f, w * 0.40f, h * 0.22f)
                cubicTo(w * 0.46f, h * 0.22f, w * 0.50f, h * 0.32f, w * 0.50f, h * 0.38f)
                cubicTo(w * 0.50f, h * 0.32f, w * 0.54f, h * 0.22f, w * 0.60f, h * 0.22f)
                cubicTo(w * 0.74f, h * 0.22f, w * 0.68f, h * 0.38f, w * 0.50f, h * 0.38f)
            }
            fillAndStroke(bow)
        }

        DuaChannelIcon.GROWTH -> {
            val leafLeft = Path().apply {
                moveTo(w * 0.50f, h * 0.56f)
                cubicTo(w * 0.24f, h * 0.56f, w * 0.20f, h * 0.32f, w * 0.20f, h * 0.24f)
                cubicTo(w * 0.38f, h * 0.22f, w * 0.50f, h * 0.34f, w * 0.50f, h * 0.56f)
            }
            val leafRight = Path().apply {
                moveTo(w * 0.50f, h * 0.56f)
                cubicTo(w * 0.50f, h * 0.38f, w * 0.64f, h * 0.26f, w * 0.80f, h * 0.28f)
                cubicTo(w * 0.80f, h * 0.42f, w * 0.72f, h * 0.56f, w * 0.50f, h * 0.56f)
            }
            fillAndStroke(leafLeft)
            fillAndStroke(leafRight)
            drawLine(strokeColor, p(0.50f, 0.54f), p(0.50f, 0.82f), strokeWidth = s.width, cap = StrokeCap.Round)
            drawLine(strokeColor, p(0.24f, 0.82f), p(0.76f, 0.82f), strokeWidth = s.width, cap = StrokeCap.Round)
        }

        DuaChannelIcon.MUSIC -> {
            drawCircle(fillColor, radius = w * 0.12f, center = p(0.32f, 0.74f))
            drawCircle(strokeColor, radius = w * 0.12f, center = p(0.32f, 0.74f), style = s)
            drawCircle(fillColor, radius = w * 0.11f, center = p(0.70f, 0.66f))
            drawCircle(strokeColor, radius = w * 0.11f, center = p(0.70f, 0.66f), style = s)
            val stem = Path().apply {
                moveTo(w * 0.44f, h * 0.74f)
                lineTo(w * 0.44f, h * 0.24f)
                lineTo(w * 0.81f, h * 0.18f)
                lineTo(w * 0.81f, h * 0.66f)
            }
            drawPath(stem, color = strokeColor, style = s)
        }

        DuaChannelIcon.DESIGN -> {
            val palette = Path().apply {
                moveTo(w * 0.50f, h * 0.16f)
                cubicTo(w * 0.74f, h * 0.16f, w * 0.86f, h * 0.34f, w * 0.84f, h * 0.54f)
                cubicTo(w * 0.82f, h * 0.66f, w * 0.72f, h * 0.64f, w * 0.66f, h * 0.66f)
                cubicTo(w * 0.60f, h * 0.68f, w * 0.62f, h * 0.84f, w * 0.48f, h * 0.84f)
                cubicTo(w * 0.24f, h * 0.84f, w * 0.14f, h * 0.66f, w * 0.16f, h * 0.46f)
                cubicTo(w * 0.18f, h * 0.28f, w * 0.32f, h * 0.16f, w * 0.50f, h * 0.16f)
                close()
            }
            fillAndStroke(palette)
            drawCircle(strokeColor, radius = w * 0.045f, center = p(0.36f, 0.38f))
            drawCircle(strokeColor, radius = w * 0.045f, center = p(0.54f, 0.32f))
            drawCircle(strokeColor, radius = w * 0.045f, center = p(0.68f, 0.44f))
        }

        DuaChannelIcon.BOLT -> {
            val bolt = Path().apply {
                moveTo(w * 0.58f, h * 0.14f)
                lineTo(w * 0.22f, h * 0.54f)
                lineTo(w * 0.48f, h * 0.54f)
                lineTo(w * 0.40f, h * 0.86f)
                lineTo(w * 0.78f, h * 0.44f)
                lineTo(w * 0.52f, h * 0.44f)
                close()
            }
            fillAndStroke(bolt)
        }

        DuaChannelIcon.ANNOUNCE -> {
            val horn = Path().apply {
                moveTo(w * 0.18f, h * 0.52f)
                lineTo(w * 0.68f, h * 0.22f)
                lineTo(w * 0.78f, h * 0.68f)
                lineTo(w * 0.24f, h * 0.64f)
                close()
            }
            fillAndStroke(horn)
            drawLine(strokeColor, p(0.36f, 0.65f), p(0.42f, 0.84f), strokeWidth = s.width, cap = StrokeCap.Round)
        }

        DuaChannelIcon.HEALTH -> {
            drawCircle(fillColor, radius = w * 0.10f, center = p(0.76f, 0.52f))
            drawCircle(strokeColor, radius = w * 0.10f, center = p(0.76f, 0.52f), style = s)
            val tube = Path().apply {
                moveTo(w * 0.22f, h * 0.22f)
                lineTo(w * 0.22f, h * 0.44f)
                cubicTo(w * 0.22f, h * 0.64f, w * 0.52f, h * 0.64f, w * 0.52f, h * 0.44f)
                lineTo(w * 0.52f, h * 0.22f)
                moveTo(w * 0.37f, h * 0.59f)
                cubicTo(w * 0.37f, h * 0.82f, w * 0.76f, h * 0.82f, w * 0.76f, h * 0.62f)
            }
            drawPath(tube, color = strokeColor, style = s)
        }

        DuaChannelIcon.LEGAL -> {
            drawLine(strokeColor, p(0.50f, 0.18f), p(0.50f, 0.82f), strokeWidth = s.width, cap = StrokeCap.Round)
            drawLine(strokeColor, p(0.32f, 0.82f), p(0.68f, 0.82f), strokeWidth = s.width, cap = StrokeCap.Round)
            drawLine(strokeColor, p(0.22f, 0.30f), p(0.78f, 0.30f), strokeWidth = s.width, cap = StrokeCap.Round)
            val leftPan = Path().apply {
                moveTo(w * 0.22f, h * 0.30f)
                lineTo(w * 0.14f, h * 0.56f)
                lineTo(w * 0.30f, h * 0.56f)
                close()
            }
            val rightPan = Path().apply {
                moveTo(w * 0.78f, h * 0.30f)
                lineTo(w * 0.70f, h * 0.56f)
                lineTo(w * 0.86f, h * 0.56f)
                close()
            }
            fillAndStroke(leftPan)
            fillAndStroke(rightPan)
        }

        DuaChannelIcon.VIDEO -> {
            val cr = CornerRadius(w * 0.09f, h * 0.09f)
            drawRoundRect(fillColor, p(0.14f, 0.28f), Size(w * 0.50f, h * 0.44f), cr)
            drawRoundRect(strokeColor, p(0.14f, 0.28f), Size(w * 0.50f, h * 0.44f), cr, style = s)
            val lens = Path().apply {
                moveTo(w * 0.64f, h * 0.44f)
                lineTo(w * 0.86f, h * 0.32f)
                lineTo(w * 0.86f, h * 0.68f)
                lineTo(w * 0.64f, h * 0.56f)
                close()
            }
            fillAndStroke(lens)
        }

        DuaChannelIcon.CODE -> {
            val cr = CornerRadius(w * 0.06f, h * 0.06f)
            drawRoundRect(fillColor, p(0.14f, 0.22f), Size(w * 0.72f, h * 0.56f), cr)
            drawRoundRect(strokeColor, p(0.14f, 0.22f), Size(w * 0.72f, h * 0.56f), cr, style = s)
            val chevrons = Path().apply {
                moveTo(w * 0.36f, h * 0.40f)
                lineTo(w * 0.26f, h * 0.50f)
                lineTo(w * 0.36f, h * 0.60f)
                moveTo(w * 0.64f, h * 0.40f)
                lineTo(w * 0.74f, h * 0.50f)
                lineTo(w * 0.64f, h * 0.60f)
                moveTo(w * 0.54f, h * 0.36f)
                lineTo(w * 0.46f, h * 0.64f)
            }
            drawPath(chevrons, color = strokeColor, style = s)
        }
    }
}
