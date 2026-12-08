package com.oscar.sincarnet

import com.oscar.sincarnet.presentation.R

import android.app.TimePickerDialog
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.ImageBitmap
import com.oscar.sincarnet.data.qr.TraspasoQrCodec
import com.oscar.sincarnet.data.qr.TraspasoQrImage
import com.oscar.sincarnet.data.qr.TraspasoQrPayload
import com.oscar.sincarnet.data.repository.AtestadoInicioStorage
import com.oscar.sincarnet.data.repository.JuzgadoAtestadoStorage
import com.oscar.sincarnet.data.repository.OcurrenciaDelitStorage
import com.oscar.sincarnet.data.repository.TraspasoDiligenciasStorage
import com.oscar.sincarnet.data.repository.TraspasoQrStorage
import com.oscar.sincarnet.data.toStorage
import com.oscar.sincarnet.domain.model.TraspasoDiligenciasData
import com.oscar.sincarnet.ui.theme.SinCarnetTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TRASPASO_FECHA_FORMATO: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")

/**
 * Formulario de la «Diligencia de entrega y de delegación de gestiones
 * tramitador» (sustituye al impreso en papel).
 *
 * Lo usan dos roles:
 *
 *  - **Transmisor**: rellena número de atestado, fecha y hora (con los
 *    selectores de calendario y reloj) y la unidad tomada de Datos actuantes,
 *    y pulsa «Generar QR». El QR lleva esos datos y las firmas del instructor
 *    y del secretario; si falta alguna, el botón queda desactivado.
 *  - **Receptor**: pulsa «Escanear QR», recibe los datos anteriores y sólo
 *    entonces puede cumplimentar el resto y generar el PDF.
 *
 * @param modifier Modificador raíz
 * @param onBackClick Vuelve al hub de documentos complementarios
 * @param onGenerateClick Guarda el formulario y genera/abre el PDF
 * @param firmaInstructor Firma del instructor (para el QR); del transmisor
 * @param firmaSecretario Firma del secretario (para el QR); del transmisor
 * @param instructorTip TIP del instructor, viaja en el QR
 * @param secretaryTip TIP del secretario, viaja en el QR
 * @param unidadActuantes Unidad capturada en Datos actuantes
 * @param firmaTramitadorSesion Firma del instructor/tramitador capturada en
 *   esta sesión; si es null se carga la persistida en disco
 * @param onFirmaTramitadorClick Abre la pantalla de captura de firma
 */
@Composable
fun TraspasoDiligenciasScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onGenerateClick: () -> Unit = {},
    firmaInstructor: ImageBitmap? = null,
    firmaSecretario: ImageBitmap? = null,
    instructorTip: String = "",
    secretaryTip: String = "",
    unidadActuantes: String = "",
    firmaTramitadorSesion: ImageBitmap? = null,
    onFirmaTramitadorClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val isInPreview = LocalInspectionMode.current
    val storage = if (isInPreview) {
        null
    } else {
        TraspasoDiligenciasStorage(context.toStorage("traspaso_diligencias_storage"))
    }

    // Prellenado de partida: fecha de hoy, localidad de la ocurrencia y
    // número de atestado (campo «Número de diligencias» de Datos Juzgado).
    val base = remember {
        val hoy = LocalDate.now()
        val ocurrencia = if (isInPreview) {
            null
        } else {
            OcurrenciaDelitStorage(context.toStorage("ocurrencia_delit_storage")).loadCurrent()
        }
        val juzgado = if (isInPreview) {
            null
        } else {
            JuzgadoAtestadoStorage(context.toStorage("juzgado_atestado_storage")).loadCurrent()
        }
        TraspasoDiligenciasData(
            atestadoNumero = juzgado?.numeroDiligencias ?: "",
            entregaFecha = hoy.format(TRASPASO_FECHA_FORMATO),
            entregaHora = horaActual(),
            cierreLugar = ocurrencia?.localidad ?: "",
            cierreFecha = hoy.format(TRASPASO_FECHA_FORMATO)
        )
    }

    val initialData = remember {
        val saved = storage?.loadCurrent() ?: TraspasoDiligenciasData()
        // Relleno antiguo: si el número guardado era el de boletín de
        // denuncia, se sustituye por el de atestado de Datos Juzgado.
        val boletin = if (isInPreview) {
            null
        } else {
            AtestadoInicioStorage(context.toStorage("atestado_inicio_storage"))
                .loadCurrent()?.numeroBoletin
        }
        val atestadoGuardado = if (boletin != null && saved.atestadoNumero == boletin) {
            ""
        } else {
            saved.atestadoNumero
        }
        saved.copy(
            atestadoNumero = atestadoGuardado.ifBlank { base.atestadoNumero },
            entregaFecha = saved.entregaFecha.ifBlank { base.entregaFecha },
            entregaHora = saved.entregaHora.ifBlank { base.entregaHora },
            cierreLugar = saved.cierreLugar.ifBlank { base.cierreLugar },
            cierreFecha = saved.cierreFecha.ifBlank { base.cierreFecha }
        )
    }

    var data by remember { mutableStateOf(initialData) }

    // Unidad: mientras no se lee el QR es la de Datos actuantes; después, la
    // que ha traído el transmisor.
    val unidad = if (data.qrLeido) data.unidad else unidadActuantes

    // Persiste cada cambio para que no se pierda al salir de la pantalla.
    LaunchedEffect(data, unidad) { storage?.saveCurrent(data.copy(unidad = unidad)) }

    // ── Firma del instructor/tramitador ────────────────────────────────
    // De la sesión (capturada ahora) o, al reabrir la app, de disco: se
    // guarda como PNG para que persista entre sesiones.
    var firmaTramitador by remember {
        mutableStateOf(
            firmaTramitadorSesion ?: runCatching {
                if (isInPreview) null
                else TraspasoQrStorage(context).cargarFirmaTramitador()?.asImageBitmap()
            }.getOrNull()
        )
    }
    LaunchedEffect(firmaTramitadorSesion) {
        if (firmaTramitadorSesion != null) firmaTramitador = firmaTramitadorSesion
    }

    // ── Ventanas del QR ───────────────────────────────────────────────
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showScanner by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var avisoEsError by remember { mutableStateOf(true) }

    // ── Selectores de fecha ───────────────────────────────────────────
    var showEntregaDatePicker by remember { mutableStateOf(false) }
    var showCierreDatePicker by remember { mutableStateOf(false) }

    // ── Textos resueltos una sola vez (para usarlos en los callbacks) ─
    val avisoGrande = stringResource(R.string.traspaso_qr_demasiado_grande)
    val avisoInvalido = stringResource(R.string.traspaso_qr_invalido)
    val avisoLeido = stringResource(R.string.traspaso_qr_leido_ok)
    val avisoGuardadoError = stringResource(R.string.traspaso_qr_leido_error)
    val transmisorBloqueado = stringResource(R.string.traspaso_escanea_para_continuar)

    val faltan = mutableListOf<String>()
    if (data.atestadoNumero.isBlank()) {
        faltan += stringResource(R.string.traspaso_qr_falta_atestado)
    }
    if (unidad.isBlank()) {
        faltan += stringResource(R.string.traspaso_qr_falta_unidad)
    }
    if (firmaInstructor == null) {
        faltan += stringResource(R.string.traspaso_qr_falta_firma_instructor)
    }
    if (firmaSecretario == null) {
        faltan += stringResource(R.string.traspaso_qr_falta_firma_secretario)
    }
    val generarQrHabilitado = !data.qrLeido && faltan.isEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.traspaso_title),
                    style = MaterialTheme.typography.titleMedium
                )

                // ═══════════════════════════════════════════════════════
                // DATOS DEL TRANSMISOR
                // ═══════════════════════════════════════════════════════
                SectionTitle(text = stringResource(R.string.traspaso_transmisor_title))

                val transmisorHabilitado = !data.qrLeido

                OutlinedTextField(
                    value = data.atestadoNumero,
                    onValueChange = {
                        data = data.copy(atestadoNumero = it)
                        aviso = null
                    },
                    enabled = transmisorHabilitado,
                    label = { Text(stringResource(R.string.traspaso_atestado_numero)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                CampoFecha(
                    valor = data.entregaFecha,
                    etiqueta = stringResource(R.string.traspaso_fecha),
                    enabled = transmisorHabilitado,
                    onAbrirSelector = { showEntregaDatePicker = true }
                )
                CampoHora(
                    valor = data.entregaHora,
                    etiqueta = stringResource(R.string.traspaso_hora),
                    enabled = transmisorHabilitado,
                    onAbrirSelector = { hora ->
                        data = data.copy(entregaHora = hora)
                        aviso = null
                    }
                )

                OutlinedTextField(
                    value = unidad,
                    onValueChange = {},
                    enabled = false,
                    label = { Text(stringResource(R.string.traspaso_unidad)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val payload = TraspasoQrImage.construirPayload(
                                atestadoNumero = data.atestadoNumero.trim(),
                                entregaFecha = data.entregaFecha,
                                entregaHora = data.entregaHora,
                                unidad = unidad,
                                instructorTip = instructorTip,
                                secretaryTip = secretaryTip,
                                firmaInstructor = firmaInstructor?.asAndroidBitmap(),
                                firmaSecretario = firmaSecretario?.asAndroidBitmap()
                            )
                            val contenido = payload?.let { TraspasoQrCodec.codificar(it) }
                            val bitmap = contenido?.let { TraspasoQrImage.generarQrBitmap(it) }
                            if (bitmap == null) {
                                avisoEsError = true
                                aviso = avisoGrande
                            } else {
                                avisoEsError = false
                                aviso = null
                                qrBitmap = bitmap
                            }
                        },
                        enabled = generarQrHabilitado,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.traspaso_generar_qr))
                    }
                    OutlinedButton(
                        onClick = {
                            aviso = null
                            showScanner = true
                        },
                        enabled = !data.qrLeido,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.traspaso_escanear_qr))
                    }
                }

                if (!data.qrLeido && faltan.isNotEmpty()) {
                    Text(
                        text = faltan.joinToString(" "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                aviso?.let { mensaje ->
                    Text(
                        text = mensaje,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (avisoEsError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            Color(0xFF2E7D32)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // ═══════════════════════════════════════════════════════
                // DATOS DEL RECEPTOR
                // ═══════════════════════════════════════════════════════
                SectionTitle(text = stringResource(R.string.traspaso_receptor_title))

                if (!data.qrLeido) {
                    Text(
                        text = transmisorBloqueado,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                val receptorHabilitado = data.qrLeido

                OutlinedTextField(
                    value = data.folioNumero,
                    onValueChange = { data = data.copy(folioNumero = it) },
                    enabled = receptorHabilitado,
                    label = { Text(stringResource(R.string.traspaso_folio_numero)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = data.numeroFolios,
                    onValueChange = { data = data.copy(numeroFolios = it) },
                    enabled = receptorHabilitado,
                    label = { Text(stringResource(R.string.traspaso_folios)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // ── Anexos ─────────────────────────────────────────────
                Spacer(modifier = Modifier.height(4.dp))
                SectionTitle(text = stringResource(R.string.traspaso_anexos))
                CheckRow(
                    label = stringResource(R.string.traspaso_anexo_companias),
                    checked = data.anexoCitacionesCompaniasSeguro,
                    enabled = receptorHabilitado,
                    onCheckedChange = { data = data.copy(anexoCitacionesCompaniasSeguro = it) }
                )
                CheckRow(
                    label = stringResource(R.string.traspaso_anexo_titulares_vehiculos),
                    checked = data.anexoCitacionesTitularesVehiculos,
                    enabled = receptorHabilitado,
                    onCheckedChange = { data = data.copy(anexoCitacionesTitularesVehiculos = it) }
                )
                CheckRow(
                    label = stringResource(R.string.traspaso_anexo_titulares_vias),
                    checked = data.anexoCitacionesTitularesVias,
                    enabled = receptorHabilitado,
                    onCheckedChange = { data = data.copy(anexoCitacionesTitularesVias = it) }
                )
                CheckRow(
                    label = stringResource(R.string.traspaso_anexo_antecedentes_gc),
                    checked = data.anexoAntecedentesGuardiaCivil,
                    enabled = receptorHabilitado,
                    onCheckedChange = { data = data.copy(anexoAntecedentesGuardiaCivil = it) }
                )
                CheckRow(
                    label = stringResource(R.string.traspaso_anexo_antecedentes_jpt),
                    checked = data.anexoAntecedentesJpt,
                    enabled = receptorHabilitado,
                    onCheckedChange = { data = data.copy(anexoAntecedentesJpt = it) }
                )
                OutlinedTextField(
                    value = data.anexoExtra1,
                    onValueChange = { data = data.copy(anexoExtra1 = it) },
                    enabled = receptorHabilitado,
                    label = { Text(stringResource(R.string.traspaso_anexo_libre)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = data.anexoExtra2,
                    onValueChange = { data = data.copy(anexoExtra2 = it) },
                    enabled = receptorHabilitado,
                    label = { Text(stringResource(R.string.traspaso_anexo_libre)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                // ── Entrega al Juzgado ─────────────────────────────────
                Spacer(modifier = Modifier.height(4.dp))
                SectionTitle(text = stringResource(R.string.traspaso_entrega_juzgado))
                CheckRow(
                    label = stringResource(R.string.traspaso_medio_sede),
                    checked = data.entregaSedeJudicial,
                    enabled = receptorHabilitado,
                    onCheckedChange = { data = data.copy(entregaSedeJudicial = it) }
                )
                CheckRow(
                    label = stringResource(R.string.traspaso_medio_correo),
                    checked = data.entregaCorreoElectronico,
                    enabled = receptorHabilitado,
                    onCheckedChange = { data = data.copy(entregaCorreoElectronico = it) }
                )
                CheckRow(
                    label = stringResource(R.string.traspaso_medio_lexnet),
                    checked = data.entregaLexnet,
                    enabled = receptorHabilitado,
                    onCheckedChange = { data = data.copy(entregaLexnet = it) }
                )

                // ── Fiscal ─────────────────────────────────────────────
                Spacer(modifier = Modifier.height(4.dp))
                SectionTitle(text = stringResource(R.string.traspaso_fiscal))
                OutlinedTextField(
                    value = data.fiscalProvincia,
                    onValueChange = { data = data.copy(fiscalProvincia = it) },
                    enabled = receptorHabilitado,
                    label = { Text(stringResource(R.string.traspaso_fiscal_provincia)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                CheckRow(
                    label = stringResource(R.string.traspaso_medio_sede),
                    checked = data.fiscalSedeJudicial,
                    enabled = receptorHabilitado,
                    onCheckedChange = { data = data.copy(fiscalSedeJudicial = it) }
                )
                CheckRow(
                    label = stringResource(R.string.traspaso_medio_correo),
                    checked = data.fiscalCorreoElectronico,
                    enabled = receptorHabilitado,
                    onCheckedChange = { data = data.copy(fiscalCorreoElectronico = it) }
                )
                CheckRow(
                    label = stringResource(R.string.traspaso_medio_lexnet),
                    checked = data.fiscalLexnet,
                    enabled = receptorHabilitado,
                    onCheckedChange = { data = data.copy(fiscalLexnet = it) }
                )

                // ── Cierre ─────────────────────────────────────────────
                Spacer(modifier = Modifier.height(4.dp))
                SectionTitle(text = stringResource(R.string.traspaso_cierre))
                OutlinedTextField(
                    value = data.cierreLugar,
                    onValueChange = { data = data.copy(cierreLugar = it) },
                    enabled = receptorHabilitado,
                    label = { Text(stringResource(R.string.traspaso_cierre_lugar)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                CampoFecha(
                    valor = data.cierreFecha,
                    etiqueta = stringResource(R.string.traspaso_fecha),
                    enabled = receptorHabilitado,
                    onAbrirSelector = { showCierreDatePicker = true }
                )
                CampoHora(
                    valor = data.cierreHora,
                    etiqueta = stringResource(R.string.traspaso_hora),
                    enabled = receptorHabilitado,
                    onAbrirSelector = { hora ->
                        data = data.copy(cierreHora = hora)
                    }
                )

                // ── Firma del instructor/tramitador ─────────────────────
                // Se captura en este dispositivo tras leer el QR y se pinta
                // al final del PDF, centrada.
                Spacer(modifier = Modifier.height(4.dp))
                SectionTitle(text = stringResource(R.string.traspaso_firma_tramitador_titulo))
                OutlinedButton(
                    onClick = onFirmaTramitadorClick,
                    enabled = receptorHabilitado,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.traspaso_capturar_firma))
                }
                firmaTramitador?.let { firma ->
                    Image(
                        bitmap = firma,
                        contentDescription = stringResource(R.string.traspaso_firma_tramitador_titulo),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp),
                        contentScale = ContentScale.Fit
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        storage?.saveCurrent(data.copy(unidad = unidad))
                        onGenerateClick()
                    },
                    enabled = data.qrLeido,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2E7D32),
                        contentColor = Color.White
                    )
                ) {
                    Text(stringResource(R.string.traspaso_generate))
                }

                // Reinicio: si no, el bloque del transmisor quedaría bloqueado
                // para siempre en este dispositivo.
                if (data.qrLeido) {
                    TextButton(
                        onClick = {
                            TraspasoQrStorage(context).borrarFirmas()
                            firmaTramitador = null
                            data = base
                            aviso = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.traspaso_nuevo))
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BackIconButton(onClick = onBackClick)
        }
    }

    /**
     * Transfiere al receptor los datos leídos en el QR: bloque transmisor,
     * firmas guardadas en el interno y `qrLeido` para desbloquear el resto.
     */
    val aplicarPayload: (TraspasoQrPayload) -> Unit = { payload ->
        showScanner = false
        // Se copian a locales: viene de otro módulo y no permite smart cast.
        val firmaInstructorRecibida = payload.firmaInstructor
        val firmaSecretariaRecibida = payload.firmaSecretario
        if (firmaInstructorRecibida == null || firmaSecretariaRecibida == null) {
            avisoEsError = true
            aviso = avisoInvalido
        } else {
            val guardadas = runCatching {
                TraspasoQrStorage(context).guardarFirmas(
                    instructor = TraspasoQrImage.rasterAImagen(firmaInstructorRecibida),
                    secretario = TraspasoQrImage.rasterAImagen(firmaSecretariaRecibida)
                )
            }.getOrDefault(false)
            if (!guardadas) {
                avisoEsError = true
                aviso = avisoGuardadoError
            } else {
                data = data.copy(
                    atestadoNumero = payload.atestadoNumero,
                    entregaFecha = payload.entregaFecha,
                    entregaHora = payload.entregaHora,
                    unidad = payload.unidad,
                    fuerza1Tip = payload.instructorTip,
                    fuerza2Tip = payload.secretaryTip,
                    qrLeido = true
                )
                avisoEsError = false
                aviso = avisoLeido
            }
        }
    }

    // ── QR generado: se muestra a pantalla completa ────────────────────
    qrBitmap?.let { bitmap ->
        TraspasoQrShowDialog(
            qrBitmap = bitmap,
            onDismiss = { qrBitmap = null }
        )
    }

    // ── Escáner ────────────────────────────────────────────────────────
    if (showScanner) {
        TraspasoQrScannerDialog(
            onDismiss = { showScanner = false },
            onPayloadReceived = aplicarPayload
        )
    }

    // ── Selector de fecha de entrega ───────────────────────────────────
    if (showEntregaDatePicker) {
        SelectorFecha(
            valorInicial = data.entregaFecha,
            onConfirmar = { fecha ->
                data = data.copy(entregaFecha = fecha)
                aviso = null
            },
            onCerrar = { showEntregaDatePicker = false }
        )
    }

    // ── Selector de fecha de cierre ────────────────────────────────────
    if (showCierreDatePicker) {
        SelectorFecha(
            valorInicial = data.cierreFecha,
            onConfirmar = { fecha -> data = data.copy(cierreFecha = fecha) },
            onCerrar = { showCierreDatePicker = false }
        )
    }

}

/**
 * Campo de solo lectura con el icono de calendario para elegir la fecha,
 * igual que en el resto de pantallas.
 *
 * @param valor Fecha en formato dd-MM-yyyy
 * @param etiqueta Etiqueta del campo
 * @param enabled false lo desactiva (bloque del receptor sin escanear)
 * @param onAbrirSelector Abre el selector de fecha
 */
@Composable
private fun CampoFecha(
    valor: String,
    etiqueta: String,
    enabled: Boolean,
    onAbrirSelector: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        OutlinedTextField(
            value = valor,
            onValueChange = {},
            modifier = Modifier.weight(1f),
            enabled = enabled,
            readOnly = true,
            singleLine = true,
            label = { Text(etiqueta) }
        )
        IconButton(
            onClick = onAbrirSelector,
            enabled = enabled,
            modifier = Modifier
                .size(48.dp)
                .padding(top = 8.dp)
                .align(Alignment.Top)
        ) {
            Icon(
                imageVector = CalendarMonthIcon,
                contentDescription = etiqueta,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Campo de solo lectura con el icono de reloj para elegir la hora.
 *
 * @param valor Hora en formato HH:mm
 * @param etiqueta Etiqueta del campo
 * @param enabled false lo desactiva (bloque del receptor sin escanear)
 * @param onAbrirSelector Devuelve la hora elegida (HH:mm)
 */
@Composable
private fun CampoHora(
    valor: String,
    etiqueta: String,
    enabled: Boolean,
    onAbrirSelector: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        OutlinedTextField(
            value = valor,
            onValueChange = {},
            modifier = Modifier.weight(1f),
            enabled = enabled,
            readOnly = true,
            singleLine = true,
            label = { Text(etiqueta) },
            placeholder = { Text("HH:mm") }
        )
        IconButton(
            onClick = {
                val horaInicial = valor.split(":").getOrNull(0)?.toIntOrNull() ?: 0
                val minutoInicial = valor.split(":").getOrNull(1)?.toIntOrNull() ?: 0
                TimePickerDialog(
                    context,
                    { _, hora, minuto ->
                        onAbrirSelector(
                            String.format(Locale.getDefault(), "%02d:%02d", hora, minuto)
                        )
                    },
                    horaInicial,
                    minutoInicial,
                    true
                ).show()
            },
            enabled = enabled,
            modifier = Modifier
                .size(48.dp)
                .padding(top = 8.dp)
                .align(Alignment.Top)
        ) {
            Icon(
                imageVector = ScheduleIcon,
                contentDescription = etiqueta,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Selector de fecha con el diálogo de Material (mismo uso que en el resto
 * de pantallas).
 *
 * @param valorInicial Fecha actual en dd-MM-yyyy
 * @param onConfirmar Devuelve la fecha elegida en dd-MM-yyyy
 * @param onCerrar Cierra el selector
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorFecha(
    valorInicial: String,
    onConfirmar: (String) -> Unit,
    onCerrar: () -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = valorInicial.toFechaMillisOrNull()
    )
    DatePickerDialog(
        onDismissRequest = onCerrar,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis
                        ?.toFechaTexto()
                        ?.let { onConfirmar(it) }
                    onCerrar()
                }
            ) {
                Text(stringResource(R.string.person_data_birth_date_select_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text(stringResource(R.string.no_option))
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

/**
 * Fila de casilla de verificación con su etiqueta.
 *
 * @param label Texto de la opción
 * @param checked Estado de la casilla
 * @param enabled false la desactiva
 * @param onCheckedChange Cambio de estado
 */
@Composable
private fun CheckRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            }
        )
    }
}

/** Hora actual en formato HH:mm. */
private fun horaActual(): String =
    String.format(Locale.getDefault(), "%02d:%02d", java.time.LocalTime.now().hour, java.time.LocalTime.now().minute)

/** Convierte un `dd-MM-yyyy` a milisegundos para el selector de Material. */
private fun String.toFechaMillisOrNull(): Long? = runCatching {
    LocalDate.parse(this, TRASPASO_FECHA_FORMATO)
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
}.getOrNull()

/** Convierte los milisegundos del selector de Material a `dd-MM-yyyy`. */
private fun Long.toFechaTexto(): String =
    Instant.ofEpochMilli(this)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(TRASPASO_FECHA_FORMATO)

@Preview(showBackground = true)
@Composable
private fun TraspasoDiligenciasScreenPreview() {
    SinCarnetTheme {
        TraspasoDiligenciasScreen()
    }
}
