package com.oscar.sincarnet.data.repository

import com.oscar.sincarnet.data.PlatformStorage
import com.oscar.sincarnet.domain.model.TraspasoDiligenciasData

/**
 * Persistencia del formulario de «Traspaso de Diligencias».
 *
 * Guarda el último relleno del usuario para que al volver a la pantalla
 * aparezca todo como se dejó, incluido si el receptor ya leyó el QR
 * ([TraspasoDiligenciasData.qrLeido]).
 */
class TraspasoDiligenciasStorage(private val storage: PlatformStorage) {

    fun loadCurrent(): TraspasoDiligenciasData = TraspasoDiligenciasData(
        atestadoNumero = storage.getString(KEY_ATESTADO_NUMERO, ""),
        entregaFecha = storage.getString(KEY_ENTREGA_FECHA, ""),
        entregaHora = storage.getString(KEY_ENTREGA_HORA, ""),
        unidad = storage.getString(KEY_UNIDAD, ""),
        qrLeido = storage.getBoolean(KEY_QR_LEIDO, false),
        fuerza1Tip = storage.getString(KEY_FUERZA1_TIP, ""),
        fuerza2Tip = storage.getString(KEY_FUERZA2_TIP, ""),
        folioNumero = storage.getString(KEY_FOLIO_NUMERO, ""),
        numeroFolios = storage.getString(KEY_NUMERO_FOLIOS, ""),
        anexoCitacionesCompaniasSeguro = storage.getBoolean(KEY_ANEXO_COMPANIAS, false),
        anexoCitacionesTitularesVehiculos = storage.getBoolean(KEY_ANEXO_TITULARES_VEHICULOS, false),
        anexoCitacionesTitularesVias = storage.getBoolean(KEY_ANEXO_TITULARES_VIAS, false),
        anexoAntecedentesGuardiaCivil = storage.getBoolean(KEY_ANEXO_ANTERECEDENTES_GC, false),
        anexoAntecedentesJpt = storage.getBoolean(KEY_ANEXO_ANTERECEDENTES_JPT, false),
        anexoExtra1 = storage.getString(KEY_ANEXO_EXTRA_1, ""),
        anexoExtra2 = storage.getString(KEY_ANEXO_EXTRA_2, ""),
        entregaSedeJudicial = storage.getBoolean(KEY_ENTREGA_SEDE, false),
        entregaCorreoElectronico = storage.getBoolean(KEY_ENTREGA_CORREO, false),
        entregaLexnet = storage.getBoolean(KEY_ENTREGA_LEXNET, false),
        fiscalProvincia = storage.getString(KEY_FISCAL_PROVINCIA, ""),
        fiscalSedeJudicial = storage.getBoolean(KEY_FISCAL_SEDE, false),
        fiscalCorreoElectronico = storage.getBoolean(KEY_FISCAL_CORREO, false),
        fiscalLexnet = storage.getBoolean(KEY_FISCAL_LEXNET, false),
        cierreLugar = storage.getString(KEY_CIERRE_LUGAR, ""),
        cierreFecha = storage.getString(KEY_CIERRE_FECHA, ""),
        cierreHora = storage.getString(KEY_CIERRE_HORA, "")
    )

    fun saveCurrent(data: TraspasoDiligenciasData) {
        storage.putString(KEY_ATESTADO_NUMERO, data.atestadoNumero)
        storage.putString(KEY_ENTREGA_FECHA, data.entregaFecha)
        storage.putString(KEY_ENTREGA_HORA, data.entregaHora)
        storage.putString(KEY_UNIDAD, data.unidad)
        storage.putBoolean(KEY_QR_LEIDO, data.qrLeido)
        storage.putString(KEY_FUERZA1_TIP, data.fuerza1Tip)
        storage.putString(KEY_FUERZA2_TIP, data.fuerza2Tip)
        storage.putString(KEY_FOLIO_NUMERO, data.folioNumero)
        storage.putString(KEY_NUMERO_FOLIOS, data.numeroFolios)
        storage.putBoolean(KEY_ANEXO_COMPANIAS, data.anexoCitacionesCompaniasSeguro)
        storage.putBoolean(KEY_ANEXO_TITULARES_VEHICULOS, data.anexoCitacionesTitularesVehiculos)
        storage.putBoolean(KEY_ANEXO_TITULARES_VIAS, data.anexoCitacionesTitularesVias)
        storage.putBoolean(KEY_ANEXO_ANTERECEDENTES_GC, data.anexoAntecedentesGuardiaCivil)
        storage.putBoolean(KEY_ANEXO_ANTERECEDENTES_JPT, data.anexoAntecedentesJpt)
        storage.putString(KEY_ANEXO_EXTRA_1, data.anexoExtra1)
        storage.putString(KEY_ANEXO_EXTRA_2, data.anexoExtra2)
        storage.putBoolean(KEY_ENTREGA_SEDE, data.entregaSedeJudicial)
        storage.putBoolean(KEY_ENTREGA_CORREO, data.entregaCorreoElectronico)
        storage.putBoolean(KEY_ENTREGA_LEXNET, data.entregaLexnet)
        storage.putString(KEY_FISCAL_PROVINCIA, data.fiscalProvincia)
        storage.putBoolean(KEY_FISCAL_SEDE, data.fiscalSedeJudicial)
        storage.putBoolean(KEY_FISCAL_CORREO, data.fiscalCorreoElectronico)
        storage.putBoolean(KEY_FISCAL_LEXNET, data.fiscalLexnet)
        storage.putString(KEY_CIERRE_LUGAR, data.cierreLugar)
        storage.putString(KEY_CIERRE_FECHA, data.cierreFecha)
        storage.putString(KEY_CIERRE_HORA, data.cierreHora)
    }

    fun clearCurrent() {
        ALL_KEYS.forEach { storage.remove(it) }
    }

    companion object {
        private const val KEY_ATESTADO_NUMERO = "traspaso_atestado_numero"
        private const val KEY_ENTREGA_FECHA = "traspaso_entrega_fecha"
        private const val KEY_ENTREGA_HORA = "traspaso_entrega_hora"
        private const val KEY_UNIDAD = "traspaso_unidad"
        private const val KEY_QR_LEIDO = "traspaso_qr_leido"
        private const val KEY_FUERZA1_TIP = "traspaso_fuerza1_tip"
        private const val KEY_FUERZA2_TIP = "traspaso_fuerza2_tip"
        private const val KEY_FOLIO_NUMERO = "traspaso_folio_numero"
        private const val KEY_NUMERO_FOLIOS = "traspaso_numero_folios"
        private const val KEY_ANEXO_COMPANIAS = "traspaso_anexo_companias"
        private const val KEY_ANEXO_TITULARES_VEHICULOS = "traspaso_anexo_titulares_vehiculos"
        private const val KEY_ANEXO_TITULARES_VIAS = "traspaso_anexo_titulares_vias"
        private const val KEY_ANEXO_ANTERECEDENTES_GC = "traspaso_anexo_antecedentes_gc"
        private const val KEY_ANEXO_ANTERECEDENTES_JPT = "traspaso_anexo_antecedentes_jpt"
        private const val KEY_ANEXO_EXTRA_1 = "traspaso_anexo_extra_1"
        private const val KEY_ANEXO_EXTRA_2 = "traspaso_anexo_extra_2"
        private const val KEY_ENTREGA_SEDE = "traspaso_entrega_sede"
        private const val KEY_ENTREGA_CORREO = "traspaso_entrega_correo"
        private const val KEY_ENTREGA_LEXNET = "traspaso_entrega_lexnet"
        private const val KEY_FISCAL_PROVINCIA = "traspaso_fiscal_provincia"
        private const val KEY_FISCAL_SEDE = "traspaso_fiscal_sede"
        private const val KEY_FISCAL_CORREO = "traspaso_fiscal_correo"
        private const val KEY_FISCAL_LEXNET = "traspaso_fiscal_lexnet"
        private const val KEY_CIERRE_LUGAR = "traspaso_cierre_lugar"
        private const val KEY_CIERRE_FECHA = "traspaso_cierre_fecha"
        private const val KEY_CIERRE_HORA = "traspaso_cierre_hora"

        /** Claves antiguas que se limpian por si quedaron de versiones previas. */
        private val LEGACY_KEYS = listOf(
            "traspaso_entrega_dia", "traspaso_entrega_mes", "traspaso_entrega_anio",
            "traspaso_dependencia_destacamento", "traspaso_dependencia_localidad",
            "traspaso_cierre_dia", "traspaso_cierre_mes", "traspaso_cierre_anio"
        )

        private val ALL_KEYS = listOf(
            KEY_ATESTADO_NUMERO, KEY_ENTREGA_FECHA, KEY_ENTREGA_HORA, KEY_UNIDAD,
            KEY_QR_LEIDO, KEY_FUERZA1_TIP, KEY_FUERZA2_TIP,
            KEY_FOLIO_NUMERO, KEY_NUMERO_FOLIOS,
            KEY_ANEXO_COMPANIAS, KEY_ANEXO_TITULARES_VEHICULOS, KEY_ANEXO_TITULARES_VIAS,
            KEY_ANEXO_ANTERECEDENTES_GC, KEY_ANEXO_ANTERECEDENTES_JPT,
            KEY_ANEXO_EXTRA_1, KEY_ANEXO_EXTRA_2,
            KEY_ENTREGA_SEDE, KEY_ENTREGA_CORREO, KEY_ENTREGA_LEXNET,
            KEY_FISCAL_PROVINCIA, KEY_FISCAL_SEDE, KEY_FISCAL_CORREO, KEY_FISCAL_LEXNET,
            KEY_CIERRE_LUGAR, KEY_CIERRE_FECHA, KEY_CIERRE_HORA
        ) + LEGACY_KEYS
    }
}
