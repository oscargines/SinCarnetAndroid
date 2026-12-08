package com.oscar.sincarnet.data.qr

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.charset.Charset
import java.util.zip.Deflater
import java.util.zip.Inflater

/**
 * Raster binario de una firma: 1 bit por píxel, fila a fila, de izquierda a
 * derecha y de arriba abajo. Un bit a 1 significa «hay tinta».
 *
 * @property ancho Ancho del raster en píxeles
 * @property alto Alto del raster en píxeles
 * @property bits Bits empaquetados (MSB primero); tamaño `(ancho*alto+7)/8`
 */
data class FirmaRaster(
    val ancho: Int,
    val alto: Int,
    val bits: ByteArray
) {
    init {
        require(ancho > 0 && alto > 0) { "Dimensiones no válidas: ${ancho}x$alto" }
        require(bits.size == (ancho * alto + 7) / 8) {
            "Tamaño de bits incoherente: ${bits.size} para ${ancho}x$alto"
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FirmaRaster) return false
        return ancho == other.ancho && alto == other.alto && bits.contentEquals(other.bits)
    }

    override fun hashCode(): Int {
        var result = ancho
        result = 31 * result + alto
        result = 31 * result + bits.contentHashCode()
        return result
    }
}

/**
 * Contenido del único QR del «Traspaso de Diligencias».
 *
 * Lo rellena el **transmisor** (atestado, fecha, hora, unidad y firmas) y lo
 * consume el **receptor** al escanearlo.
 *
 * @property atestadoNumero Número de atestado (p. ej. 2958/2026)
 * @property entregaFecha Fecha de entrega (dd-MM-yyyy)
 * @property entregaHora Hora de entrega (HH:mm)
 * @property unidad Unidad tomada de Datos actuantes
 * @property instructorTip TIP del instructor (fuerza actuante 1)
 * @property secretaryTip TIP del secretario (fuerza actuante 2)
 * @property firmaInstructor Firma del instructor (fuerza actuante 1)
 * @property firmaSecretario Firma del secretario (fuerza actuante 2)
 */
data class TraspasoQrPayload(
    val atestadoNumero: String,
    val entregaFecha: String,
    val entregaHora: String,
    val unidad: String,
    val instructorTip: String,
    val secretaryTip: String,
    val firmaInstructor: FirmaRaster?,
    val firmaSecretario: FirmaRaster?
)

/**
 * Codificación binaria del contenido del QR del traspaso de diligencias.
 *
 * Estructura del paquete:
 * ```
 * magic "SCTD" | versión (1 byte) | 6 cadenas (2 bytes de longitud + UTF-8)
 * | firma1 (1 byte de flag [+ 2+2+4 bytes de cabecera + deflate])
 * | firma2 (idem)
 * ```
 *
 * Las firmas viajan reducidas a 1 bit por píxel y comprimidas con Deflate
 * para que las dos quepan en un único QR (máximo [MAX_BYTES]).
 *
 * Este objeto es Kotlin puro (sin `android.graphics` ni ZXing) para poder
 * probarse con un test de ida y vuelta en la JVM.
 */
object TraspasoQrCodec {

    /** Charset1:1 usado para viajar como texto dentro del QR ( ZXing ). */
    val QR_CHARSET: Charset = Charset.forName("ISO-8859-1")

    /**
     * Tamaño máximo del contenido codificado. Un QR versión 40 con
     * corrección de error L admite 2.953 bytes, pero los códigos muy
     * densos cuestan de leer; nos quedamos por debajo.
     */
    const val MAX_BYTES = 2300

    /** Anchos de firma que se prueban, de mayor a menor calidad. */
    val ANCHOS_FIRMA = intArrayOf(480, 320, 240, 192, 160)

    private val MAGIC = byteArrayOf('S'.code.toByte(), 'C'.code.toByte(), 'T'.code.toByte(), 'D'.code.toByte())
    private const val VERSION: Byte = 1

    // ═══════════════════════════════════════════════════════════════════
    // CÓDIGO / DESCÓDIGO
    // ═══════════════════════════════════════════════════════════════════

    /** Serializa el payload a bytes listos para meter en un QR. */
    fun codificar(payload: TraspasoQrPayload): ByteArray {
        val output = ByteArrayOutputStream()
        DataOutputStream(output).use { out ->
            out.write(MAGIC)
            out.writeByte(VERSION.toInt())
            out.writeCadena(payload.atestadoNumero)
            out.writeCadena(payload.entregaFecha)
            out.writeCadena(payload.entregaHora)
            out.writeCadena(payload.unidad)
            out.writeCadena(payload.instructorTip)
            out.writeCadena(payload.secretaryTip)
            out.writeFirma(payload.firmaInstructor)
            out.writeFirma(payload.firmaSecretario)
        }
        return output.toByteArray()
    }

    /**
     * Lee un payload previamente [codificado].
     *
     * @return El payload o `null` si la cabecera no corresponde a un QR de
     * este traspaso (magia o versión desconocidas).
     */
    fun decodificar(bytes: ByteArray): TraspasoQrPayload? = try {
        DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            val magic = ByteArray(MAGIC.size)
            input.readFully(magic)
            if (!magic.contentEquals(MAGIC)) return null
            val version = input.readByte()
            if (version != VERSION) return null
            TraspasoQrPayload(
                atestadoNumero = input.readCadena(),
                entregaFecha = input.readCadena(),
                entregaHora = input.readCadena(),
                unidad = input.readCadena(),
                instructorTip = input.readCadena(),
                secretaryTip = input.readCadena(),
                firmaInstructor = input.readFirma(),
                firmaSecretario = input.readFirma()
            )
        }
    } catch (_: Exception) {
        null
    }

    /** Serializa el payload como texto ISO-8859-1 (formato que espera ZXing). */
    fun codificarATexto(payload: TraspasoQrPayload): String =
        String(codificar(payload), QR_CHARSET)

    /** Decodifica el texto devuelto por el lector de ZXing. */
    fun decodificarDeTexto(texto: String): TraspasoQrPayload? =
        decodificar(texto.toByteArray(QR_CHARSET))

    // ═══════════════════════════════════════════════════════════════════
    // FIRMAS
    // ═══════════════════════════════════════════════════════════════════

    /** Empaqueta los bits del raster y los comprime con Deflate. */
    fun empaquetarFirma(raster: FirmaRaster): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        return try {
            deflater.setInput(raster.bits)
            deflater.finish()
            // Bucle explícito: el buffer tiene que poder crecer, porque la
            // salida comprimida puede superar el tamaño de entrada.
            val salida = ByteArrayOutputStream(raster.bits.size / 2 + 32)
            val trozo = ByteArray(4096)
            while (!deflater.finished()) {
                val escritos = deflater.deflate(trozo)
                if (escritos > 0) salida.write(trozo, 0, escritos)
            }
            salida.toByteArray()
        } finally {
            deflater.end()
        }
    }

    /**
     * Invierte [empaquetarFirma].
     *
     * @return El raster o `null` si los datos no tienen el tamaño esperado.
     */
    fun desempaquetarFirma(datos: ByteArray, ancho: Int, alto: Int): FirmaRaster? {
        val esperado = (ancho * alto + 7) / 8
        return try {
            val inflater = Inflater()
            val bits = try {
                inflater.setInput(datos)
                val buffer = ByteArray(esperado)
                val total = inflater.inflate(buffer)
                if (total != esperado) return null
                buffer
            } finally {
                inflater.end()
            }
            FirmaRaster(ancho, alto, bits)
        } catch (_: Exception) {
            null
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    // PRIVADOS
    // ═══════════════════════════════════════════════════════════════════

    private fun DataOutputStream.writeCadena(valor: String) {
        val bytes = valor.toByteArray(Charsets.UTF_8)
        require(bytes.size <= 0xFFFF) { "Cadena demasiado larga" }
        writeShort(bytes.size)
        write(bytes)
    }

    private fun DataInputStream.readCadena(): String {
        val longitud = readUnsignedShort()
        val bytes = ByteArray(longitud)
        readFully(bytes)
        return String(bytes, Charsets.UTF_8)
    }

    private fun DataOutputStream.writeFirma(raster: FirmaRaster?) {
        if (raster == null) {
            writeByte(0)
            return
        }
        val comprimido = empaquetarFirma(raster)
        writeByte(1)
        writeShort(raster.ancho)
        writeShort(raster.alto)
        writeInt(comprimido.size)
        write(comprimido)
    }

    private fun DataInputStream.readFirma(): FirmaRaster? {
        return when (readByte().toInt() and 0xFF) {
            0 -> null
            1 -> {
                val ancho = readUnsignedShort()
                val alto = readUnsignedShort()
                val longitud = readInt()
                if (longitud < 0 || longitud > MAX_BYTES * 2) return null
                val datos = ByteArray(longitud)
                readFully(datos)
                desempaquetarFirma(datos, ancho, alto)
            }
            else -> null
        }
    }
}
