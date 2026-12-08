package com.oscar.sincarnet

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Icono de lectura de documento por NFC (dibujo propio hecho en CorelDRAW),
 * convertido a vector desde `Recursos/imagenes/nfc.svg`.
 * El color lo aplica `Icon` mediante su tint.
 */
internal val NfcReaderIcon: ImageVector
    get() {
        if (_nfcReaderIcon != null) {
            return _nfcReaderIcon!!
        }
        _nfcReaderIcon =
            ImageVector.Builder(
                name = "nfcReaderIcon",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            )
                .apply {
                    path(
                        fill = SolidColor(Color.Black),
                        fillAlpha = 1f,
                        stroke = null,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Bevel,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.EvenOdd,
                    ) {
                        moveTo(8.203f, 13.875f)
                        curveTo(7.513f, 13.875f, 6.777f, 13.599f, 6.262f, 13.238f)
                        curveTo(6.08f, 13.112f, 5.932f, 12.955f, 5.766f, 12.844f)
                        lineTo(5.261f, 13.371f)
                        curveTo(5.674f, 14.007f, 7.116f, 14.625f, 8.016f, 14.625f)
                        curveTo(9.234f, 14.625f, 9.505f, 14.495f, 10.5f, 13.969f)
                        lineTo(10.5f, 14.812f)
                        curveTo(9.962f, 14.938f, 9.017f, 15.67f, 7.161f, 15.245f)
                        curveTo(6.339f, 15.056f, 5.748f, 14.746f, 5.115f, 14.244f)
                        curveTo(4.996f, 14.149f, 4.89f, 14.042f, 4.781f, 13.969f)
                        lineTo(4.277f, 14.496f)
                        curveTo(4.827f, 15.342f, 6.835f, 16.125f, 7.969f, 16.125f)
                        curveTo(8.921f, 16.125f, 9.677f, 16.051f, 10.5f, 15.656f)
                        curveTo(10.5f, 16.269f, 10.425f, 21.26f, 10.551f, 21.606f)
                        curveTo(10.693f, 21.998f, 11.142f, 22.5f, 11.672f, 22.5f)
                        lineTo(17.625f, 22.5f)
                        lineTo(17.625f, 21.75f)
                        lineTo(11.906f, 21.75f)
                        curveTo(11.496f, 21.75f, 11.25f, 21.504f, 11.25f, 21.094f)
                        lineTo(11.25f, 6.656f)
                        curveTo(11.25f, 6.246f, 11.496f, 6f, 11.906f, 6f)
                        lineTo(16.875f, 6f)
                        lineTo(16.875f, 5.25f)
                        lineTo(11.672f, 5.25f)
                        curveTo(11.268f, 5.25f, 10.908f, 5.562f, 10.726f, 5.804f)
                        curveTo(10.455f, 6.164f, 10.5f, 6.48f, 10.5f, 7.078f)
                        lineTo(10.5f, 12.375f)
                        curveTo(10.501f, 12.974f, 10.609f, 12.981f, 9.982f, 13.357f)
                        curveTo(9.793f, 13.471f, 9.716f, 13.517f, 9.483f, 13.608f)
                        curveTo(9.146f, 13.738f, 8.644f, 13.875f, 8.203f, 13.875f)
                        close()
                    }
                    path(
                        fill = SolidColor(Color.Black),
                        fillAlpha = 1f,
                        stroke = null,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Bevel,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.EvenOdd,
                    ) {
                        moveTo(20.25f, 16.547f)
                        curveTo(20.026f, 16.397f, 19.758f, 15.998f, 19.582f, 15.809f)
                        lineTo(18.927f, 15.058f)
                        curveTo(18.651f, 14.749f, 18.304f, 14.096f, 17.446f, 15.43f)
                        curveTo(16.934f, 16.227f, 16.873f, 17.206f, 17.266f, 18.078f)
                        lineTo(18.013f, 19.862f)
                        curveTo(18.081f, 20.02f, 18.375f, 20.689f, 18.375f, 20.813f)
                        lineTo(18.375f, 24f)
                        lineTo(19.125f, 24f)
                        lineTo(19.125f, 20.578f)
                        curveTo(19.125f, 20.11f, 17.673f, 17.615f, 17.789f, 16.762f)
                        curveTo(17.843f, 16.369f, 18.018f, 15.789f, 18.328f, 15.563f)
                        lineTo(19.677f, 17.12f)
                        curveTo(19.731f, 17.181f, 19.759f, 17.199f, 19.814f, 17.264f)
                        curveTo(20.046f, 17.538f, 20.344f, 18f, 20.625f, 18f)
                        curveTo(20.909f, 18f, 20.998f, 17.823f, 21.003f, 17.534f)
                        lineTo(21f, 11.625f)
                        curveTo(21.598f, 11.675f, 21.909f, 11.97f, 22.042f, 12.505f)
                        lineTo(23.203f, 17.203f)
                        curveTo(23.203f, 17.443f, 22.762f, 18.32f, 22.734f, 18.656f)
                        curveTo(22.987f, 18.715f, 23.216f, 18.839f, 23.438f, 18.891f)
                        curveTo(23.503f, 18.755f, 24f, 17.394f, 24f, 17.297f)
                        curveTo(24f, 16.984f, 23.199f, 13.952f, 23.1f, 13.556f)
                        curveTo(22.986f, 13.101f, 22.792f, 12.119f, 22.586f, 11.773f)
                        curveTo(22.072f, 10.909f, 21.447f, 10.875f, 20.625f, 10.875f)
                        curveTo(20.123f, 10.875f, 20.25f, 11.494f, 20.25f, 12f)
                        lineTo(20.25f, 16.547f)
                        close()
                    }
                    path(
                        fill = SolidColor(Color.Black),
                        fillAlpha = 1f,
                        stroke = null,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Bevel,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.EvenOdd,
                    ) {
                        moveTo(4.875f, 3.422f)
                        curveTo(4.875f, 3.545f, 5.753f, 5.618f, 5.875f, 5.89f)
                        curveTo(6.188f, 6.588f, 6.378f, 7.163f, 6.032f, 7.907f)
                        curveTo(5.946f, 8.092f, 5.812f, 8.335f, 5.672f, 8.437f)
                        curveTo(5.555f, 8.359f, 5.504f, 8.252f, 5.402f, 8.145f)
                        lineTo(4.042f, 6.552f)
                        curveTo(3.988f, 6.491f, 3.959f, 6.472f, 3.905f, 6.408f)
                        curveTo(3.769f, 6.247f, 3.654f, 6f, 3.375f, 6f)
                        curveTo(2.864f, 6f, 3f, 6.66f, 3f, 7.312f)
                        lineTo(3f, 12.375f)
                        curveTo(2.66f, 12.347f, 2.366f, 12.217f, 2.194f, 12.009f)
                        curveTo(1.93f, 11.692f, 1.514f, 9.742f, 1.406f, 9.281f)
                        curveTo(1.27f, 9.293f, 0.753f, 9.422f, 0.656f, 9.469f)
                        curveTo(0.747f, 9.858f, 0.847f, 10.231f, 0.947f, 10.631f)
                        curveTo(1.163f, 11.495f, 1.199f, 12.137f, 1.792f, 12.692f)
                        curveTo(2.286f, 13.154f, 2.778f, 13.125f, 3.375f, 13.125f)
                        curveTo(3.877f, 13.125f, 3.75f, 12.506f, 3.75f, 12f)
                        lineTo(3.75f, 7.453f)
                        curveTo(3.916f, 7.564f, 4.869f, 8.712f, 5.073f, 8.942f)
                        curveTo(5.349f, 9.251f, 5.696f, 9.904f, 6.554f, 8.569f)
                        curveTo(7.079f, 7.753f, 7.124f, 6.784f, 6.719f, 5.89f)
                        lineTo(5.625f, 3.187f)
                        lineTo(5.625f, 0f)
                        lineTo(4.875f, 0f)
                        lineTo(4.875f, 3.422f)
                        close()
                    }
                    path(
                        fill = SolidColor(Color.Black),
                        fillAlpha = 1f,
                        stroke = null,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Bevel,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.EvenOdd,
                    ) {
                        moveTo(12.75f, 11.812f)
                        curveTo(12.75f, 12.811f, 12.935f, 13.427f, 13.629f, 14.121f)
                        curveTo(14.328f, 14.82f, 14.965f, 15f, 15.937f, 15f)
                        curveTo(17.353f, 15f, 18.75f, 13.603f, 18.75f, 12.187f)
                        lineTo(18.75f, 11.578f)
                        curveTo(18.426f, 11.578f, 18.226f, 11.649f, 17.953f, 11.672f)
                        curveTo(17.969f, 11.858f, 18f, 11.785f, 18f, 11.906f)
                        curveTo(18f, 12.879f, 17.476f, 13.66f, 16.701f, 14.029f)
                        curveTo(14.512f, 15.073f, 12.377f, 12.246f, 14.167f, 10.417f)
                        curveTo(14.824f, 9.745f, 15.868f, 9.568f, 16.734f, 9.984f)
                        lineTo(17.062f, 9.281f)
                        curveTo(16.508f, 9.015f, 16.164f, 9f, 15.563f, 9f)
                        curveTo(14.147f, 9f, 12.75f, 10.397f, 12.75f, 11.812f)
                        close()
                    }
                    path(
                        fill = SolidColor(Color.Black),
                        fillAlpha = 1f,
                        stroke = null,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Bevel,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.EvenOdd,
                    ) {
                        moveTo(3f, 17.578f)
                        curveTo(3f, 18.128f, 3.622f, 18.75f, 4.172f, 18.75f)
                        lineTo(9.75f, 18.75f)
                        lineTo(9.75f, 18f)
                        lineTo(4.406f, 18f)
                        curveTo(3.996f, 18f, 3.75f, 17.754f, 3.75f, 17.344f)
                        lineTo(3.75f, 13.875f)
                        lineTo(3f, 13.875f)
                        lineTo(3f, 17.578f)
                        close()
                    }
                    path(
                        fill = SolidColor(Color.Black),
                        fillAlpha = 1f,
                        stroke = null,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Bevel,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.EvenOdd,
                    ) {
                        moveTo(1.5f, 2.391f)
                        curveTo(1.5f, 2.6f, 1.233f, 3.262f, 1.145f, 3.489f)
                        lineTo(0f, 6.703f)
                        curveTo(0f, 6.999f, 0.378f, 8.331f, 0.469f, 8.719f)
                        curveTo(0.605f, 8.707f, 1.122f, 8.578f, 1.219f, 8.531f)
                        curveTo(0.74f, 6.476f, 0.634f, 7.25f, 1.143f, 5.784f)
                        curveTo(1.276f, 5.399f, 2.25f, 2.812f, 2.25f, 2.672f)
                        lineTo(2.25f, 0f)
                        lineTo(1.5f, 0f)
                        lineTo(1.5f, 2.391f)
                        close()
                    }
                    path(
                        fill = SolidColor(Color.Black),
                        fillAlpha = 1f,
                        stroke = null,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Bevel,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.EvenOdd,
                    ) {
                        moveTo(6.375f, 2.25f)
                        lineTo(12.094f, 2.25f)
                        curveTo(12.504f, 2.25f, 12.75f, 2.496f, 12.75f, 2.906f)
                        lineTo(12.75f, 4.5f)
                        lineTo(13.5f, 4.5f)
                        lineTo(13.5f, 2.672f)
                        curveTo(13.5f, 2.122f, 12.878f, 1.5f, 12.328f, 1.5f)
                        lineTo(6.375f, 1.5f)
                        lineTo(6.375f, 2.25f)
                        close()
                    }
                    path(
                        fill = SolidColor(Color.Black),
                        fillAlpha = 1f,
                        stroke = null,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Bevel,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.EvenOdd,
                    ) {
                        moveTo(17.625f, 6f)
                        lineTo(19.594f, 6f)
                        curveTo(20.004f, 6f, 20.25f, 6.246f, 20.25f, 6.656f)
                        lineTo(20.25f, 10.125f)
                        lineTo(21f, 10.125f)
                        lineTo(21f, 6.422f)
                        curveTo(21f, 5.872f, 20.378f, 5.25f, 19.828f, 5.25f)
                        lineTo(17.625f, 5.25f)
                        lineTo(17.625f, 6f)
                        close()
                    }
                    path(
                        fill = SolidColor(Color.Black),
                        fillAlpha = 1f,
                        stroke = null,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Bevel,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.EvenOdd,
                    ) {
                        moveTo(15.75f, 12.188f)
                        lineTo(14.87f, 11.333f)
                        lineTo(14.355f, 11.871f)
                        curveTo(14.418f, 11.967f, 15.47f, 13.125f, 15.75f, 13.125f)
                        curveTo(15.991f, 13.125f, 16.473f, 12.553f, 16.648f, 12.335f)
                        lineTo(18.833f, 9.88f)
                        curveTo(18.923f, 9.784f, 18.963f, 9.712f, 19.031f, 9.609f)
                        curveTo(18.84f, 9.481f, 18.85f, 9.396f, 18.469f, 9.141f)
                        curveTo(18.288f, 9.262f, 18.264f, 9.338f, 18.127f, 9.502f)
                        lineTo(15.75f, 12.188f)
                        close()
                    }
                    path(
                        fill = SolidColor(Color.Black),
                        fillAlpha = 1f,
                        stroke = null,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Bevel,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.EvenOdd,
                    ) {
                        moveTo(21.75f, 21.328f)
                        lineTo(21.75f, 24f)
                        lineTo(22.5f, 24f)
                        lineTo(22.5f, 21.609f)
                        curveTo(22.5f, 21.416f, 22.732f, 20.82f, 22.814f, 20.611f)
                        lineTo(23.156f, 19.594f)
                        curveTo(22.904f, 19.535f, 22.674f, 19.411f, 22.453f, 19.359f)
                        curveTo(22.374f, 19.525f, 21.75f, 21.218f, 21.75f, 21.328f)
                        close()
                    }
                    path(
                        fill = SolidColor(Color.Black),
                        fillAlpha = 1f,
                        stroke = null,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Bevel,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.EvenOdd,
                    ) {
                        moveTo(6.234f, 12.234f)
                        curveTo(6.363f, 12.426f, 6.775f, 12.731f, 6.986f, 12.842f)
                        curveTo(8.038f, 13.39f, 9.576f, 13.125f, 10.172f, 12.234f)
                        curveTo(10.053f, 12.155f, 10.01f, 12.092f, 9.903f, 11.987f)
                        curveTo(9.79f, 11.876f, 9.732f, 11.848f, 9.609f, 11.766f)
                        curveTo(9.14f, 12.08f, 8.492f, 12.704f, 7.452f, 12.189f)
                        curveTo(6.87f, 11.901f, 7.118f, 11.949f, 6.844f, 11.766f)
                        curveTo(6.679f, 11.81f, 6.682f, 11.869f, 6.542f, 11.98f)
                        curveTo(6.418f, 12.079f, 6.344f, 12.161f, 6.234f, 12.234f)
                        close()
                    }
                    path(
                        fill = SolidColor(Color.Black),
                        fillAlpha = 1f,
                        stroke = null,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Bevel,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.EvenOdd,
                    ) {
                        moveTo(7.125f, 4.125f)
                        lineTo(9.375f, 4.125f)
                        lineTo(9.375f, 3.375f)
                        lineTo(7.125f, 3.375f)
                        close()
                    }
                    path(
                        fill = SolidColor(Color.Black),
                        fillAlpha = 1f,
                        stroke = null,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Bevel,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.EvenOdd,
                    ) {
                        moveTo(14.625f, 20.625f)
                        lineTo(16.875f, 20.625f)
                        lineTo(16.875f, 19.875f)
                        lineTo(14.625f, 19.875f)
                        close()
                    }
                    path(
                        fill = SolidColor(Color.Black),
                        fillAlpha = 1f,
                        stroke = null,
                        strokeAlpha = 1f,
                        strokeLineWidth = 1f,
                        strokeLineCap = StrokeCap.Butt,
                        strokeLineJoin = StrokeJoin.Bevel,
                        strokeLineMiter = 1f,
                        pathFillType = PathFillType.EvenOdd,
                    ) {
                        moveTo(7.219f, 11.063f)
                        curveTo(7.881f, 12.052f, 9.061f, 11.561f, 9.187f, 11.016f)
                        curveTo(8.902f, 10.949f, 8.734f, 10.708f, 8.484f, 10.687f)
                        curveTo(8.447f, 10.791f, 8.466f, 10.763f, 8.377f, 10.819f)
                        curveTo(8.328f, 10.851f, 8.265f, 10.865f, 8.209f, 10.863f)
                        curveTo(8.053f, 10.856f, 7.983f, 10.76f, 7.875f, 10.687f)
                        curveTo(7.658f, 10.802f, 7.417f, 10.93f, 7.219f, 11.062f)
                        close()
                    }
                }
                .build()
        return _nfcReaderIcon!!
    }

private var _nfcReaderIcon: ImageVector? = null
