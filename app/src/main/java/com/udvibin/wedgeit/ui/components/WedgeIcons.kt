package com.udvibin.wedgeit.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object WedgeIcons {
    private fun vec(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 20.dp,
            defaultHeight = 20.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()

    val Refresh: ImageVector = vec("refresh") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(20f, 12f)
            arcTo(8f, 8f, 0f, true, true, 17.6f, 6.3f)
            moveTo(20f, 4f)
            verticalLineTo(9f)
            horizontalLineTo(15f)
        }
    }

    val Plus: ImageVector = vec("plus") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.0f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(12f, 5f); verticalLineTo(19f)
            moveTo(5f, 12f); horizontalLineTo(19f)
        }
    }

    val Trash: ImageVector = vec("trash") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4f, 7f); horizontalLineTo(20f)
            moveTo(9f, 7f); verticalLineTo(4f); horizontalLineTo(15f); verticalLineTo(7f)
            moveTo(6f, 7f); lineTo(7f, 20f); horizontalLineTo(17f); lineTo(18f, 7f)
        }
    }

    val Pin: ImageVector = vec("pin") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 17f); verticalLineTo(22f)
            moveTo(5f, 17f); horizontalLineTo(19f)
            lineTo(17f, 12f); verticalLineTo(6f); lineTo(18f, 3f); horizontalLineTo(6f); lineTo(7f, 6f); verticalLineTo(12f); close()
        }
    }

    val Check: ImageVector = vec("check") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.1f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(5f, 12.5f); lineTo(9.5f, 17f); lineTo(19f, 7f)
        }
    }

    val ArrowUpRight: ImageVector = vec("arrow_up_right") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(7f, 17f); lineTo(17f, 7f)
            moveTo(9f, 7f); horizontalLineTo(17f); verticalLineTo(15f)
        }
    }

    val Back: ImageVector = vec("back") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.0f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(15f, 6f); lineTo(9f, 12f); lineTo(15f, 18f)
        }
    }

    val Settings: ImageVector = vec("settings") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4f, 6f); horizontalLineTo(20f)
            moveTo(4f, 12f); horizontalLineTo(20f)
            moveTo(4f, 18f); horizontalLineTo(20f)
        }
        path(
            fill = SolidColor(Color.Black),
            stroke = null
        ) {
            moveTo(9f, 6f)
            arcTo(2.1f, 2.1f, 0f, true, true, 9f, 5.99f)
            close()
            moveTo(15f, 12f)
            arcTo(2.1f, 2.1f, 0f, true, true, 15f, 11.99f)
            close()
            moveTo(10f, 18f)
            arcTo(2.1f, 2.1f, 0f, true, true, 10f, 17.99f)
            close()
        }
    }

    val Wave: ImageVector = vec("wave") {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(2f, 12f)
            quadTo(6f, 7f, 10f, 12f)
            quadTo(14f, 17f, 18f, 12f)
            quadTo(20f, 9.5f, 22f, 12f)
        }
    }
}
