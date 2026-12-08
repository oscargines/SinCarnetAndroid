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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.oscar.sincarnet.data.print.PrintSignatures
import com.oscar.sincarnet.domain.model.PrintProgress

import androidx.compose.ui.unit.dp


/**
 * Pantalla hub para completar los bloques de datos del atestado.
 *
 * Centraliza accesos a: ocurrencia, persona investigada, vehículo,
 * juzgado, actuantes, firmas y escaneo de documentos.
 *
 * @param modifier Modificador raíz
 * @param onBackClick Vuelve a la pantalla previa
 * @param onPrintClick Abre el flujo de selección de impresora
 * @param onLocationTimeClick Abre datos de lugar y hora
 * @param onPersonDataClick Abre datos de persona investigada
 * @param onVehicleDataClick Abre datos de vehículo
 * @param onCourtDataClick Abre datos de juzgado
 * @param onActingDataClick Abre datos de actuantes
 * @param onSignaturesClick Abre captura de firmas
 * @param onScanDocumentClick Abre escáner de documentos
 * @param onGenerateCompleteAtestadoClick Abre la generación del atestado completo
 * @param onComplementaryDocsClick Abre el hub de documentos complementarios del atestado
 * @param printSignatures Estado elevado de firmas capturadas
 */
@Composable
fun TomaDatosAtestadoScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onPrintClick: () -> Unit = {},
    onLocationTimeClick: () -> Unit = {},
    onPersonDataClick: () -> Unit = {},
    onVehicleDataClick: () -> Unit = {},
    onCourtDataClick: () -> Unit = {},
    onActingDataClick: () -> Unit = {},
    onSignaturesClick: () -> Unit = {},
    onScanDocumentClick: () -> Unit = {},
    onGenerateCompleteAtestadoClick: () -> Unit = {},
    onComplementaryDocsClick: () -> Unit = {},
    documentScanStatus: DocumentScanStatus = DocumentScanStatus.NO_COMPROBADO,
    // Firmas capturadas en FirmasAtestadoScreen (estado elevado en MainActivity)
    printSignatures: PrintSignatures? = null
) {
    val context = LocalContext.current
    var printProgress by remember { mutableStateOf(PrintProgress()) }
    var showDocumentRequirementDialog by remember { mutableStateOf(false) }

    if (showDocumentRequirementDialog) {
        AccessibleAlertDialog(
            onDismissRequest = { showDocumentRequirementDialog = false },
            title = { Text(stringResource(R.string.atestado_complete_documents_required_title)) },
            text = {
                Text(
                    when (documentScanStatus) {
                        DocumentScanStatus.NO_COMPROBADO -> stringResource(
                            R.string.atestado_complete_documents_not_checked
                        )
                        DocumentScanStatus.DOCUMENTOS_INCOMPLETOS -> stringResource(
                            R.string.atestado_complete_documents_incomplete
                        )
                        DocumentScanStatus.SIN_DOCUMENTOS,
                        DocumentScanStatus.DOCUMENTOS_COMPLETOS -> ""
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    showDocumentRequirementDialog = false
                    onScanDocumentClick()
                }) {
                    Text(stringResource(R.string.atestado_complete_documents_go_to_scan))
                }
            }
        )
    }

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
                // Solo visible si hay error — mientras imprime no se puede cerrar
                if (printProgress.isError) {
                    Button(onClick = { printProgress = PrintProgress() }) {
                        Text("Cerrar")
                    }
                }
            }
        )
    }

    // ── Layout principal ─────────────────────────────────────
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
                    text = stringResource(R.string.atestado_data_title),
                    style = MaterialTheme.typography.titleMedium
                )

                AtestadoActionButton(
                    text = stringResource(R.string.atestado_data_location_time),
                    onClick = onLocationTimeClick
                )
                AtestadoActionButton(
                    text = stringResource(R.string.atestado_data_person),
                    onClick = onPersonDataClick
                )
                AtestadoActionButton(
                    text = stringResource(R.string.atestado_data_vehicle),
                    onClick = onVehicleDataClick
                )
                AtestadoActionButton(
                    text = stringResource(R.string.atestado_data_court),
                    onClick = onCourtDataClick
                )
                AtestadoActionButton(
                    text = stringResource(R.string.atestado_data_acting),
                    onClick = onActingDataClick
                )

                Spacer(modifier = Modifier.height(8.dp))

                AtestadoActionButton(
                    text = stringResource(R.string.atestado_data_signatures),
                    onClick = onSignaturesClick,
                    containerColor = Color(0xFF4A148C)
                )
                Spacer(modifier = Modifier.height(30.dp))

                AtestadoActionButton(
                    text = stringResource(R.string.atestado_data_scan_document),
                    onClick = onScanDocumentClick,
                    containerColor = Color(0xFF263238)

                )
                AtestadoActionButton(
                    text = stringResource(R.string.atestado_generate_complete),
                    onClick = {
                        if (documentScanStatus == DocumentScanStatus.SIN_DOCUMENTOS ||
                            documentScanStatus == DocumentScanStatus.DOCUMENTOS_COMPLETOS
                        ) {
                            onGenerateCompleteAtestadoClick()
                        } else {
                            showDocumentRequirementDialog = true
                        }
                    },
                    containerColor = Color(0xFF00695C)
                )

                AtestadoActionButton(
                    text = stringResource(R.string.atestado_complementary_docs),
                    onClick = onComplementaryDocsClick,
                    containerColor = Color(0xFF5D4037)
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

// printDocumentFromJsonSuspend es ahora una función real en BluetoothPrinterUtils
// que bloquea hasta que el trabajo se envía completamente a la impresora.
// No necesita wrapper aquí.

// ============================================================
// Composable interno
// ============================================================
/**
 * Botón de acción homogéneo para las entradas del menú de atestado.
 *
 * @param text Texto del botón
 * @param onClick Acción al pulsar
 * @param containerColor Color de fondo (por defecto azul corporativo)
 */
@Composable
private fun AtestadoActionButton(
    text: String,
    onClick: () -> Unit,
    containerColor: Color = Color(0xFF40407A)   // color por defecto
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
// ====================== PREVIEW ======================

@Preview(showBackground = true)
@Composable
fun TomaDatosAtestadoScreenPreview() {
    MaterialTheme {   // Importante: envuelve con el tema de tu app
        TomaDatosAtestadoScreen(
            onBackClick = {},
            onPrintClick = {},
            onLocationTimeClick = {},
            onPersonDataClick = {},
            onVehicleDataClick = {},
            onCourtDataClick = {},
            onActingDataClick = {},
            onSignaturesClick = {},
            onScanDocumentClick = {},
            onComplementaryDocsClick = {},
            printSignatures = null
        )
    }
}
