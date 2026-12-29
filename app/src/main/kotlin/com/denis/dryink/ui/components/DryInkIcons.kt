package com.denis.dryink.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight, Material-Rounded style vector icons used across DryInk
 * without pulling in the large material-icons-extended artifact.
 */
object DryInkIcons {

    val Remove: ImageVector by lazy {
        ImageVector.Builder(
            name = "Remove",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6f, 12f)
                lineTo(18f, 12f)
            }
        }.build()
    }

    val Notebook: ImageVector by lazy {
        ImageVector.Builder(
            name = "Notebook",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            // Outer notebook cover (straight left spine, slightly rounded right corners)
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5f, 4f)
                lineTo(17.5f, 4f)
                arcTo(2f, 2f, 0f, false, true, 19.5f, 6f)
                lineTo(19.5f, 18f)
                arcTo(2f, 2f, 0f, false, true, 17.5f, 20f)
                lineTo(5f, 20f)
                close()
            }
            // Spine rule
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(8.5f, 4f)
                lineTo(8.5f, 20f)
            }
            // Ruled lines inside the page
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(11.5f, 9f)
                lineTo(16.5f, 9f)
                moveTo(11.5f, 12.5f)
                lineTo(16.5f, 12.5f)
                moveTo(11.5f, 16f)
                lineTo(14.5f, 16f)
            }
        }.build()
    }

    val Statistics: ImageVector by lazy {
        ImageVector.Builder(
            name = "Statistics",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            // Baseline rule
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 19.5f)
                lineTo(20f, 19.5f)
            }
            // Three ascending bars sitting flush on the baseline
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(7.5f, 18.2f)
                lineTo(7.5f, 13.5f)
                moveTo(12f, 18.2f)
                lineTo(12f, 9.5f)
                moveTo(16.5f, 18.2f)
                lineTo(16.5f, 5.5f)
            }
        }.build()
    }

    val ExportCsv: ImageVector by lazy {
        ImageVector.Builder(
            name = "ExportCsv",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            // Tray
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 15f)
                lineTo(4f, 18f)
                arcTo(2f, 2f, 0f, false, false, 6f, 20f)
                lineTo(18f, 20f)
                arcTo(2f, 2f, 0f, false, false, 20f, 18f)
                lineTo(20f, 15f)
            }
            // Arrow up
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 15f)
                lineTo(12f, 4f)
                moveTo(8f, 8f)
                lineTo(12f, 4f)
                lineTo(16f, 8f)
            }
        }.build()
    }

    val ImportCsv: ImageVector by lazy {
        ImageVector.Builder(
            name = "ImportCsv",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            // Tray
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 15f)
                lineTo(4f, 18f)
                arcTo(2f, 2f, 0f, false, false, 6f, 20f)
                lineTo(18f, 20f)
                arcTo(2f, 2f, 0f, false, false, 20f, 18f)
                lineTo(20f, 15f)
            }
            // Arrow down
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 4f)
                lineTo(12f, 15f)
                moveTo(8f, 11f)
                lineTo(12f, 15f)
                lineTo(16f, 11f)
            }
        }.build()
    }
}
