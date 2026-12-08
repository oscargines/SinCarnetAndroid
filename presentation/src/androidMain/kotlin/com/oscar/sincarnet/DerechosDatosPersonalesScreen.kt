package com.oscar.sincarnet

import com.oscar.sincarnet.presentation.R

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.oscar.sincarnet.data.print.DocumentPrinter
import com.oscar.sincarnet.data.print.PrintSignatures
import com.oscar.sincarnet.data.repository.BluetoothPrinterStorage
import com.oscar.sincarnet.domain.model.PrintProgress
import com.oscar.sincarnet.ui.theme.SinCarnetTheme
import kotlinx.coroutines.launch

/**
 * Pantalla «Derechos Datos Personales» del acta de protección de datos.
 *
 * Permite imprimir la copia en papel (con el bloque de firmas habitual) y
 * generar el PDF (sólo con la firma del investigado) a partir de la plantilla
 * `14acta_proteccion_datos.json`.
 *
 * Muestra una vista previa de la introducción ya resuelta para que el usuario
 * compruebe expediente, lugar, hora, fecha y nombre del investigado.
 *
 * @param modifier Modificador raíz
 * @param onBackClick Vuelve al hub de documentos complementarios
 * @param onPrintClick Abre el flujo de selección de impresora
 * @param onGeneratePdfClick Genera y abre el PDF del acta
 * @param printSignatures Firmas capturadas para el pie de la copia impresa
 */
@Composable
fun DerechosDatosPersonalesScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onPrintClick: () -> Unit = {},
    onGeneratePdfClick: () -> Unit = {},
    printSignatures: PrintSignatures? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var printProgress by remember { mutableStateOf(PrintProgress()) }

    val previewText = remember {
        runCatching { DocumentPrinter.buildActaProteccionDatosPreview(context) }
            .getOrDefault("")
    }
    val printingLabel = stringResource(R.string.acta_proteccion_datos_printing)

    // ── Modal de progreso de impresión ────────────────────────
    if (printProgress.isVisible) {
        AccessibleAlertDialog(
            onDismissRequest = { /* No se puede cerrar mientras imprime */ },
            title = {
                Text(
                    text = if (printProgress.isError) "Error de impresión"
                    else "Imprimiendo documentos",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (!printProgress.isError) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(56.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 4.dp
                        )
                        Text(
                            text = printProgress.currentDoc,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Documento ${printProgress.currentIndex} de ${printProgress.totalDocs}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = printProgress.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            },
            confirmButton = {
                if (printProgress.isError) {
                    Button(onClick = { printProgress = PrintProgress() }) {
                        Text(stringResource(R.string.close_action))
                    }
                }
            }
        )
    }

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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.derechos_datos_personales_action),
                    style = MaterialTheme.typography.titleMedium
                )

                AtestadoActionButton(
                    text = stringResource(R.string.derechos_datos_print_acta),
                    onClick = {
                        val mac = BluetoothPrinterStorage(context).getDefaultPrinter()?.mac
                        if (mac.isNullOrBlank()) {
                            printProgress = PrintProgress(
                                isVisible = true,
                                isError = true,
                                errorMessage = "No hay impresora configurada"
                            )
                            return@AtestadoActionButton
                        }
                        printProgress = PrintProgress(
                            isVisible = true,
                            currentDoc = printingLabel,
                            currentIndex = 1,
                            totalDocs = 1
                        )
                        coroutineScope.launch {
                            try {
                                DocumentPrinter.imprimirActaProteccionDatosSuspend(
                                    context = context,
                                    mac = mac,
                                    sigs = printSignatures
                                )
                                printProgress = PrintProgress()
                            } catch (e: Exception) {
                                printProgress = PrintProgress(
                                    isVisible = true,
                                    isError = true,
                                    errorMessage = e.message ?: "Error al conectar con la impresora"
                                )
                            }
                        }
                    },
                    containerColor = Color(0xFF40407A)
                )

                AtestadoActionButton(
                    text = stringResource(R.string.derechos_datos_generate_pdf),
                    onClick = onGeneratePdfClick,
                    containerColor = Color(0xFF00695C)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.derechos_datos_preview_title),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onPrintClick,
                modifier = Modifier.size(44.dp)
            ) {
                AssetImage(
                    assetPath = "icons/impresora.png",
                    contentDescription = stringResource(R.string.print_icon_content_description),
                    modifier = Modifier.size(30.dp)
                )
            }
            BackIconButton(onClick = onBackClick)
        }
    }
}

/**
 * Botón de acción homogéneo para las acciones del acta.
 *
 * @param text Texto del botón
 * @param onClick Acción al pulsar
 * @param containerColor Color de fondo
 */
@Composable
private fun AtestadoActionButton(
    text: String,
    onClick: () -> Unit,
    containerColor: Color = Color(0xFF40407A)
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = Color.White
        )
    ) {
        Text(text = text)
    }
}

@Preview(showBackground = true)
@Composable
private fun DerechosDatosPersonalesScreenPreview() {
    SinCarnetTheme {
        DerechosDatosPersonalesScreen()
    }
}
