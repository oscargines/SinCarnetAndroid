package com.oscar.sincarnet.data.datasource.nfc

/**
 * Motivo de fallo de una lectura NFC, independiente de la plataforma.
 *
 * Permite que la capa de presentación muestre un mensaje localizado sin
 * exponer al usuario el texto crudo de excepciones (por ejemplo,
 * `SecurityException: Permission Denial: Tag is out of date`).
 */
enum class NfcReadFailure {
    /** La tarjeta ha rechazado la operación (CAN incorrecto o documento bloqueado). */
    CARD_REJECTED,

    /** Fallo de seguridad durante el establecimiento de PACE. */
    PACE_SECURITY,

    /** Se perdió la conexión física con el documento. */
    TAG_LOST,

    /** El objeto [android.nfc.Tag] quedó obsoleto al redescubrirse la etiqueta. */
    TAG_OUT_OF_DATE,

    /** Faltan clases de runtime de jMulticard/BouncyCastle. */
    MISSING_LIBRARY,

    /** El documento no expone IsoDep (no es un DNIe/TIE compatible). */
    ISO_DEP_UNAVAILABLE,

    /** La conexión se estableció pero no se pudo obtener el grupo DG1. */
    DOCUMENT_DATA_UNAVAILABLE,

    /** Cualquier otro fallo no clasificado. */
    UNKNOWN
}

/**
 * Excepción de lectura NFC con un [failure] tipado.
 *
 * @param failure Motivo clasificado del fallo
 * @param cause Excepción original (solo para logs)
 */
class NfcReadException(
    val failure: NfcReadFailure,
    cause: Throwable? = null
) : Exception(cause)