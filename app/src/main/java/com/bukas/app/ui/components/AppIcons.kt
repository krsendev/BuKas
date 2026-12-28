package com.bukas.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object AppIcons {
    private fun vec(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }

    val Home: ImageVector by lazy {
        vec("Home") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 10.5f)
                lineTo(12f, 3f)
                lineTo(21f, 10.5f)
                moveTo(5f, 9.5f)
                lineTo(5f, 20f)
                lineTo(19f, 20f)
                lineTo(19f, 9.5f)
                moveTo(9.5f, 20f)
                lineTo(9.5f, 14f)
                lineTo(14.5f, 14f)
                lineTo(14.5f, 20f)
            }
        }
    }

    val Wallet: ImageVector by lazy {
        vec("Wallet") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 7f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                lineTo(19f, 5f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                lineTo(21f, 18f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                lineTo(5f, 20f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                close()
                moveTo(15f, 12.5f)
                lineTo(21f, 12.5f)
                moveTo(17.5f, 12.5f)
                lineTo(17.51f, 12.5f)
            }
        }
    }

    val Debt: ImageVector by lazy {
        vec("Debt") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 8f)
                lineTo(18f, 8f)
                moveTo(14.5f, 4.5f)
                lineTo(18.5f, 8f)
                lineTo(14.5f, 11.5f)
                moveTo(20f, 16f)
                lineTo(6f, 16f)
                moveTo(9.5f, 12.5f)
                lineTo(5.5f, 16f)
                lineTo(9.5f, 19.5f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        vec("Settings") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 9f)
                arcToRelative(3f, 3f, 0f, true, false, 0.01f, 0f)
                moveTo(12f, 3f)
                lineTo(12f, 5f)
                moveTo(12f, 19f)
                lineTo(12f, 21f)
                moveTo(3f, 12f)
                lineTo(5f, 12f)
                moveTo(19f, 12f)
                lineTo(21f, 12f)
                moveTo(5.6f, 5.6f)
                lineTo(7f, 7f)
                moveTo(17f, 17f)
                lineTo(18.4f, 18.4f)
                moveTo(18.4f, 5.6f)
                lineTo(17f, 7f)
                moveTo(7f, 17f)
                lineTo(5.6f, 18.4f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        vec("Plus") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    val Mic: ImageVector by lazy {
        vec("Mic") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                arcToRelative(3f, 3f, 0f, false, false, -3f, 3f)
                lineTo(9f, 11f)
                arcToRelative(3f, 3f, 0f, false, false, 6f, 0f)
                lineTo(15f, 6f)
                arcToRelative(3f, 3f, 0f, false, false, -3f, -3f)
                close()
                moveTo(5f, 11f)
                arcToRelative(7f, 7f, 0f, false, false, 14f, 0f)
                moveTo(12f, 18f)
                lineTo(12f, 21f)
                moveTo(9f, 21f)
                lineTo(15f, 21f)
            }
        }
    }

    val Eye: ImageVector by lazy {
        vec("Eye") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 12f)
                quadTo(12f, 4f, 22f, 12f)
                quadTo(12f, 20f, 2f, 12f)
                close()
                moveTo(12f, 9.5f)
                arcToRelative(2.5f, 2.5f, 0f, true, false, 0.01f, 0f)
            }
        }
    }

    val EyeOff: ImageVector by lazy {
        vec("EyeOff") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 3f)
                lineTo(21f, 21f)
                moveTo(10.6f, 10.6f)
                arcToRelative(2f, 2f, 0f, false, false, 2.8f, 2.8f)
                moveTo(6.5f, 6.8f)
                quadTo(3.8f, 8.8f, 2f, 12f)
                quadTo(7f, 18.5f, 14.5f, 17.5f)
                moveTo(10f, 6.3f)
                quadTo(16.8f, 5.8f, 22f, 12f)
                quadTo(20.6f, 14.2f, 18.8f, 15.8f)
            }
        }
    }

    val Back: ImageVector by lazy {
        vec("Back") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 12f)
                lineTo(5f, 12f)
                moveTo(11f, 6f)
                lineTo(5f, 12f)
                lineTo(11f, 18f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        vec("ChevronLeft") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 6f)
                lineTo(9f, 12f)
                lineTo(15f, 18f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        vec("ChevronRight") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 6f)
                lineTo(15f, 12f)
                lineTo(9f, 18f)
            }
        }
    }

    val Chat: ImageVector by lazy {
        vec("Chat") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 5f)
                lineTo(20f, 5f)
                lineTo(20f, 16f)
                lineTo(9f, 16f)
                lineTo(4f, 20f)
                close()
                moveTo(8f, 9.5f)
                lineTo(16f, 9.5f)
                moveTo(8f, 12.5f)
                lineTo(13f, 12.5f)
            }
        }
    }

    val Shuffle: ImageVector by lazy {
        vec("Shuffle") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 3f)
                lineTo(21f, 3f)
                lineTo(21f, 8f)
                moveTo(4f, 20f)
                lineTo(21f, 3f)
                moveTo(21f, 16f)
                lineTo(21f, 21f)
                lineTo(16f, 21f)
                moveTo(15f, 15f)
                lineTo(21f, 21f)
                moveTo(4f, 4f)
                lineTo(9f, 9f)
            }
        }
    }

    val Share: ImageVector by lazy {
        vec("Share") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 5f)
                arcToRelative(2.2f, 2.2f, 0f, true, false, 0.01f, 0f)
                moveTo(6f, 12f)
                arcToRelative(2.2f, 2.2f, 0f, true, false, 0.01f, 0f)
                moveTo(18f, 19f)
                arcToRelative(2.2f, 2.2f, 0f, true, false, 0.01f, 0f)
                moveTo(8f, 11f)
                lineTo(16f, 6f)
                moveTo(8f, 13f)
                lineTo(16f, 18f)
            }
        }
    }

    val Copy: ImageVector by lazy {
        vec("Copy") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 9f)
                lineTo(20f, 9f)
                lineTo(20f, 20f)
                lineTo(9f, 20f)
                close()
                moveTo(5f, 15f)
                lineTo(4f, 15f)
                lineTo(4f, 4f)
                lineTo(15f, 4f)
                lineTo(15f, 5f)
            }
        }
    }

    val Check: ImageVector by lazy {
        vec("Check") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 12.5f)
                lineTo(9.5f, 18f)
                lineTo(20f, 6.5f)
            }
        }
    }

    val Delete: ImageVector by lazy {
        vec("Delete") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 7f)
                lineTo(20f, 7f)
                moveTo(9f, 7f)
                lineTo(9f, 4f)
                lineTo(15f, 4f)
                lineTo(15f, 7f)
                moveTo(6f, 7f)
                lineTo(7f, 20f)
                lineTo(17f, 20f)
                lineTo(18f, 7f)
            }
        }
    }

    val ArrowUpRight: ImageVector by lazy {
        vec("ArrowUpRight") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 17f)
                lineTo(17f, 7f)
                moveTo(8f, 7f)
                lineTo(17f, 7f)
                lineTo(17f, 16f)
            }
        }
    }

    val ArrowDownLeft: ImageVector by lazy {
        vec("ArrowDownLeft") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 7f)
                lineTo(7f, 17f)
                moveTo(16f, 17f)
                lineTo(7f, 17f)
                lineTo(7f, 8f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        vec("Bell") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 16f)
                lineTo(6f, 10f)
                arcToRelative(6f, 6f, 0f, false, true, 12f, 0f)
                lineTo(18f, 16f)
                lineTo(20f, 18f)
                lineTo(4f, 18f)
                close()
                moveTo(10f, 19f)
                arcToRelative(2f, 2f, 0f, false, false, 4f, 0f)
            }
        }
    }

    val Spark: ImageVector by lazy {
        vec("Spark") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(14.5f, 9.5f)
                lineTo(21f, 12f)
                lineTo(14.5f, 14.5f)
                lineTo(12f, 21f)
                lineTo(9.5f, 14.5f)
                lineTo(3f, 12f)
                lineTo(9.5f, 9.5f)
                close()
            }
        }
    }

    val Shield: ImageVector by lazy {
        vec("Shield") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                lineTo(19f, 12f)
                quadTo(19f, 17.5f, 12f, 21f)
                quadTo(5f, 17.5f, 5f, 12f)
                lineTo(5f, 6f)
                close()
                moveTo(9f, 12f)
                lineTo(11f, 14f)
                lineTo(15.5f, 9.5f)
            }
        }
    }

    val Camera: ImageVector by lazy {
        vec("Camera") {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 8f)
                lineTo(7f, 8f)
                lineTo(9f, 5f)
                lineTo(15f, 5f)
                lineTo(17f, 8f)
                lineTo(20f, 8f)
                lineTo(20f, 19f)
                lineTo(4f, 19f)
                close()
                moveTo(12f, 10.5f)
                arcToRelative(3f, 3f, 0f, true, false, 0.01f, 0f)
            }
        }
    }
}
