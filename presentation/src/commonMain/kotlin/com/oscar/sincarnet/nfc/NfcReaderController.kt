package com.oscar.sincarnet.nfc

/**
 * Estado del lector NFC tras intentar activarlo para una lectura de DNI.
 *
 * Permite que la capa de presentación muestre un mensaje localizado claro
 * (NFC apagado, no soportado, error) en lugar de dejar al usuario esperando
 * indefinidamente sin saber qué falla.
 */
enum class NfcAvailability {
    /** ReaderMode activado correctamente; se puede esperar el documento. */
    READY,

    /** El adaptador NFC existe pero está desactivado en los ajustes. */
    DISABLED,

    /** El dispositivo no tiene hardware NFC. */
    UNSUPPORTED,

    /** Fallo inesperado al habilitar ReaderMode (se registra en log). */
    ERROR
}

/**
 * Interfaz para controlar el modo lector NFC desde la capa de presentación.
 * Implementada por [MainActivity] y proporcionada via CompositionLocal.
 */
interface NfcReaderController {
    /**
     * Activa ReaderMode para una lectura de DNI bajo demanda.
     *
     * @return Estado del lector tras el intento; [NfcAvailability.READY] solo
     * si ReaderMode quedó habilitado.
     */
    fun enableNfcReaderModeForDniRead(): NfcAvailability

    /** Desactiva ReaderMode tras completar/cancelar la lectura. */
    fun disableNfcReaderModeForDniRead()
}
