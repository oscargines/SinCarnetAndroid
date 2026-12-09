package com.oscar.sincarnet.data.datasource.nfc

import android.nfc.Tag
import android.util.Log
import com.oscar.sincarnet.domain.model.NfcTagDebugInfo
import kotlinx.coroutines.channels.Channel
import java.util.concurrent.atomic.AtomicReference

/**
 * Etiqueta NFC detectada junto con el instante de captura.
 *
 * El objeto [tag] debe entregarse inmediatamente al lector. Un [Tag] de
 * Android queda obsoleto cuando el servicio NFC vuelve a descubrir la
 * etiqueta; por eso no debe almacenarse indefinidamente a la espera de una
 * lectura.
 *
 * @param tag Etiqueta detectada por ReaderMode
 * @param capturedAtMillis Marca temporal de captura (`System.currentTimeMillis`)
 */
data class CapturedTag(
    val tag: Tag,
    val capturedAtMillis: Long
)

/**
 * Repositorio singleton que transporta la etiqueta NFC detectada en ReaderMode
 * hasta el consumidor de la lectura.
 *
 * Utiliza un canal con capacidad de un elemento (`CONFLATED`) para que:
 * - El callback de ReaderMode nunca se bloquee.
 * - Solo se conserve la detección más reciente.
 * - El consumidor espere de forma suspendida, sin polling.
 *
 * El flujo típico es:
 * 1. MainActivity activa ReaderMode y recibe el tag en [update].
 * 2. La capa de presentación espera en [nextTag] y lanza la lectura.
 * 3. Antes de cada intento se invoca [clear] para descartar detecciones previas.
 */
object NfcTagRepository {
    private const val TAG = "NfcTagRepo"

    private val tagChannel = Channel<CapturedTag>(Channel.CONFLATED)

    private val latestTagRef = AtomicReference<Tag?>(null)
    private val latestTagMillisRef = AtomicReference<Long>(0L)

    /**
     * Publica una etiqueta NFC detectada.
     *
     * Si había una detección sin consumir, se sustituye por esta.
     *
     * @param tag Etiqueta detectada o null (será ignorada con advertencia).
     */
    fun update(tag: Tag?) {
        if (tag == null) {
            Log.w(TAG, "update() recibido tag=null (ignorado)")
            return
        }
        val now = System.currentTimeMillis()
        latestTagRef.set(tag)
        latestTagMillisRef.set(now)
        tagChannel.trySend(CapturedTag(tag = tag, capturedAtMillis = now))
        val uid = tag.id?.joinToString(":") { "%02X".format(it) }.orEmpty()
        Log.i(TAG, "update() uid=$uid techs=${tag.techList.joinToString()} timestamp=$now")
    }

    /**
     * Espera de forma suspendida la siguiente etiqueta detectada.
     *
     * Si no hay consumidor activo, la última detección queda retenida en el
     * canal hasta que se invoque [clear] o se consuma.
     *
     * @return Etiqueta recién detectada
     */
    suspend fun nextTag(): CapturedTag = tagChannel.receive()

    /**
     * Obtiene la etiqueta NFC más recientemente detectada sin consumirla del canal.
     *
     * @return Etiqueta almacenada o null si no hay ninguna.
     */
    fun getLatest(): Tag? {
        val tag = latestTagRef.get()
        val info = debugInfo()
        Log.d(TAG, "getLatest() hasTag=${info.hasTag} uid=${info.uid} ageMs=${info.ageMs} capturedAt=${info.capturedAtMillis} techs=${info.techList}")
        return tag
    }

    /**
     * Limpia el estado y descarta cualquier detección pendiente en el canal.
     * Debe invocarse antes de iniciar un nuevo intento de lectura.
     */
    fun clear() {
        latestTagRef.set(null)
        latestTagMillisRef.set(0L)
        while (tagChannel.tryReceive().isSuccess) {
            // Descartar detecciones anteriores al nuevo intento
        }
        Log.i(TAG, "clear() repositorio NFC reiniciado")
    }

    /**
     * Obtiene información de depuración sobre la etiqueta NFC actual.
     *
     * @return Estructura con información de depuración.
     */
    fun debugInfo(): NfcTagDebugInfo {
        val tag = latestTagRef.get()
        val ts = latestTagMillisRef.get()
        val now = System.currentTimeMillis()
        val uid = tag?.id?.joinToString(":") { "%02X".format(it) }.orEmpty()
        val techs = tag?.techList?.joinToString().orEmpty()
        val age = if (ts > 0L) now - ts else -1L
        return NfcTagDebugInfo(
            hasTag = tag != null,
            uid = uid,
            techList = techs,
            ageMs = age,
            capturedAtMillis = ts
        )
    }
}