package com.oscar.sincarnet.data.qr

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlin.math.max

/**
 * Lado gráfico del QR del «Traspaso de Diligencias».
 *
 * Convierte las firmas a [FirmaRaster] (recorte, blanco/negro y reducción
 * adaptativa para que quepan en un único QR) y pinta el código QR como
 * [Bitmap] listo para mostrarse en pantalla.
 */
object TraspasoQrImage {

    /** Umbral de luminancia por debajo del cual un píxel se considera tinta. */
    private const val UMBRAL_TINTA = 200

    /** Margen (en píxeles de origen) que se deja alrededor del trazo. */
    private const val MARGEN_RECORTE = 2

    /** Tamaño en píxeles del QR que se muestra en pantalla. */
    const val TAMANO_QR_PX = 1024

    // ═══════════════════════════════════════════════════════════════════
    // PAYLOAD
    // ═══════════════════════════════════════════════════════════════════

    /**
     * Construye el payload del QR reduciendo las firmas hasta que todo quepa
     * en [TraspasoQrCodec.MAX_BYTES].
     *
     * Se prueban los anchos de [TraspasoQrCodec.ANCHOS_FIRMA] de mayor a
     * menor, bajando siempre la firma que ocupe más.
     *
     * @return El payload o `null` si ni a la resolución mínima cabe
     * (`null` también si falta alguna firma, que el llamador debe validar).
     */
    fun construirPayload(
        atestadoNumero: String,
        entregaFecha: String,
        entregaHora: String,
        unidad: String,
        instructorTip: String,
        secretaryTip: String,
        firmaInstructor: Bitmap?,
        firmaSecretario: Bitmap?
    ): TraspasoQrPayload? {
        val instructor = firmaInstructor ?: return null
        val secretario = firmaSecretario ?: return null

        val cache = HashMap<Pair<Int, Int>, FirmaRaster?>()
        fun raster(firma: Bitmap, indice: Int): FirmaRaster? {
            val ancho = TraspasoQrCodec.ANCHOS_FIRMA[indice]
            val clave = (if (firma === instructor) 0 else 1) to ancho
            return cache.getOrPut(clave) { rasterizarFirma(firma, ancho) }
        }

        var indiceInstructor = 0
        var indiceSecretario = 0
        val ultimo = TraspasoQrCodec.ANCHOS_FIRMA.lastIndex

        while (true) {
            val rasterInstructor = raster(instructor, indiceInstructor) ?: return null
            val rasterSecretario = raster(secretario, indiceSecretario) ?: return null
            val candidato = TraspasoQrPayload(
                atestadoNumero = atestadoNumero,
                entregaFecha = entregaFecha,
                entregaHora = entregaHora,
                unidad = unidad,
                instructorTip = instructorTip,
                secretaryTip = secretaryTip,
                firmaInstructor = rasterInstructor,
                firmaSecretario = rasterSecretario
            )
            if (TraspasoQrCodec.codificar(candidato).size <= TraspasoQrCodec.MAX_BYTES) {
                return candidato
            }
            if (indiceInstructor == ultimo && indiceSecretario == ultimo) return null

            // Se reduce la firma que más ocupa; si empatan, el instructor.
            val pesoInstructor = TraspasoQrCodec.empaquetarFirma(rasterInstructor).size
            val pesoSecretario = TraspasoQrCodec.empaquetarFirma(rasterSecretario).size
            if (pesoInstructor >= pesoSecretario && indiceInstructor < ultimo) {
                indiceInstructor += 1
            } else if (indiceSecretario < ultimo) {
                indiceSecretario += 1
            } else {
                indiceInstructor += 1
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    // QR
    // ═══════════════════════════════════════════════════════════════════

    /**
     * Pinta el QR del [contenido] binario.
     *
     * Se usa corrección de error L (la que deja más sitio) y margen de 2
     * módulos.
     *
     * @param contenido Bytes ya codificados con [TraspasoQrCodec.codificar]
     * @return El bitmap del código o `null` si ZXing no puede generarlo.
     */
    fun generarQrBitmap(contenido: ByteArray, tamanoPx: Int = TAMANO_QR_PX): Bitmap? = try {
        val texto = String(contenido, TraspasoQrCodec.QR_CHARSET)
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to TraspasoQrCodec.QR_CHARSET.name(),
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L,
            EncodeHintType.MARGIN to 2
        )
        val matriz: BitMatrix = QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, tamanoPx, tamanoPx, hints)
        val bitmap = Bitmap.createBitmap(matriz.width, matriz.height, Bitmap.Config.ARGB_8888)
        val ancho = matriz.width
        val pixels = IntArray(ancho * matriz.height)
        for (y in 0 until matriz.height) {
            val fila = y * ancho
            for (x in 0 until ancho) {
                pixels[fila + x] = if (matriz.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        bitmap.setPixels(pixels, 0, ancho, 0, 0, ancho, matriz.height)
        bitmap
    } catch (_: Exception) {
        null
    }

    // ═══════════════════════════════════════════════════════════════════
    // FIRMAS
    // ═══════════════════════════════════════════════════════════════════

    /**
     * Reduce una firma a un raster de 1 bit por píxel: la recorta a su trazo,
     * la pasa a blanco y negro y la escala al ancho pedido.
     *
     * @param fuente Firma original (no se modifica)
     * @param anchoObjetivo Ancho deseado en píxeles
     * @return El raster o `null` si la firma está vacía.
     */
    fun rasterizarFirma(fuente: Bitmap, anchoObjetivo: Int): FirmaRaster? {
        if (fuente.width <= 0 || fuente.height <= 0 || anchoObjetivo <= 0) return null
        val original = if (fuente.config == Bitmap.Config.ARGB_8888) {
            fuente
        } else {
            fuente.copy(Bitmap.Config.ARGB_8888, false) ?: return null
        }
        val ancho = original.width
        val alto = original.height
        val pixels = IntArray(ancho * alto)
        original.getPixels(pixels, 0, ancho, 0, 0, ancho, alto)

        val caja = recorteDeTinta(pixels, ancho, alto) ?: return null
        val (izquierda, superior, derecha, inferior) = caja

        val anchoRecorte = derecha - izquierda
        val altoRecorte = inferior - superior
        val anchoFinal = max(1, anchoObjetivo)
        val altoFinal = max(1, (altoRecorte * anchoFinal) / anchoRecorte)

        val bits = ByteArray((anchoFinal * altoFinal + 7) / 8)
        for (ty in 0 until altoFinal) {
            val sy0 = superior + (ty * altoRecorte) / altoFinal
            val sy1 = max(sy0 + 1, superior + ((ty + 1) * altoRecorte) / altoFinal)
            for (tx in 0 until anchoFinal) {
                val sx0 = izquierda + (tx * anchoRecorte) / anchoFinal
                val sx1 = max(sx0 + 1, izquierda + ((tx + 1) * anchoRecorte) / anchoFinal)
                var suma = 0
                var cuenta = 0
                for (sy in sy0 until sy1) {
                    val fila = sy * ancho
                    for (sx in sx0 until sx1) {
                        suma += luminancia(pixels[fila + sx])
                        cuenta += 1
                    }
                }
                if (cuenta > 0 && suma / cuenta < UMBRAL_TINTA) {
                    val indice = ty * anchoFinal + tx
                    bits[indice / 8] = (bits[indice / 8].toInt() or (0x80 shr (indice % 8))).toByte()
                }
            }
        }
        return FirmaRaster(anchoFinal, altoFinal, bits)
    }

    /**
     * Convierte un raster de vuelta a un bitmap (fondo blanco, tinta negra).
     *
     * Se usa para guardar la firma recibida y pintarla en el PDF.
     */
    fun rasterAImagen(raster: FirmaRaster): Bitmap {
        val bitmap = Bitmap.createBitmap(raster.ancho, raster.alto, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(raster.ancho * raster.alto)
        for (i in pixels.indices) {
            val byte = raster.bits[i / 8].toInt()
            val encendido = (byte shr (7 - (i % 8))) and 1 == 1
            pixels[i] = if (encendido) Color.BLACK else Color.WHITE
        }
        bitmap.setPixels(pixels, 0, raster.ancho, 0, 0, raster.ancho, raster.alto)
        return bitmap
    }

    // ═══════════════════════════════════════════════════════════════════
    // PRIVADOS
    // ═══════════════════════════════════════════════════════════════════

    private fun luminancia(argb: Int): Int {
        val rojo = (argb shr 16) and 0xFF
        val verde = (argb shr 8) and 0xFF
        val azul = argb and 0xFF
        return (rojo * 299 + verde * 587 + azul * 114) / 1000
    }

    /**
     * Caja delimitadora del trazo, con un pequeño margen.
     *
     * @return `(izquierda, superior, derecha, inferior)` con `derecha` e
     * `inferior` excluyentes, o `null` si no hay tinta.
     */
    private fun recorteDeTinta(pixels: IntArray, ancho: Int, alto: Int): IntArray? {
        var minIzquierda = ancho
        var minSuperior = alto
        var maxDerecha = -1
        var maxInferior = -1
        for (y in 0 until alto) {
            val fila = y * ancho
            for (x in 0 until ancho) {
                if (luminancia(pixels[fila + x]) < UMBRAL_TINTA) {
                    if (x < minIzquierda) minIzquierda = x
                    if (x > maxDerecha) maxDerecha = x
                    if (y < minSuperior) minSuperior = y
                    if (y > maxInferior) maxInferior = y
                }
            }
        }
        if (maxDerecha < 0) return null
        val izquierda = max(0, minIzquierda - MARGEN_RECORTE)
        val superior = max(0, minSuperior - MARGEN_RECORTE)
        val derecha = minOf(ancho, maxDerecha + 1 + MARGEN_RECORTE)
        val inferior = minOf(alto, maxInferior + 1 + MARGEN_RECORTE)
        if (derecha <= izquierda || inferior <= superior) return null
        return intArrayOf(izquierda, superior, derecha, inferior)
    }
}
