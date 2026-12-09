package com.oscar.sincarnet

import android.nfc.Tag
import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.oscar.sincarnet.data.datasource.nfc.NfcDniReader
import com.oscar.sincarnet.data.datasource.nfc.NfcReadException
import com.oscar.sincarnet.data.datasource.nfc.NfcReadFailure
import com.oscar.sincarnet.data.datasource.nfc.NfcTagRepository
import com.oscar.sincarnet.domain.model.NfcDniPersonData
import com.oscar.sincarnet.nfc.NfcAvailability
import com.oscar.sincarnet.presentation.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean

private const val NFC_LOG_TAG = "NfcReadingHelper"

/** Tiempo máximo de espera del documento (ms) antes de mostrar timeout. */
private const val NFC_WAIT_TIMEOUT_MS = 60_000L

/**
 * Error NFC representado por un recurso de cadenas.
 *
 * Nunca se muestra al usuario el texto crudo de una excepción (por ejemplo,
 * `SecurityException: Permission Denial: Tag is out of date`); solo recursos
 * localizados. El detalle completo va a logcat.
 *
 * @param messageRes Recurso de cadena localizado a mostrar
 */
data class NfcUiError(@param:StringRes val messageRes: Int)

class NfcReadingHelper(
    private val showCanDialogState: MutableState<Boolean>,
    private val canCodeState: MutableState<String>,
    private val canCodeErrorState: MutableState<String>,
    private val nfcReadErrorState: MutableState<NfcUiError?>,
    private val pendingNfcDataState: MutableState<NfcDniPersonData?>,
    private val showNfcScanDialogState: MutableState<Boolean>,
    private val isReadingNfcState: MutableState<Boolean>,
    private val waitingForNfcTagState: MutableState<Boolean>,
    private val pendingCanForNfcState: MutableState<String>,
    private val pendingAttemptIdState: MutableState<String>,
    private val nfcScanStartedAtMillisState: MutableState<Long>,
    private val scope: kotlinx.coroutines.CoroutineScope,
    private val canInvalidMessage: String,
    private val nfcDisabledMessage: String,
    private val nfcUnsupportedMessage: String,
    private val nfcEnableErrorMessage: String,
    private val onEnableNfcReader: () -> NfcAvailability,
    private val onDisableNfcReader: () -> Unit
) {
    val showCanDialog: Boolean by showCanDialogState
    val canCode: String by canCodeState
    val canCodeError: String by canCodeErrorState
    val nfcReadError: NfcUiError? by nfcReadErrorState
    val pendingNfcData: NfcDniPersonData? by pendingNfcDataState
    val showNfcScanDialog: Boolean by showNfcScanDialogState
    val isReadingNfc: Boolean by isReadingNfcState

    /** Evita lecturas NFC concurrentes (un solo intento a la vez). */
    private val readInProgress = AtomicBoolean(false)

    fun startCanDialog() {
        showCanDialogState.value = true
        canCodeState.value = ""
        canCodeErrorState.value = ""
    }

    fun confirmCan(code: String) {
        if (!Regex("^\\d{6}$").matches(code)) {
            canCodeErrorState.value = canInvalidMessage
            return
        }
        val attemptId = System.currentTimeMillis().toString()
        val tagDebug = NfcTagRepository.debugInfo()
        Log.i(NFC_LOG_TAG, "CAN válido. tagDebug: hasTag=${tagDebug.hasTag}, uid=${tagDebug.uid}, ageMs=${tagDebug.ageMs}")
        pendingCanForNfcState.value = code
        pendingAttemptIdState.value = attemptId
        nfcScanStartedAtMillisState.value = System.currentTimeMillis()
        // Descartar detecciones previas antes de habilitar ReaderMode.
        NfcTagRepository.clear()

        // Si el lector no puede activarse, se avisa en el propio diálogo CAN
        // y no se abre la espera (evita quedarse colgado sin tag).
        val availability = onEnableNfcReader()
        if (availability != NfcAvailability.READY) {
            canCodeErrorState.value = availability.toUserMessage()
            return
        }

        waitingForNfcTagState.value = true
        showCanDialogState.value = false
        showNfcScanDialogState.value = true
    }

    fun cancelScan() {
        waitingForNfcTagState.value = false
        showNfcScanDialogState.value = false
        pendingCanForNfcState.value = ""
        pendingAttemptIdState.value = ""
        nfcScanStartedAtMillisState.value = 0L
        showCanDialogState.value = false
        canCodeState.value = ""
        canCodeErrorState.value = ""
        NfcTagRepository.clear()
        onDisableNfcReader()
    }

    fun clearError() {
        nfcReadErrorState.value = null
    }

    /**
     * Reanuda la espera usando el mismo CAN, pero obliga a detectar el documento de nuevo.
     * Un Tag que ya produjo un error de conexión no debe reutilizarse.
     */
    fun retryScan() {
        val can = pendingCanForNfcState.value
        clearError()
        if (can.isBlank()) {
            startCanDialog()
            return
        }

        val attemptId = System.currentTimeMillis().toString()
        NfcTagRepository.clear()
        pendingAttemptIdState.value = attemptId
        nfcScanStartedAtMillisState.value = System.currentTimeMillis()

        val availability = onEnableNfcReader()
        if (availability != NfcAvailability.READY) {
            // Volver al diálogo CAN con el motivo del fallo.
            showNfcScanDialogState.value = false
            waitingForNfcTagState.value = false
            showCanDialogState.value = true
            canCodeErrorState.value = availability.toUserMessage()
            return
        }

        waitingForNfcTagState.value = true
        showCanDialogState.value = false
        showNfcScanDialogState.value = true
    }

    fun dismissDataDialog() {
        pendingNfcDataState.value = null
    }

    fun updateCanCode(code: String) {
        canCodeState.value = code
        canCodeErrorState.value = ""
    }

    fun startNfcRead(attemptId: String, can: String, tag: Tag) {
        if (!readInProgress.compareAndSet(false, true)) {
            Log.w(NFC_LOG_TAG, "[$attemptId] Lectura ya en curso; se ignora el tag detectado")
            return
        }
        val uid = tag.id?.joinToString(":") { "%02X".format(it) }
        Log.i(
            NFC_LOG_TAG,
            "[$attemptId] Inicio lectura con tag uid=${uid ?: "<null>"} techs=${tag.techList.joinToString()} " +
                "thread=${Thread.currentThread().name} capturedAt=${System.currentTimeMillis()}"
        )
        waitingForNfcTagState.value = false
        showNfcScanDialogState.value = false
        canCodeErrorState.value = ""
        isReadingNfcState.value = true
        scope.launch {
            Log.d(NFC_LOG_TAG, "[$attemptId] Invocando NfcDniReader.read(...) en IO")
            try {
                // ReaderMode debe permanecer activo mientras jMulticard abre IsoDep.
                val result = withContext(Dispatchers.IO) { NfcDniReader.read(can, tag) }
                result.onSuccess {
                    Log.i(NFC_LOG_TAG, "[$attemptId] Lectura NFC OK. nombre='${it.firstName.take(24)}' doc='${it.documentNumber.take(12)}'")
                    pendingNfcDataState.value = it
                }.onFailure { throwable ->
                    val rootCause = generateSequence(throwable) { it.cause }.last()
                    // El texto crudo solo a logcat; al usuario, recurso localizado.
                    Log.e(
                        NFC_LOG_TAG,
                        "[$attemptId] Lectura NFC fallida: type=${throwable.javaClass.name}, message=${throwable.message}, rootType=${rootCause.javaClass.name}, rootMessage=${rootCause.message}",
                        throwable
                    )
                    nfcReadErrorState.value = NfcUiError(throwable.toNfcMessageRes())
                }
            } finally {
                readInProgress.set(false)
                isReadingNfcState.value = false
                NfcTagRepository.clear()
                // La sesión de transporte ya terminó; ahora sí se puede cerrar ReaderMode.
                onDisableNfcReader()
            }
        }
    }

    private fun NfcAvailability.toUserMessage(): String = when (this) {
        NfcAvailability.DISABLED -> nfcDisabledMessage
        NfcAvailability.UNSUPPORTED -> nfcUnsupportedMessage
        NfcAvailability.ERROR -> nfcEnableErrorMessage
        NfcAvailability.READY -> ""
    }
}

/** Traduce una excepción de lectura a recurso de cadena localizado. */
private fun Throwable.toNfcMessageRes(): Int = when (this) {
    is NfcReadException -> when (failure) {
        NfcReadFailure.CARD_REJECTED -> R.string.nfc_read_error_card
        NfcReadFailure.PACE_SECURITY -> R.string.nfc_read_error_pace
        NfcReadFailure.TAG_LOST -> R.string.nfc_read_error_tag_lost
        NfcReadFailure.TAG_OUT_OF_DATE -> R.string.nfc_read_error_tag_out_of_date
        NfcReadFailure.MISSING_LIBRARY -> R.string.nfc_read_error_missing_library
        NfcReadFailure.ISO_DEP_UNAVAILABLE -> R.string.nfc_read_error_iso_dep
        NfcReadFailure.DOCUMENT_DATA_UNAVAILABLE -> R.string.nfc_read_error_data
        NfcReadFailure.UNKNOWN -> R.string.nfc_read_error_generic
    }
    is ClassNotFoundException -> R.string.nfc_read_error_missing_library
    else -> R.string.nfc_read_error_generic
}

@Composable
fun rememberNfcReadingHelper(
    onDataRead: (NfcDniPersonData) -> Unit,
    onEnableNfcReader: () -> NfcAvailability,
    onDisableNfcReader: () -> Unit
): NfcReadingHelper {
    // Estado persistente: el diálogo CAN y el código introducido.
    val showCanDialogState = rememberSaveable { mutableStateOf(false) }
    val canCodeState = rememberSaveable { mutableStateOf("") }
    val canCodeErrorState = rememberSaveable { mutableStateOf("") }

    // Estado efímero: si el proceso muere, NO se restaura una sesión NFC a
    // medias (ReaderMode ya no estaría activo y la espera no tendría sentido).
    val nfcReadErrorState = remember { mutableStateOf<NfcUiError?>(null) }
    val pendingNfcDataState = remember { mutableStateOf<NfcDniPersonData?>(null) }
    val showNfcScanDialogState = remember { mutableStateOf(false) }
    val isReadingNfcState = remember { mutableStateOf(false) }
    val waitingForNfcTagState = remember { mutableStateOf(false) }
    val pendingCanForNfcState = remember { mutableStateOf("") }
    val pendingAttemptIdState = remember { mutableStateOf("") }
    val nfcScanStartedAtMillisState = remember { mutableStateOf(0L) }
    val scope = rememberCoroutineScope()

    val canInvalidMessage = stringResource(R.string.can_invalid_message)
    val nfcDisabledMessage = stringResource(R.string.nfc_disabled_message)
    val nfcUnsupportedMessage = stringResource(R.string.nfc_unavailable_message)
    val nfcEnableErrorMessage = stringResource(R.string.nfc_enable_error_message)

    val helper = remember {
        NfcReadingHelper(
            showCanDialogState = showCanDialogState,
            canCodeState = canCodeState,
            canCodeErrorState = canCodeErrorState,
            nfcReadErrorState = nfcReadErrorState,
            pendingNfcDataState = pendingNfcDataState,
            showNfcScanDialogState = showNfcScanDialogState,
            isReadingNfcState = isReadingNfcState,
            waitingForNfcTagState = waitingForNfcTagState,
            pendingCanForNfcState = pendingCanForNfcState,
            pendingAttemptIdState = pendingAttemptIdState,
            nfcScanStartedAtMillisState = nfcScanStartedAtMillisState,
            scope = scope,
            canInvalidMessage = canInvalidMessage,
            nfcDisabledMessage = nfcDisabledMessage,
            nfcUnsupportedMessage = nfcUnsupportedMessage,
            nfcEnableErrorMessage = nfcEnableErrorMessage,
            onEnableNfcReader = onEnableNfcReader,
            onDisableNfcReader = onDisableNfcReader
        )
    }

    // Espera suspendida del tag (sin polling): el repositorio entrega la
    // detección de forma inmediata y este efecto aplica timeout.
    LaunchedEffect(waitingForNfcTagState.value, pendingAttemptIdState.value) {
        if (!waitingForNfcTagState.value) return@LaunchedEffect
        val attemptId = pendingAttemptIdState.value
        val startedAt = nfcScanStartedAtMillisState.value
        Log.i(NFC_LOG_TAG, "[$attemptId] Esperando tag NFC nuevo para CAN válido desde ts=$startedAt...")

        val captured = withTimeoutOrNull(NFC_WAIT_TIMEOUT_MS) {
            while (true) {
                val candidate = NfcTagRepository.nextTag()
                if (candidate.capturedAtMillis >= startedAt) {
                    Log.i(NFC_LOG_TAG, "[$attemptId] Tag fresco detectado capturedAt=${candidate.capturedAtMillis}")
                    return@withTimeoutOrNull candidate
                }
                Log.w(
                    NFC_LOG_TAG,
                    "[$attemptId] Tag descartado (anterior al intento): capturedAt=${candidate.capturedAtMillis} startedAt=$startedAt"
                )
            }
            @Suppress("UNREACHABLE_CODE")
            null
        }

        if (captured == null) {
            // Timeout: cerrar la espera y avisar. (Si el usuario canceló, el
            // efecto ya se habría cancelado y no llegaríamos aquí.)
            if (waitingForNfcTagState.value) {
                Log.w(NFC_LOG_TAG, "[$attemptId] Timeout esperando tag NFC tras ${NFC_WAIT_TIMEOUT_MS}ms")
                waitingForNfcTagState.value = false
                showNfcScanDialogState.value = false
                nfcReadErrorState.value = NfcUiError(R.string.nfc_no_tag_timeout_message)
                onDisableNfcReader()
            }
            return@LaunchedEffect
        }

        if (!waitingForNfcTagState.value) return@LaunchedEffect
        helper.startNfcRead(attemptId, pendingCanForNfcState.value, captured.tag)
    }

    LaunchedEffect(pendingNfcDataState.value) {
        pendingNfcDataState.value?.let { data ->
            onDataRead(data)
        }
    }

    return helper
}

@Composable
fun NfcReadingHelper.NfcDialogs() {
    val nfcScanDialogTitle = stringResource(R.string.nfc_scan_dialog_title)
    val nfcWaitingTagMessage = stringResource(R.string.nfc_waiting_tag_message)
    val nfcReadingProgressTitle = stringResource(R.string.nfc_reading_progress_title)
    val nfcReadingProgressMessage = stringResource(R.string.nfc_reading_progress_message)
    val canDialogTitle = stringResource(R.string.can_dialog_title)
    val canDialogMessage = stringResource(R.string.can_dialog_message)
    val canCodeLabel = stringResource(R.string.can_code_label)
    val canDialogConfirm = stringResource(R.string.can_dialog_confirm)
    val cancelAction = stringResource(R.string.cancel_action)
    val acceptAction = stringResource(R.string.accept_action)
    val nfcReadErrorTitle = stringResource(R.string.nfc_read_error_title)
    val biometricDescription = stringResource(R.string.can_dialog_biometric_description)

    var showCanScanner by rememberSaveable { mutableStateOf(false) }

    // Un solo diálogo a la vez: mientras la cámara está abierta, el AlertDialog
    // del CAN no está compuesto (evita dos ventanas anidadas).
    if (showCanDialog && !showCanScanner) {
        AccessibleAlertDialog(
            onDismissRequest = { cancelScan() },
            title = { Text(canDialogTitle) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(canDialogMessage)
                    AssetImage(
                        assetPath = "icons/biometriqpass.png",
                        contentDescription = biometricDescription,
                        modifier = Modifier
                            .size(80.dp)
                            .align(Alignment.CenterHorizontally)
                    )
                    OutlinedTextField(
                        value = canCode,
                        onValueChange = { value ->
                            if (value.length <= 6 && value.all { it.isDigit() }) {
                                updateCanCode(value)
                            }
                        },
                        label = { Text(canCodeLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = canCodeError.isNotEmpty()
                    )
                    if (canCodeError.isNotEmpty()) {
                        Text(canCodeError, color = Color.Red)
                    }
                    OutlinedButton(
                        onClick = { showCanScanner = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.can_scan_camera_action))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { confirmCan(canCode) },
                    enabled = !isReadingNfc
                ) {
                    Text(canDialogConfirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { cancelScan() }) {
                    Text(cancelAction)
                }
            }
        )
    }

    if (showCanDialog && showCanScanner) {
        CanCameraScannerDialog(
            onDismiss = { showCanScanner = false },
            onCanDetected = { code ->
                updateCanCode(code)
                showCanScanner = false
            }
        )
    }

    if (showNfcScanDialog && !isReadingNfc) {
        AccessibleAlertDialog(
            onDismissRequest = { },
            title = { Text(nfcScanDialogTitle) },
            text = { Text(nfcWaitingTagMessage) },
            confirmButton = {
                TextButton(onClick = { cancelScan() }) {
                    Text(cancelAction)
                }
            }
        )
    }

    if (isReadingNfc) {
        AccessibleAlertDialog(
            onDismissRequest = { },
            title = { Text(nfcReadingProgressTitle) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator()
                    Text(nfcReadingProgressMessage)
                }
            },
            confirmButton = { }
        )
    }

    val currentError = nfcReadError
    if (currentError != null) {
        val errorMessage = stringResource(currentError.messageRes)
        AccessibleAlertDialog(
            onDismissRequest = { clearError() },
            title = { Text(nfcReadErrorTitle) },
            text = { Text(errorMessage) },
            confirmButton = {
                TextButton(onClick = { retryScan() }) {
                    Text(acceptAction)
                }
            }
        )
    }
}
