package com.oscar.sincarnet.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream

/**
 * Persistencia de las firmas del instructor y del secretario recibidas al
 * escanear el QR del «Traspaso de Diligencias».
 *
 * Las firmas de la app sólo viven en memoria, así que el receptor las guarda
 * como PNG en el almacenamiento interno para poder pintarlas en el PDF
 * aunque cierre y vuelva a entrar.
 *
 * Directorio: `filesDir/traspaso/`.
 */
class TraspasoQrStorage(private val context: Context) {

    private val directorio: File
        get() = File(context.filesDir, DIRECTORIO).apply { mkdirs() }

    private val ficheroInstructor: File
        get() = File(directorio, FICHERO_INSTRUCTOR)

    private val ficheroSecretario: File
        get() = File(directorio, FICHERO_SECRETARIO)

    private val ficheroTramitador: File
        get() = File(directorio, FICHERO_TRAMITADOR)

    /**
     * Guarda las firmas recibidas en el QR.
     *
     * Un `null` borra el fichero correspondiente.
     *
     * @return true si las dos firmas quedaron escritas (o borradas).
     */
    fun guardarFirmas(instructor: Bitmap?, secretario: Bitmap?): Boolean {
        val instructorOk = guardar(instructor, ficheroInstructor)
        val secretarioOk = guardar(secretario, ficheroSecretario)
        return instructorOk && secretarioOk
    }

    /** Firma del instructor (fuerza actuante 1) o `null` si no está guardada. */
    fun cargarFirmaInstructor(): Bitmap? = cargar(ficheroInstructor)

    /** Firma del secretario (fuerza actuante 2) o `null` si no está guardada. */
    fun cargarFirmaSecretario(): Bitmap? = cargar(ficheroSecretario)

    /**
     * Guarda la firma del instructor/tramitador capturada en este dispositivo.
     *
     * A diferencia de las del QR, ésta se captura localmente y debe persistir
     * entre sesiones para poder pintarse en el PDF.
     *
     * @return true si se escribió (o se borró al pasar `null`).
     */
    fun guardarFirmaTramitador(bitmap: Bitmap?): Boolean = guardar(bitmap, ficheroTramitador)

    /** Firma del instructor/tramitador o `null` si no está guardada. */
    fun cargarFirmaTramitador(): Bitmap? = cargar(ficheroTramitador)

    /**
     * Elimina todas las firmas del traspaso (las recibidas en el QR y la del
     * instructor/tramitador), por ejemplo al empezar un traspaso nuevo.
     */
    fun borrarFirmas() {
        ficheroInstructor.delete()
        ficheroSecretario.delete()
        ficheroTramitador.delete()
    }

    private fun guardar(bitmap: Bitmap?, fichero: File): Boolean {
        if (bitmap == null) {
            fichero.delete()
            return true
        }
        return runCatching {
            FileOutputStream(fichero).use { salida ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, salida)
            }
        }.isSuccess
    }

    private fun cargar(fichero: File): Bitmap? {
        if (!fichero.exists()) return null
        return runCatching {
            BitmapFactory.decodeFile(fichero.absolutePath)
        }.getOrNull()
    }

    companion object {
        private const val DIRECTORIO = "traspaso"
        private const val FICHERO_INSTRUCTOR = "firma_instructor.png"
        private const val FICHERO_SECRETARIO = "firma_secretario.png"
        private const val FICHERO_TRAMITADOR = "firma_tramitador.png"
    }
}
