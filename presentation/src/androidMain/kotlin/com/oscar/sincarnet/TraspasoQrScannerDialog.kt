package com.oscar.sincarnet

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.oscar.sincarnet.data.qr.TraspasoQrFrameDecoder
import com.oscar.sincarnet.data.qr.TraspasoQrPayload
import com.oscar.sincarnet.presentation.R
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

private const val TRASPASO_QR_LOG_TAG = "TraspasoQrScanner"

/**
 * Ventana a pantalla completa para leer con la cámara el QR del «Traspaso de
 * Diligencias».
 *
 * La abre el **receptor** con «Escanear QR». Lee el contenido con ZXing a
 * partir de los frames de CameraX y sólo acepta los códigos que son un
 * traspaso válido; al encontrarlo se cierra solo y devuelve el payload.
 *
 * @param onDismiss Cierra el escáner sin leer nada
 * @param onPayloadReceived Devuelve el payload leído (se ejecuta en el hilo
 * principal)
 */
@Composable
internal fun TraspasoQrScannerDialog(
    onDismiss: () -> Unit,
    onPayloadReceived: (TraspasoQrPayload) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
            TraspasoQrScannerContent(
                onDismiss = onDismiss,
                onPayloadReceived = onPayloadReceived
            )
        }
    }
}

@Composable
private fun TraspasoQrScannerContent(
    onDismiss: () -> Unit,
    onPayloadReceived: (TraspasoQrPayload) -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    var cameraError by remember { mutableStateOf<String?>(null) }
    var cameraSession by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (hasCameraPermission) {
            key(cameraSession) {
                QrScannerPreview(
                    onPayloadReceived = onPayloadReceived,
                    onCameraError = { cameraError = it }
                )
            }
            ScannerOverlay(onClose = onDismiss)
        } else {
            PermissionRequiredContent(
                onGrantClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onCloseClick = onDismiss
            )
        }

        cameraError?.let { message ->
            AccessibleAlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.traspaso_qr_scan_title)) },
                text = { Text(message) },
                confirmButton = {
                    TextButton(onClick = {
                        cameraError = null
                        cameraSession += 1
                    }) {
                        Text(stringResource(R.string.can_camera_retry))
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.traspaso_qr_close))
                    }
                }
            )
        }
    }
}

/**
 * Previsualización de CameraX que decodifica cada frame con ZXing.
 *
 * Al leer un payload válido se cierra en el hilo principal y no se procesan
 * más frames.
 */
@Composable
private fun QrScannerPreview(
    onPayloadReceived: (TraspasoQrPayload) -> Unit,
    onCameraError: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val analysisRef = remember { AtomicReference<ImageAnalysis?>(null) }
    val isFinished = remember { AtomicBoolean(false) }
    val isDisposed = remember { AtomicBoolean(false) }

    DisposableEffect(Unit) {
        onDispose {
            isDisposed.set(true)
            analysisRef.get()?.clearAnalyzer()
            analysisRef.set(null)
            runCatching { cameraProviderFuture.get().unbindAll() }
            analysisExecutor.shutdown()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val mainExecutor = ContextCompat.getMainExecutor(ctx)
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                contentDescription = ctx.getString(R.string.traspaso_qr_scan_title)
            }

            cameraProviderFuture.addListener({
                if (isDisposed.get()) return@addListener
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

                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                        try {
                            if (!isFinished.get()) {
                                val payload = TraspasoQrFrameDecoder.decodificar(imageProxy)
                                if (payload != null && isFinished.compareAndSet(false, true)) {
                                    // Se devuelve en el hilo principal para tocar estado de Compose.
                                    mainExecutor.execute { onPayloadReceived(payload) }
                                }
                            }
                        } catch (error: Exception) {
                            Log.w(TRASPASO_QR_LOG_TAG, "Error analizando el frame", error)
                        } finally {
                            imageProxy.close()
                        }
                    }

                    analysisRef.set(analysis)
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )
                }.onFailure { error ->
                    Log.e(TRASPASO_QR_LOG_TAG, "No se pudo iniciar la cámara", error)
                    onCameraError(ctx.getString(R.string.traspaso_qr_init_error))
                }
            }, mainExecutor)

            previewView
        }
    )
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
                text = stringResource(R.string.traspaso_qr_scan_title),
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.traspaso_qr_scan_instruction),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.8f)
                .aspectRatio(1f)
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
                text = stringResource(R.string.traspaso_qr_scanning),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            OutlinedButton(
                onClick = onClose,
                border = BorderStroke(1.dp, Color.White),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
            ) {
                Text(stringResource(R.string.traspaso_qr_close))
            }
        }
    }
}

@Composable
private fun PermissionRequiredContent(
    onGrantClick: () -> Unit,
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
            text = stringResource(R.string.traspaso_qr_permission_message),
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
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onCloseClick) {
            Text(stringResource(R.string.traspaso_qr_close), color = Color.White)
        }
    }
}
