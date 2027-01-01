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
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 10.5f); lineTo(12f, 3f); lineTo(21f, 10.5f)
                moveTo(5f, 9.5f); lineTo(5f, 20f); lineTo(19f, 20f); lineTo(19f, 9.5f)
                moveTo(9.5f, 20f); lineTo(9.5f, 14f); lineTo(14.5f, 14f); lineTo(14.5f, 20f)
            }
        }
    }

    val Wallet: ImageVector by lazy {
        vec("Wallet") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 7f); arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                lineTo(19f, 5f); arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                lineTo(21f, 18f); arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                lineTo(5f, 20f); arcToRelative(2f, 2f, 0f, false, true, -2f, -2f); close()
                moveTo(15f, 12.5f); lineTo(21f, 12.5f)
                moveTo(17.5f, 12.5f); lineTo(17.51f, 12.5f)
            }
        }
    }

    val Debt: ImageVector by lazy {
        vec("Debt") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 8f); lineTo(18f, 8f)
                moveTo(14.5f, 4.5f); lineTo(18.5f, 8f); lineTo(14.5f, 11.5f)
                moveTo(20f, 16f); lineTo(6f, 16f)
                moveTo(9.5f, 12.5f); lineTo(5.5f, 16f); lineTo(9.5f, 19.5f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        vec("Settings") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9.87f, 5.44f); lineTo(10.17f, 2.58f); lineTo(13.83f, 2.58f); lineTo(14.13f, 5.44f)
                lineTo(16.62f, 6.87f); lineTo(19.25f, 5.7f); lineTo(21.08f, 8.87f); lineTo(18.75f, 10.57f)
                lineTo(18.75f, 13.43f); lineTo(21.08f, 15.13f); lineTo(19.25f, 18.3f); lineTo(16.62f, 17.13f)
                lineTo(14.13f, 18.56f); lineTo(13.83f, 21.42f); lineTo(10.17f, 21.42f); lineTo(9.87f, 18.56f)
                lineTo(7.38f, 17.13f); lineTo(4.75f, 18.3f); lineTo(2.92f, 15.13f); lineTo(5.25f, 13.43f)
                lineTo(5.25f, 10.57f); lineTo(2.92f, 8.87f); lineTo(4.75f, 5.7f); lineTo(7.38f, 6.87f); close()
                moveTo(15f, 12f)
                arcToRelative(3f, 3f, 0f, true, false, -6f, 0f)
                arcToRelative(3f, 3f, 0f, true, false, 6f, 0f)
                close()
            }
        }
    }

    val Plus: ImageVector by lazy {
        vec("Plus") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 5f); lineTo(12f, 19f); moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        vec("Edit") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 20f); lineTo(8.5f, 19f); lineTo(19f, 8.5f); lineTo(15.5f, 5f); lineTo(5f, 15.5f); close()
                moveTo(13.5f, 7f); lineTo(17f, 10.5f)
            }
        }
    }

    val Transfer: ImageVector by lazy {
        vec("Transfer") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 8f); lineTo(19f, 8f); moveTo(15.5f, 4.5f); lineTo(19f, 8f); lineTo(15.5f, 11.5f)
                moveTo(20f, 16f); lineTo(5f, 16f); moveTo(8.5f, 12.5f); lineTo(5f, 16f); lineTo(8.5f, 19.5f)
            }
        }
    }

    val Close: ImageVector by lazy {
        vec("Close") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(6f, 6f); lineTo(18f, 18f); moveTo(18f, 6f); lineTo(6f, 18f)
            }
        }
    }

    val Mic: ImageVector by lazy {
        vec("Mic") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f); arcToRelative(3f, 3f, 0f, false, false, -3f, 3f)
                lineTo(9f, 11f); arcToRelative(3f, 3f, 0f, false, false, 6f, 0f)
                lineTo(15f, 6f); arcToRelative(3f, 3f, 0f, false, false, -3f, -3f); close()
                moveTo(5f, 11f); arcToRelative(7f, 7f, 0f, false, false, 14f, 0f)
                moveTo(12f, 18f); lineTo(12f, 21f); moveTo(9f, 21f); lineTo(15f, 21f)
            }
        }
    }

    val Eye: ImageVector by lazy {
        vec("Eye") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(2f, 12f); quadTo(12f, 4f, 22f, 12f); quadTo(12f, 20f, 2f, 12f); close()
                moveTo(12f, 9.5f); arcToRelative(2.5f, 2.5f, 0f, true, false, 0.01f, 0f)
            }
        }
    }

    val EyeOff: ImageVector by lazy {
        vec("EyeOff") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 3f); lineTo(21f, 21f)
                moveTo(10.6f, 10.6f); arcToRelative(2f, 2f, 0f, false, false, 2.8f, 2.8f)
                moveTo(6.5f, 6.8f); quadTo(3.8f, 8.8f, 2f, 12f); quadTo(7f, 18.5f, 14.5f, 17.5f)
                moveTo(10f, 6.3f); quadTo(16.8f, 5.8f, 22f, 12f); quadTo(20.6f, 14.2f, 18.8f, 15.8f)
            }
        }
    }

    val Back: ImageVector by lazy {
        vec("Back") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        vec("ChevronLeft") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15f, 6f); lineTo(9f, 12f); lineTo(15f, 18f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        vec("ChevronRight") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f)
            }
        }
    }

    val Chat: ImageVector by lazy {
        vec("Chat") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 16f); lineTo(9f, 16f); lineTo(4f, 20f); close()
                moveTo(8f, 9.5f); lineTo(16f, 9.5f); moveTo(8f, 12.5f); lineTo(13f, 12.5f)
            }
        }
    }

    val Shuffle: ImageVector by lazy {
        vec("Shuffle") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(16f, 3f); lineTo(21f, 3f); lineTo(21f, 8f); moveTo(4f, 20f); lineTo(21f, 3f)
                moveTo(21f, 16f); lineTo(21f, 21f); lineTo(16f, 21f); moveTo(15f, 15f); lineTo(21f, 21f)
                moveTo(4f, 4f); lineTo(9f, 9f)
            }
        }
    }

    val Share: ImageVector by lazy {
        vec("Share") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(18f, 5f); arcToRelative(2.2f, 2.2f, 0f, true, false, 0.01f, 0f)
                moveTo(6f, 12f); arcToRelative(2.2f, 2.2f, 0f, true, false, 0.01f, 0f)
                moveTo(18f, 19f); arcToRelative(2.2f, 2.2f, 0f, true, false, 0.01f, 0f)
                moveTo(8f, 11f); lineTo(16f, 6f); moveTo(8f, 13f); lineTo(16f, 18f)
            }
        }
    }

    val Copy: ImageVector by lazy {
        vec("Copy") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 9f); lineTo(20f, 9f); lineTo(20f, 20f); lineTo(9f, 20f); close()
                moveTo(5f, 15f); lineTo(4f, 15f); lineTo(4f, 4f); lineTo(15f, 4f); lineTo(15f, 5f)
            }
        }
    }

    val Check: ImageVector by lazy {
        vec("Check") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 12.5f); lineTo(9.5f, 18f); lineTo(20f, 6.5f)
            }
        }
    }

    val Delete: ImageVector by lazy {
        vec("Delete") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f); lineTo(20f, 7f)
                moveTo(9f, 7f); lineTo(9f, 4f); lineTo(15f, 4f); lineTo(15f, 7f)
                moveTo(6f, 7f); lineTo(7f, 20f); lineTo(17f, 20f); lineTo(18f, 7f)
            }
        }
    }

    val ArrowUpRight: ImageVector by lazy {
        vec("ArrowUpRight") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7f, 17f); lineTo(17f, 7f); moveTo(8f, 7f); lineTo(17f, 7f); lineTo(17f, 16f)
            }
        }
    }

    val ArrowDownLeft: ImageVector by lazy {
        vec("ArrowDownLeft") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(17f, 7f); lineTo(7f, 17f); moveTo(16f, 17f); lineTo(7f, 17f); lineTo(7f, 8f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        vec("Bell") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 16f); lineTo(6f, 10f); arcToRelative(6f, 6f, 0f, false, true, 12f, 0f)
                lineTo(18f, 16f); lineTo(20f, 18f); lineTo(4f, 18f); close()
                moveTo(10f, 19f); arcToRelative(2f, 2f, 0f, false, false, 4f, 0f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        vec("Shield") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f); lineTo(19f, 6f); lineTo(19f, 12f)
                quadTo(19f, 17.5f, 12f, 21f); quadTo(5f, 17.5f, 5f, 12f); lineTo(5f, 6f); close()
                moveTo(9f, 12f); lineTo(11f, 14f); lineTo(15.5f, 9.5f)
            }
        }
    }

    val Camera: ImageVector by lazy {
        vec("Camera") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 8f); lineTo(7f, 8f); lineTo(9f, 5f); lineTo(15f, 5f); lineTo(17f, 8f); lineTo(20f, 8f)
                lineTo(20f, 19f); lineTo(4f, 19f); close()
                moveTo(12f, 10.5f); arcToRelative(3f, 3f, 0f, true, false, 0.01f, 0f)
            }
        }
    }

    val Banknote: ImageVector by lazy {
        vec("Banknote") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 7f); lineTo(21f, 7f); lineTo(21f, 17f); lineTo(3f, 17f); close()
                moveTo(12f, 9.5f); arcToRelative(2.5f, 2.5f, 0f, true, false, 0.01f, 0f)
                moveTo(6f, 12f); lineTo(6.01f, 12f); moveTo(18f, 12f); lineTo(18.01f, 12f)
            }
        }
    }

    val Installment: ImageVector by lazy {
        vec("Installment") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 6f); arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                lineTo(18f, 4f); arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                lineTo(20f, 18f); arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                lineTo(6f, 20f); arcToRelative(2f, 2f, 0f, false, true, -2f, -2f); close()
                moveTo(4f, 9.5f); lineTo(20f, 9.5f)
                moveTo(8f, 14f); lineTo(10.5f, 14f)
                moveTo(13.5f, 14f); lineTo(16f, 14f)
                moveTo(8f, 17f); lineTo(10.5f, 17f)
            }
        }
    }

    val CreditCard: ImageVector by lazy {
        vec("CreditCard") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 7f); arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                lineTo(19f, 5f); arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                lineTo(21f, 17f); arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                lineTo(5f, 19f); arcToRelative(2f, 2f, 0f, false, true, -2f, -2f); close()
                moveTo(3f, 10f); lineTo(21f, 10f)
                moveTo(7f, 15f); lineTo(11f, 15f)
            }
        }
    }

    val Layers: ImageVector by lazy {
        vec("Layers") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f); lineTo(21f, 8f); lineTo(12f, 13f); lineTo(3f, 8f); close()
                moveTo(3f, 12.5f); lineTo(12f, 17.5f); lineTo(21f, 12.5f)
                moveTo(3f, 16.5f); lineTo(12f, 21.5f); lineTo(21f, 16.5f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        vec("Calendar") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 6f); lineTo(20f, 6f); lineTo(20f, 20f); lineTo(4f, 20f); close()
                moveTo(8f, 3f); lineTo(8f, 6f); moveTo(16f, 3f); lineTo(16f, 6f)
                moveTo(4f, 10f); lineTo(20f, 10f)
            }
        }
    }

    val Undo: ImageVector by lazy {
        vec("Undo") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8f, 7f); lineTo(4f, 11f); lineTo(8f, 15f)
                moveTo(4f, 11f); lineTo(14.5f, 11f)
                arcToRelative(4.5f, 4.5f, 0f, false, true, 0f, 9f)
                lineTo(12f, 20f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        vec("Lock") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 11f); lineTo(19f, 11f); lineTo(19f, 20f); lineTo(5f, 20f); close()
                moveTo(8f, 11f); lineTo(8f, 8f); arcToRelative(4f, 4f, 0f, false, true, 8f, 0f); lineTo(16f, 11f)
                moveTo(12f, 15f); lineTo(12f, 16.5f)
            }
        }
    }

    val Repeat: ImageVector by lazy {
        vec("Repeat") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(17f, 3f); lineTo(20f, 6f); lineTo(17f, 9f)
                moveTo(4f, 11f); lineTo(4f, 9f); arcToRelative(3f, 3f, 0f, false, true, 3f, -3f); lineTo(20f, 6f)
                moveTo(7f, 21f); lineTo(4f, 18f); lineTo(7f, 15f)
                moveTo(20f, 13f); lineTo(20f, 15f); arcToRelative(3f, 3f, 0f, false, true, -3f, 3f); lineTo(4f, 18f)
            }
        }
    }

    val Calculator: ImageVector by lazy {
        vec("Calculator") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 3f); lineTo(19f, 3f); lineTo(19f, 21f); lineTo(5f, 21f); close()
                moveTo(8f, 6.5f); lineTo(16f, 6.5f); lineTo(16f, 10f); lineTo(8f, 10f); close()
                moveTo(8.5f, 13.5f); lineTo(9f, 13.5f); moveTo(12f, 13.5f); lineTo(12.5f, 13.5f); moveTo(15.5f, 13.5f); lineTo(16f, 13.5f)
                moveTo(8.5f, 17f); lineTo(9f, 17f); moveTo(12f, 17f); lineTo(12.5f, 17f); moveTo(15.5f, 17f); lineTo(16f, 17f)
            }
        }
    }

    val FileText: ImageVector by lazy {
        vec("FileText") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 3f); lineTo(14f, 3f); lineTo(19f, 8f); lineTo(19f, 21f); lineTo(6f, 21f); close()
                moveTo(14f, 3f); lineTo(14f, 8f); lineTo(19f, 8f)
                moveTo(9f, 12.5f); lineTo(15.5f, 12.5f)
                moveTo(9f, 16f); lineTo(15.5f, 16f)
            }
        }
    }

    val Target: ImageVector by lazy {
        vec("Target") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(21f, 12f); arcToRelative(9f, 9f, 0f, true, false, -18f, 0f); arcToRelative(9f, 9f, 0f, true, false, 18f, 0f)
                moveTo(16.5f, 12f); arcToRelative(4.5f, 4.5f, 0f, true, false, -9f, 0f); arcToRelative(4.5f, 4.5f, 0f, true, false, 9f, 0f)
                moveTo(12f, 12f); lineTo(12.01f, 12f)
            }
        }
    }

    val Download: ImageVector by lazy {
        vec("Download") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 4f); lineTo(12f, 15f)
                moveTo(7.5f, 10.5f); lineTo(12f, 15f); lineTo(16.5f, 10.5f)
                moveTo(5f, 19.5f); lineTo(19f, 19.5f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        vec("Refresh") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(20f, 11f); arcToRelative(8f, 8f, 0f, false, false, -14.3f, -4.7f); lineTo(4f, 8f)
                moveTo(4f, 4f); lineTo(4f, 8f); lineTo(8f, 8f)
                moveTo(4f, 13f); arcToRelative(8f, 8f, 0f, false, false, 14.3f, 4.7f); lineTo(20f, 16f)
                moveTo(20f, 20f); lineTo(20f, 16f); lineTo(16f, 16f)
            }
        }
    }

    val AlertCircle: ImageVector by lazy {
        vec("AlertCircle") {
            path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(21f, 12f); arcToRelative(9f, 9f, 0f, true, false, -18f, 0f); arcToRelative(9f, 9f, 0f, true, false, 18f, 0f)
                moveTo(12f, 8f); lineTo(12f, 12.5f)
                moveTo(12f, 16f); lineTo(12.01f, 16f)
            }
        }
    }
}
