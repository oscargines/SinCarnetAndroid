package com.oscar.sincarnet.data.qr

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

/**
 * Pruebas del códec del QR del «Traspaso de Diligencias».
 *
 * Comprueban la ida y vuelta del paquete (datos + firmas), que las firmas
 * comprimidas no superan el tamaño admisible y que ZXing sí puede pintar el
 * código con ese contenido.
 */
class TraspasoQrCodecTest {

    // ═══════════════════════════════════════════════════════════════════
    // IDA Y VUELTA
    // ═══════════════════════════════════════════════════════════════════

    @Test
    fun roundTripSoloMetadatos() {
        val original = TraspasoQrPayload(
            atestadoNumero = "2958/2026",
            entregaFecha = "07-12-2026",
            entregaHora = "09:45",
            unidad = "Área de Tráfico de Sevilla / Destacamento de Dos Hermanas",
            instructorTip = "12345A",
            secretaryTip = "67890B",
            firmaInstructor = null,
            firmaSecretario = null
        )

        val bytes = TraspasoQrCodec.codificar(original)
        val recuperado = TraspasoQrCodec.decodificar(bytes)

        assertNotNull(recuperado)
        assertEquals(original, recuperado)
    }

    @Test
    fun roundTripConFirmas() {
        val original = TraspasoQrPayload(
            atestadoNumero = "1/2026",
            entregaFecha = "01-01-2026",
            entregaHora = "23:59",
            unidad = "EIS de Madrid",
            instructorTip = "",
            secretaryTip = "",
            firmaInstructor = rasterFirma(320, 90),
            firmaSecretario = rasterFirma(240, 70)
        )

        val recuperado = TraspasoQrCodec.decodificar(TraspasoQrCodec.codificar(original))

        assertNotNull(recuperado)
        assertEquals(original.atestadoNumero, recuperado!!.atestadoNumero)
        assertEquals(original.entregaFecha, recuperado.entregaFecha)
        assertEquals(original.entregaHora, recuperado.entregaHora)
        assertEquals(original.unidad, recuperado.unidad)
        assertEquals(original.firmaInstructor, recuperado.firmaInstructor)
        assertEquals(original.firmaSecretario, recuperado.firmaSecretario)
    }

    @Test
    fun roundTripATextoIso88591() {
        val original = TraspasoQrPayload(
            atestadoNumero = "2958/2026",
            entregaFecha = "07-12-2026",
            entregaHora = "09:45",
            unidad = "Puesto de Écija",
            instructorTip = "111",
            secretaryTip = "222",
            firmaInstructor = rasterFirma(160, 50),
            firmaSecretario = rasterFirma(160, 50)
        )

        val texto = TraspasoQrCodec.codificarATexto(original)
        val recuperado = TraspasoQrCodec.decodificarDeTexto(texto)

        assertEquals(original, recuperado)
    }

    @Test
    fun decodificarRechazaContenidoAjeno() {
        assertNull(TraspasoQrCodec.decodificar("Esto no es un traspaso".toByteArray()))
        assertNull(TraspasoQrCodec.decodificar(ByteArray(0)))
        assertNull(TraspasoQrCodec.decodificarDeTexto("http://ejemplo.com/atestado"))
    }

    // ═══════════════════════════════════════════════════════════════════
    // FIRMAS
    // ═══════════════════════════════════════════════════════════════════

    @Test
    fun empaquetadoDeFirmaEsReversible() {
        val raster = rasterFirma(192, 60)
        val comprimido = TraspasoQrCodec.empaquetarFirma(raster)
        val recuperado = TraspasoQrCodec.desempaquetarFirma(comprimido, raster.ancho, raster.alto)

        assertNotNull(recuperado)
        assertEquals(raster, recuperado)
        assertTrue(
            "La compresión debería reducir el trazo (${comprimido.size} < ${raster.bits.size})",
            comprimido.size < raster.bits.size
        )
    }

    @Test
    fun desempaquetadoRechazaDatosCorruptos() {
        assertNull(TraspasoQrCodec.desempaquetarFirma(ByteArray(4), 160, 40))
        assertNull(TraspasoQrCodec.desempaquetarFirma("hola".toByteArray(), 160, 40))
    }

    // ═══════════════════════════════════════════════════════════════════
    // TAMAÑO Y QR
    // ═══════════════════════════════════════════════════════════════════

    @Test
    fun payloadDeTraspasoRealCabeEnUnQr() {
        // Dos firmas a la resolución mínima, que es el peor caso admitido.
        val payload = TraspasoQrPayload(
            atestadoNumero = "2958/2026",
            entregaFecha = "07-12-2026",
            entregaHora = "09:45",
            unidad = "Área de Tráfico de Sevilla / Destacamento de Dos Hermanas",
            instructorTip = "12345A",
            secretaryTip = "67890B",
            firmaInstructor = rasterFirma(TraspasoQrCodec.ANCHOS_FIRMA.last(), 48),
            firmaSecretario = rasterFirma(TraspasoQrCodec.ANCHOS_FIRMA.last(), 48)
        )

        val bytes = TraspasoQrCodec.codificar(payload)

        assertTrue(
            "El contenido no cabe en un QR (${bytes.size} > ${TraspasoQrCodec.MAX_BYTES})",
            bytes.size <= TraspasoQrCodec.MAX_BYTES
        )
        assertFalse(bytes.isEmpty())
    }

    @Test
    fun zxingPuedePintarElPayload() {
        val payload = TraspasoQrPayload(
            atestadoNumero = "2958/2026",
            entregaFecha = "07-12-2026",
            entregaHora = "09:45",
            unidad = "Puesto de Écija",
            instructorTip = "12345A",
            secretaryTip = "67890B",
            firmaInstructor = rasterFirma(160, 48),
            firmaSecretario = rasterFirma(160, 48)
        )
        val texto = TraspasoQrCodec.codificarATexto(payload)

        val matriz = QRCodeWriter().encode(
            texto,
            BarcodeFormat.QR_CODE,
            512,
            512,
            mapOf(
                EncodeHintType.CHARACTER_SET to TraspasoQrCodec.QR_CHARSET.name(),
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L,
                EncodeHintType.MARGIN to 2
            )
        )

        assertTrue(matriz.width > 0)
        assertTrue(matriz.height > 0)
    }

    // ═══════════════════════════════════════════════════════════════════
    // AUXILIARES
    // ═══════════════════════════════════════════════════════════════════

    /**
     * Raster sintético con forma de firma: trazos ondulados y algunos
     * bucles, igual de comprimible que un trazo real.
     */
    private fun rasterFirma(ancho: Int, alto: Int): FirmaRaster {
        val bits = ByteArray((ancho * alto + 7) / 8)
        fun pintar(x: Int, y: Int) {
            if (x < 0 || x >= ancho || y < 0 || y >= alto) return
            val indice = y * ancho + x
            bits[indice / 8] = (bits[indice / 8].toInt() or (0x80 shr (indice % 8))).toByte()
        }

        for (y in 0 until alto) {
            val centro = (ancho / 2 + sin(y / 6.0) * ancho / 4).toInt()
            for (desplazamiento in -2..2) pintar(centro + desplazamiento, y)
        }
        for (i in 0 until 40) {
            val cx = ancho / 8 + i * (ancho * 3 / 4) / 40
            val cy = alto / 2 + sin(i / 3.0).toInt() * alto / 3
            for (desplazamiento in -3..3) {
                pintar(cx + desplazamiento, cy)
                pintar(cx, cy + desplazamiento)
            }
        }
        return FirmaRaster(ancho, alto, bits)
    }
}
