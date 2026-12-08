package com.oscar.sincarnet.data.qr

import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer

/**
 * Lee el QR del «Traspaso de Diligencias» a partir de los frames de la
 * cámara (CameraX + ZXing, sin Play Services).
 *
 * Toma el plano de luminancia (Y), lo gira hasta dejarlo recto según la
 * orientación del sensor y lo pasa al lector de ZXing. El resultado sólo se
 * acepta si además es un payload válido de traspaso ([TraspasoQrCodec]).
 */
object TraspasoQrFrameDecoder {

    /**
     * Intenta leer el QR de traspaso en un frame de la cámara.
     *
     * @param imagen Frame capturado por CameraX (no se cierra aquí)
     * @return El payload leído o `null` si el frame no contiene un QR
     * válido de traspaso.
     */
    fun decodificar(imagen: ImageProxy): TraspasoQrPayload? {
        val plano = imagen.planes.firstOrNull() ?: return null
        val ancho = imagen.width
        val alto = imagen.height
        if (ancho <= 0 || alto <= 0) return null

        val buffer = plano.buffer
        val limite = buffer.limit()
        val rowStride = plano.rowStride
        val pixelStride = plano.pixelStride

        // Copia el plano Y a un buffer contiguo (hay que respetar el stride).
        val luminancia = ByteArray(ancho * alto)
        for (fila in 0 until alto) {
            val base = fila * rowStride
            val destino = fila * ancho
            for (columna in 0 until ancho) {
                val indice = base + columna * pixelStride
                if (indice >= limite) return null
                luminancia[destino + columna] = buffer.get(indice)
            }
        }

        val orientada = rotarLuminancia(
            luminancia,
            ancho,
            alto,
            imagen.imageInfo.rotationDegrees
        )
        return decodificarLuminancia(orientada.datos, orientada.ancho, orientada.alto)
    }

    // ═══════════════════════════════════════════════════════════════════
    // PRIVADOS
    // ═══════════════════════════════════════════════════════════════════

    private data class LuminanciaOrientada(val datos: ByteArray, val ancho: Int, val alto: Int)

    private fun decodificarLuminancia(datos: ByteArray, ancho: Int, alto: Int): TraspasoQrPayload? {
        if (ancho <= 0 || alto <= 0) return null
        return try {
            val fuente = PlanarYUVLuminanceSource(datos, ancho, alto, 0, 0, ancho, alto, false)
            val binario = BinaryBitmap(HybridBinarizer(fuente))
            val hints = mapOf(
                DecodeHintType.TRY_HARDER to true,
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                DecodeHintType.CHARACTER_SET to TraspasoQrCodec.QR_CHARSET.name()
            )
            val resultado = MultiFormatReader().decode(binario, hints)
            TraspasoQrCodec.decodificarDeTexto(resultado.text)
        } catch (_: Exception) {
            // NotFoundException y company: el frame no contenía un QR legible.
            null
        }
    }

    /**
     * Gira la luminancia para que quede recta (los sensores suelen entregar
     * el frame girado 90°).
     */
    private fun rotarLuminancia(datos: ByteArray, ancho: Int, alto: Int, grados: Int): LuminanciaOrientada {
        return when (((grados % 360) + 360) % 360) {
            90 -> {
                val salida = ByteArray(ancho * alto)
                for (y in 0 until alto) {
                    val origen = y * ancho
                    for (x in 0 until ancho) {
                        salida[x * alto + (alto - 1 - y)] = datos[origen + x]
                    }
                }
                LuminanciaOrientada(salida, alto, ancho)
            }
            180 -> {
                val salida = ByteArray(ancho * alto)
                val total = ancho * alto
                for (i in 0 until total) {
                    salida[total - 1 - i] = datos[i]
                }
                LuminanciaOrientada(salida, ancho, alto)
            }
            270 -> {
                val salida = ByteArray(ancho * alto)
                for (y in 0 until alto) {
                    val origen = y * ancho
                    for (x in 0 until ancho) {
                        salida[(ancho - 1 - x) * alto + y] = datos[origen + x]
                    }
                }
                LuminanciaOrientada(salida, alto, ancho)
            }
            else -> LuminanciaOrientada(datos, ancho, alto)
        }
    }
}
