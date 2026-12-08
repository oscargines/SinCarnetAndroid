package com.oscar.sincarnet

import com.oscar.sincarnet.presentation.R

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.oscar.sincarnet.ui.theme.SinCarnetTheme

/**
 * Pantalla inicial de selección de casuística.
 *
 * Muestra las 4 entradas principales del flujo policial y dos acciones
 * auxiliares (consulta de juzgados y diálogo "Acerca de").
 *
 * @param modifier Modificador raíz de la pantalla
 * @param onExpiredValidityClick Navega al caso "Pérdida de vigencia"
 * @param onJudicialSuspensionClick Navega al caso "Suspensión judicial"
 * @param onWithoutPermitClick Navega al caso "Conducir sin permiso"
 * @param onSpecialCasesClick Navega al listado de casos especiales
 * @param onDocumentosComplementariosClick Navega a documentos complementarios
 * @param onCourtsClick Abre la consulta de juzgados
 * @param onAboutClick Abre el diálogo de información de la app
 */
@Composable
fun CasesScreen(
    modifier: Modifier = Modifier,
    onExpiredValidityClick: () -> Unit,
    onJudicialSuspensionClick: () -> Unit,
    onWithoutPermitClick: () -> Unit,
    onSpecialCasesClick: () -> Unit,
    onDocumentosComplementariosClick: () -> Unit = {},
    onCourtsClick: () -> Unit = {},
    onAboutClick: () -> Unit = {}
) {
    val caseItems = listOf(
        CaseItem(CaseType.EXPIRED_VALIDITY, R.string.case_expired_validity, Color(0xFFDCEBFF)),
        CaseItem(CaseType.JUDICIAL_SUSPENSION, R.string.case_judicial_suspension, Color(0xFFFFF4CC)),
        CaseItem(CaseType.WITHOUT_PERMIT, R.string.case_without_permit, Color(0xFFFFE8D6)),
        CaseItem(CaseType.SPECIAL_CASES, R.string.case_special_cases, Color(0xFFE7E8EC))
    )

    fun handleCaseClick(caseType: CaseType) {
        when (caseType) {
            CaseType.EXPIRED_VALIDITY -> onExpiredValidityClick()
            CaseType.JUDICIAL_SUSPENSION -> onJudicialSuspensionClick()
            CaseType.WITHOUT_PERMIT -> onWithoutPermitClick()
            CaseType.SPECIAL_CASES -> onSpecialCasesClick()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val cardSpacing = 12.dp

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val cardMinHeight = (
                (maxHeight - cardSpacing * (caseItems.size - 1)) / caseItems.size
                ).coerceAtLeast(96.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(cardSpacing)
            ) {
                caseItems.forEach { caseItem ->
                    CaseCard(
                        title = stringResource(caseItem.titleRes),
                        backgroundColor = caseItem.backgroundColor,
                        minHeight = cardMinHeight,
                        onClick = { handleCaseClick(caseItem.type) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(2f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCourtsClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF40407A),
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Text(
                        text = stringResource(R.string.courts_action)
                    )
                }

                Button(
                    onClick = onDocumentosComplementariosClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF40407A),
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Text(
                        text = stringResource(R.string.case_documentos_complementarios)
                    )
                }
            }

            AboutIconButton(
                onClick = onAboutClick,
                modifier = Modifier.size(48.dp)
            )
        }
    }
}

/**
 * Botón de acceso al diálogo "Acerca de" con icono cargado desde assets.
 *
 * En modo preview usa un fallback a `ic_launcher_foreground` para evitar
 * dependencias de assets en tiempo de diseño.
 * Tamaño fijo de 48 dp (tamaño táctil estándar de Material).
 */
@Composable
private fun AboutIconButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val isInPreview = LocalInspectionMode.current
    val aboutIconBitmap = remember(isInPreview) {
        if (isInPreview) {
            null
        } else {
            runCatching {
                context.assets.open("icons/sobre_nosotros.png").use { inputStream ->
                    BitmapFactory.decodeStream(inputStream)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    IconButton(
        onClick = onClick,
        modifier = modifier
    ) {
        if (aboutIconBitmap != null) {
            Image(
                bitmap = aboutIconBitmap,
                contentDescription = stringResource(R.string.about_icon_content_description),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                contentScale = ContentScale.Fit
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = stringResource(R.string.about_icon_content_description),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                contentScale = ContentScale.Fit
            )
        }
    }
}

/**
 * Tarjeta clicable para representar una entrada de casuística.
 *
 * @param title Texto principal de la tarjeta
 * @param backgroundColor Color de fondo asociado al tipo de caso
 * @param minHeight Altura mínima que reparte el espacio disponible entre tarjetas
 * @param modifier Modificador de layout
 * @param onClick Acción al pulsar la tarjeta
 */
@Composable
private fun CaseCard(
    title: String,
    backgroundColor: Color,
    minHeight: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .heightIn(min = minHeight)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = backgroundColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/** Item de UI para mapear tipo de caso con título y color. */
private data class CaseItem(
    val type: CaseType,
    val titleRes: Int,
    val backgroundColor: Color
)

/** Tipos de caso soportados por la pantalla principal. */
private enum class CaseType {
    EXPIRED_VALIDITY,
    JUDICIAL_SUSPENSION,
    WITHOUT_PERMIT,
    SPECIAL_CASES
}

@Preview(showBackground = true, device = Devices.PIXEL_4)
@Composable
fun CasesScreenPreview() {
    SinCarnetTheme {
        CasesScreen(
            onExpiredValidityClick = {},
            onJudicialSuspensionClick = {},
            onWithoutPermitClick = {},
            onSpecialCasesClick = {},
            onDocumentosComplementariosClick = {}
        )
    }
}
