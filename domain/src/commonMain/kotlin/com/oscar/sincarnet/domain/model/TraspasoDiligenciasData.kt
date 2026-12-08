package com.oscar.sincarnet.domain.model

/**
 * Datos de la «Diligencia de entrega y de delegación de gestiones
 * tramitador».
 *
 * El formulario lo cumplimentan dos roles:
 *
 *  - **Transmisor**: número de atestado, fecha y hora de entrega y unidad
 *    (tomada de Datos actuantes). Con esto y las firmas del instructor y del
 *    secretario genera el QR.
 *  - **Receptor**: al escanear el QR recibe los datos anteriores y cumimenta
 *    el resto (folio, folios, anexos, entrega al Juzgado, remisión al Fiscal
 *    y cierre). Sólo después de leer el QR puede generar el PDF.
 *
 * La unidad sustituye al antiguo bloque de dependencias (Destacamento/EIS y
 * localidad): en el PDF se redacta «personados en dependencias de [unidad]».
 *
 * Las firmas no forman parte de este modelo: viajan en el QR y se guardan
 * como PNG en el almacenamiento interno de la app. La firma del instructor/
 * tramitador se añadirá más adelante.
 *
 * @property atestadoNumero Número de atestado (p. ej. 2958/2026)
 * @property entregaFecha Fecha de entrega (dd-MM-yyyy)
 * @property entregaHora Hora de entrega (HH:mm)
 * @property unidad Unidad tomada de Datos actuantes (Destacamento o EIS)
 * @property qrLeido true cuando el receptor ya ha escaneado el QR
 * @property fuerza1Tip TIP de la fuerza actuante 1 (instructor)
 * @property fuerza2Tip TIP de la fuerza actuante 2 (secretario)
 * @property folioNumero Número de folio del documento
 * @property numeroFolios Nº de folios de las diligencias
 * @property anexoCitacionesCompaniasSeguro Anexo: citaciones a compañías de seguro
 * @property anexoCitacionesTitularesVehiculos Anexo: citaciones a titulares de vehículos
 * @property anexoCitacionesTitularesVias Anexo: citaciones a titulares de las vías
 * @property anexoAntecedentesGuardiaCivil Anexo: antecedentes policiales Guardia Civil
 * @property anexoAntecedentesJpt Anexo: antecedentes Jefatura Provincial de Tráfico
 * @property anexoExtra1 Primera línea libre de anexo
 * @property anexoExtra2 Segunda línea libre de anexo
 * @property entregaSedeJudicial Entrega al Juzgado: personación en sede judicial
 * @property entregaCorreoElectronico Entrega al Juzgado: correo electrónico
 * @property entregaLexnet Entrega al Juzgado: LEXNET
 * @property fiscalProvincia Provincia de la Audiencia Provincial del Fiscal
 * @property fiscalSedeJudicial Remisión al Fiscal: personación en sede judicial
 * @property fiscalCorreoElectronico Remisión al Fiscal: correo electrónico
 * @property fiscalLexnet Remisión al Fiscal: LEXNET
 * @property cierreLugar Lugar de extensión de la diligencia
 * @property cierreFecha Fecha del cierre (dd-MM-yyyy)
 * @property cierreHora Hora del cierre (HH:mm)
 */
data class TraspasoDiligenciasData(
    // ── Datos del transmisor ──────────────────────────────────────────
    val atestadoNumero: String = "",
    val entregaFecha: String = "",
    val entregaHora: String = "",
    val unidad: String = "",
    // ── Estado del traspaso ───────────────────────────────────────────
    val qrLeido: Boolean = false,
    val fuerza1Tip: String = "",
    val fuerza2Tip: String = "",
    // ── Datos del receptor ────────────────────────────────────────────
    val folioNumero: String = "",
    val numeroFolios: String = "",
    val anexoCitacionesCompaniasSeguro: Boolean = false,
    val anexoCitacionesTitularesVehiculos: Boolean = false,
    val anexoCitacionesTitularesVias: Boolean = false,
    val anexoAntecedentesGuardiaCivil: Boolean = false,
    val anexoAntecedentesJpt: Boolean = false,
    val anexoExtra1: String = "",
    val anexoExtra2: String = "",
    val entregaSedeJudicial: Boolean = false,
    val entregaCorreoElectronico: Boolean = false,
    val entregaLexnet: Boolean = false,
    val fiscalProvincia: String = "",
    val fiscalSedeJudicial: Boolean = false,
    val fiscalCorreoElectronico: Boolean = false,
    val fiscalLexnet: Boolean = false,
    val cierreLugar: String = "",
    val cierreFecha: String = "",
    val cierreHora: String = ""
)
