package com.oscar.sincarnet

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview as CameraXPreview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.oscar.sincarnet.presentation.R
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

private const val CAN_CAMERA_LOG_TAG = "CanCameraScanner"
private const val REQUIRED_CANDIDATE_HITS = 2

private val CanGuide = CanGuideArea(
    leftFraction = 0.15f,
    topFraction = 0.35f,
    rightFraction = 0.85f,
    bottomFraction = 0.75f
)

/**
 * Diálogo a pantalla completa para leer el código CAN con la cámara.
 *
 * Se compone como diálogo único (el diálogo del CAN no está compuesto mientras
 * este está abierto, ver `NfcReadingHelper.NfcDialogs`), de modo que nunca hay
 * dos ventanas de diálogo anidadas.
 *
 * @param onDismiss Cierra el escáner sin modificar el código CAN
 * @param onCanDetected Devuelve el código CAN detectado (6 dígitos)
 */
@Composable
internal fun CanCameraScannerDialog(
    onDismiss: () -> Unit,
    onCanDetected: (String) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
            CanCameraScannerContent(
                onDismiss = onDismiss,
                onCanDetected = onCanDetected
            )
        }
    }
}

@Composable
private fun CanCameraScannerContent(
    onDismiss: () -> Unit,
    onCanDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    // true cuando el sistema ya no mostrará el diálogo de petición (denegado
    // "no volver a preguntar"): entonces hay que enviar a Ajustes.
    var permissionBlocked by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            permissionBlocked = activity?.shouldShowRequestPermissionRationale(
                Manifest.permission.CAMERA
            ) == false
        } else {
            permissionBlocked = false
        }
    }

    var cameraError by remember { mutableStateOf<String?>(null) }
    var cameraSession by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Al volver de Ajustes (o de cualquier pantalla), revalidar el permiso para
    // arrancar la cámara sin cerrar el diálogo.
    LifecycleResumeEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted != hasCameraPermission) {
            hasCameraPermission = granted
            if (granted) {
                permissionBlocked = false
                cameraError = null
            }
        }
        onPauseOrDispose { }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            !hasCameraPermission -> PermissionRequiredContent(
                showSettingsAction = permissionBlocked,
                onGrantClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onSettingsClick = { context.openAppSettings() },
                onCloseClick = onDismiss
            )

            else -> {
                key(cameraSession) {
                    CameraScannerPreview(
                        onCanDetected = onCanDetected,
                        onCameraError = { cameraError = it }
                    )
                }
                if (cameraError == null) {
                    ScannerOverlay(onClose = onDismiss)
                }
            }
        }

        // Panel de error dentro del propio diálogo (nunca un AlertDialog
        // anidado sobre la cámara).
        cameraError?.let { message ->
            CameraErrorPanel(
                message = message,
                onRetry = {
                    cameraError = null
                    cameraSession += 1
                },
                onClose = onDismiss,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
            )
        }
    }
}

/**
 * Visor de cámara + analizador de frames aislado del ciclo de composición.
 *
 * Garantías:
 * - El `ImageProxy` siempre se cierra (éxito, fallo o excepción síncrona).
 * - `isProcessing` siempre se libera; la cámara no se congela.
 * - `onDispose` no bloquea el hilo principal (sin `Future.get()`).
 * - La destrucción hace `unbind` de sus propios use cases, no `unbindAll()`.
 * - Los callbacks de ML Kit se ejecutan en el executor principal.
 */
@Composable
private fun CameraScannerPreview(
    onCanDetected: (String) -> Unit,
    onCameraError: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember { ContextCompat.getMainExecutor(context) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    // Callbacks estables: el analizador vive fuera del ciclo de recomposición.
    val onCanDetectedState = rememberUpdatedState(onCanDetected)
    val onCameraErrorState = rememberUpdatedState(onCameraError)

    val recognizer = remember {
        runCatching {
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        }.onFailure { error ->
            Log.e(CAN_CAMERA_LOG_TAG, "No se pudo crear el TextRecognizer", error)
        }.getOrNull()
    }

    val analyzer = remember(recognizer, mainExecutor) {
        recognizer?.let {
            CanFrameAnalyzer(
                recognizer = it,
                mainExecutor = mainExecutor,
                onCodeConfirmed = { code -> onCanDetectedState.value(code) },
                onAnalyzerError = { error ->
                    Log.e(CAN_CAMERA_LOG_TAG, "OCR no disponible", error)
                    onCameraErrorState.value(
                        context.getString(R.string.can_camera_ocr_error)
                    )
                }
            )
        }
    }

    LaunchedEffect(recognizer) {
        if (recognizer == null) {
            onCameraErrorState.value(context.getString(R.string.can_camera_ocr_error))
        }
    }

    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    val providerRef = remember { AtomicReference<ProcessCameraProvider?>(null) }
    val useCasesRef = remember { AtomicReference<Pair<CameraXPreview, ImageAnalysis>?>(null) }
    val isDisposed = remember { AtomicBoolean(false) }

    DisposableEffect(Unit) {
        onDispose {
            isDisposed.set(true)
            analyzer?.stop()

            val useCases = useCasesRef.getAndSet(null)
            useCases?.second?.clearAnalyzer()

            val provider = providerRef.getAndSet(null)
            if (provider != null && useCases != null) {
                // Solo estos use cases: no `unbindAll()`, que podría matar una
                // sesión creada posteriormente en un reintento.
                runCatching { provider.unbind(useCases.first, useCases.second) }
                    .onFailure { Log.w(CAN_CAMERA_LOG_TAG, "unbind falló: ${it.message}") }
            }

            recognizer?.close()
            analysisExecutor.shutdown()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                contentDescription = ctx.getString(R.string.can_camera_preview_description)
            }

            cameraProviderFuture.addListener({
                if (isDisposed.get()) return@addListener
                if (analyzer == null) return@addListener
                runCatching {
                    val provider = cameraProviderFuture.get()
                    val preview = CameraXPreview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setResolutionSelector(
                            ResolutionSelector.Builder()
                                .setResolutionStrategy(
                                    ResolutionStrategy(
                                        Size(1280, 720),
                                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                    )
                                )
                                .build()
                        )
                        .build()

                    analysis.setAnalyzer(analysisExecutor, analyzer)

                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )

                    providerRef.set(provider)
                    useCasesRef.set(preview to analysis)
                }.onFailure { error ->
                    Log.e(CAN_CAMERA_LOG_TAG, "No se pudo iniciar la cámara", error)
                    onCameraErrorState.value(ctx.getString(R.string.can_camera_init_error))
                }
            }, mainExecutor)

            previewView
        }
    )
}

/**
 * Analizador de frames aislado en una clase propia.
 *
 * No hay ningún estado de Compose dentro: los callbacks se ejecutan en
 * [mainExecutor] y el estado de adopción vive en esta instancia.
 */
private class CanFrameAnalyzer(
    private val recognizer: TextRecognizer,
    private val mainExecutor: Executor,
    private val onCodeConfirmed: (String) -> Unit,
    private val onAnalyzerError: (Throwable) -> Unit
) : ImageAnalysis.Analyzer {

    private val isProcessing = AtomicBoolean(false)
    private val isFinished = AtomicBoolean(false)
    private val errorReported = AtomicBoolean(false)

    private var lastCandidate: String? = null
    private var candidateHits = 0

    /** Debe llamarse al cerrar el escáner: ignora frames y callbacks tardíos. */
    fun stop() {
        isFinished.set(true)
    }

    override fun analyze(imageProxy: ImageProxy) {
        if (isFinished.get() || !isProcessing.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }

        var listenerRegistered = false
        try {
            val mediaImage = imageProxy.image
            if (mediaImage == null) {
                isProcessing.set(false)
                imageProxy.close()
                return
            }

            val rotation = imageProxy.imageInfo.rotationDegrees
            val uprightWidth =
                if (rotation == 90 || rotation == 270) imageProxy.height else imageProxy.width
            val uprightHeight =
                if (rotation == 90 || rotation == 270) imageProxy.width else imageProxy.height
            val inputImage = InputImage.fromMediaImage(mediaImage, rotation)

            val task = recognizer.process(inputImage)
            // El listener de cierre se registra el primero: pase lo que pase en
            // el resto del registro, el frame se libera y `isProcessing` baja.
            task.addOnCompleteListener(mainExecutor) {
                isProcessing.set(false)
                imageProxy.close()
            }
            listenerRegistered = true

            task.addOnSuccessListener(mainExecutor) { text ->
                if (isFinished.get()) return@addOnSuccessListener

                val lines = text.textBlocks.flatMap { block ->
                    block.lines.mapNotNull { line ->
                        val box = line.boundingBox ?: return@mapNotNull null
                        CanTextLine(
                            text = line.text,
                            left = box.left,
                            top = box.top,
                            right = box.right,
                            bottom = box.bottom
                        )
                    }
                }

                val code = CanCodeDetector.detect(
                    lines = lines,
                    imageWidth = uprightWidth,
                    imageHeight = uprightHeight,
                    guideArea = CanGuide
                )

                if (code == null) {
                    lastCandidate = null
                    candidateHits = 0
                    return@addOnSuccessListener
                }

                if (code == lastCandidate) {
                    candidateHits += 1
                } else {
                    lastCandidate = code
                    candidateHits = 1
                }

                if (
                    candidateHits >= REQUIRED_CANDIDATE_HITS &&
                    isFinished.compareAndSet(false, true)
                ) {
                    onCodeConfirmed(code)
                }
            }

            task.addOnFailureListener(mainExecutor) { error ->
                Log.w(CAN_CAMERA_LOG_TAG, "Error del OCR al leer el CAN", error)
                if (errorReported.compareAndSet(false, true)) {
                    onAnalyzerError(error)
                }
            }
        } catch (t: Throwable) {
            isProcessing.set(false)
            if (!listenerRegistered) {
                runCatching { imageProxy.close() }
            }
            Log.w(CAN_CAMERA_LOG_TAG, "Error preparando el frame", t)
            if (errorReported.compareAndSet(false, true)) {
                onAnalyzerError(t)
            }
        }
    }
}

@Composable
private fun ScannerOverlay(onClose: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.can_camera_dialog_title),
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.can_camera_instruction),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.8f)
                .aspectRatio(1.6f)
                .border(3.dp, Color.White, RoundedCornerShape(16.dp))
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CircularProgressIndicator(color = Color.White)
            Text(
                text = stringResource(R.string.can_camera_searching),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            OutlinedButton(
                onClick = onClose,
                border = BorderStroke(1.dp, Color.White),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
            ) {
                Text(stringResource(R.string.can_camera_close))
            }
        }
    }
}

@Composable
private fun PermissionRequiredContent(
    showSettingsAction: Boolean,
    onGrantClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onCloseClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.can_camera_permission_message),
            color = Color.White,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        OutlinedButton(
            onClick = onGrantClick,
            border = BorderStroke(1.dp, Color.White),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
        ) {
            Text(stringResource(R.string.can_camera_grant_permission))
        }
        if (showSettingsAction) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onSettingsClick,
                border = BorderStroke(1.dp, Color.White),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
            ) {
                Text(stringResource(R.string.can_camera_settings_action))
            }
        }
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onCloseClick) {
            Text(stringResource(R.string.can_camera_close), color = Color.White)
        }
    }
}

/**
 * Panel de error superpuesto dentro del diálogo de cámara.
 *
 * Sustituye al `AlertDialog` anidado: un diálogo sobre otro diálogo es una
 * fuente conocida de `BadTokenException` y ciclos de vida frágiles.
 */
@Composable
private fun CameraErrorPanel(
    message: String,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.systemBarsPadding().padding(24.dp)) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.can_camera_dialog_title),
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            OutlinedButton(
                onClick = onRetry,
                border = BorderStroke(1.dp, Color.White),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
            ) {
                Text(stringResource(R.string.can_camera_retry))
            }
            TextButton(onClick = onClose) {
                Text(stringResource(R.string.can_camera_close), color = Color.White)
            }
        }
    }
}

/** Busca la Activity envolviendo el contexto (para `shouldShowRequestPermissionRationale`). */
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Abre la pantalla de detalles de la aplicación en Ajustes (para conceder permisos). */
private fun Context.openAppSettings() {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null)
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { startActivity(intent) }
        .onFailure { Log.w(CAN_CAMERA_LOG_TAG, "No se pudieron abrir Ajustes: ${it.message}") }
}
