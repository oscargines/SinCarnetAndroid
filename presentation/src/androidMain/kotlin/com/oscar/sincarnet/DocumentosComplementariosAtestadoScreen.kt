package com.oscar.sincarnet

import com.oscar.sincarnet.presentation.R

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.oscar.sincarnet.ui.theme.SinCarnetTheme

/**
 * Hub de documentos complementarios del atestado.
 *
 * Desde «Toma de datos» se accede a los documentos auxiliares propios del
 * atestado en curso:
 * - **Derechos Datos Personales**: acta de información sobre protección de
 *   datos (impresión y PDF).
 * - **Traspaso de Diligencias**: formulario de la diligencia de entrega y
 *   delegación de gestiones tramitador (genera PDF A4).
 *
 * @param modifier Modificador raíz
 * @param onBackClick Vuelve a la pantalla anterior
 * @param onPrintClick Abre el flujo de selección de impresora
 * @param onDerechosDatosPersonalesClick Abre el acta de protección de datos
 * @param onTraspasoDiligenciasClick Abre el formulario del traspaso
 */
@Composable
fun DocumentosComplementariosAtestadoScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onPrintClick: () -> Unit = {},
    onDerechosDatosPersonalesClick: () -> Unit = {},
    onTraspasoDiligenciasClick: () -> Unit = {}
) {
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.documentos_complementarios_title),
                    style = MaterialTheme.typography.titleMedium
                )

                AtestadoActionButton(
                    text = stringResource(R.string.derechos_datos_personales_action),
                    onClick = onDerechosDatosPersonalesClick,
                    containerColor = Color(0xFF00695C)
                )

                AtestadoActionButton(
                    text = stringResource(R.string.traspaso_diligencias_action),
                    onClick = onTraspasoDiligenciasClick,
                    containerColor = Color(0xFF455A64)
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
 * Botón de acción homogéneo para las entradas del hub.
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
private fun DocumentosComplementariosAtestadoScreenPreview() {
    SinCarnetTheme {
        DocumentosComplementariosAtestadoScreen()
    }
}
