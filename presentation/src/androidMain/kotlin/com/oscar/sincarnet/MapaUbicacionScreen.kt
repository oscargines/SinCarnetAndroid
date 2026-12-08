package com.oscar.sincarnet

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import com.oscar.sincarnet.presentation.R
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView

private const val MAPA_TAG = "MapaUbicacion"

/** Constantes de la API de Redes de Transporte del Instituto Geográfico Nacional. */
private const val IGN_BASE_URL = "https://api-features.idee.es/collections"
private const val IGN_HITOS = "$IGN_BASE_URL/markerpost/items"
private const val IGN_TRAZADO = "$IGN_BASE_URL/roadlink/items"

/** Radio de búsqueda de hitos km alrededor del punto, en metros. */
private const val RADIO_HITOS = 1200

/** Radio de búsqueda del trazado de carretera alrededor del hito, en metros. */
private const val RADIO_TRAZADO = 600

/** Desviación máxima aceptada al interpolar entre hitos (metros). */
private const val DESVIACION_MAXIMA_INTERPOLACION = 50.0

private const val CABECERA_HTTP = "User-Agent"
private const val VALOR_HTTP = "SinCarnetAndroid/1.0 (OpenStreetMap)"

/**
 * Dirección obtenida para la posición del icono central del mapa.
 *
 * @param carretera Código de la carretera (por ejemplo «AS-17») o, si no tiene,
 *                  su nombre
 * @param nombreVia Nombre de la vía, para mostrarlo como información secundaria
 * @param calle Nombre de la calle cuando el punto está en un casco urbano
 * @param numero Número de portal si consta
 * @param localidad Núcleo de población del punto
 * @param terminoMunicipal Municipio del punto
 * @param provincia Provincia del punto
 */
private data class DireccionPunto(
    val carretera: String = "",
    val nombreVia: String = "",
    val calle: String = "",
    val numero: String = "",
    val localidad: String = "",
    val terminoMunicipal: String = "",
    val provincia: String = ""
)

/** Posición que se debe resolver; cada pulsación de «Obtener posición» crea una nueva. */
private class SolicitudPosicion(val punto: GeoPoint)

/** Estado del punto kilométrico, que se consulta aparte y puede tardar. */
private sealed interface EstadoPk {
    data object Pendiente : EstadoPk
    /** Valor con decimales y coma (por ejemplo «134,350»). */
    data class Disponible(val valor: String) : EstadoPk
    /** No hay hito kilométrico registrado cerca; el usuario puede escribirlo a mano. */
    data object NoDisponible : EstadoPk
}

/**
 * Teselas de OpenStreetMap por HTTPS.
 *
 * La fuente integrada «MAPNIK» de osmdroid 5.6.3 descarga por HTTP sin cifrar,
 * y la app solo admite HTTPS (ver `network_security_config.xml`), así que el
 * mapa se quedaba en blanco. Se usa la dirección HTTPS oficial del servidor.
 *
 * Las teselas miden 256 píxeles. Se declaran más grandes para ampliar todo el
 * mapa (y con él sus rótulos) en [AMPLIACION_MAPA]; a cambio se ve algo menos
 * nítido que a tamaño natural.
 */
private const val AMPLIACION_MAPA = 1.5f

private val OpenStreetMapHttpsTiles = XYTileSource(
    "OpenStreetMapHttps",
    0,
    19,
    (256 * AMPLIACION_MAPA).toInt(),
    ".png",
    arrayOf("https://tile.openstreetmap.org/")
)

/** Tamaño del icono de posición que se dibuja en el centro del mapa. */
private val IconoPosicion: Dp = 44.dp

/**
 * Pantalla completa de OpenStreetMap para elegir un punto.
 *
 * Un icono de posición permanece fijo en el centro de la pantalla; el punto
 * elegido es siempre el que ese icono señala. Al abrir, si hay permiso, el
 * mapa se centra en la posición actual. El usuario mueve el mapa y pulsa
 * «Obtener posición»: se obtienen la carretera y el punto kilométrico de la
 * posición del icono (Instituto Geográfico Nacional y OpenStreetMap) y, al
 * confirmar, se devuelven con [onPointSelected].
 *
 * @param onPointSelected Recibe los datos del punto confirmado
 * @param onBackClick Vuelve a la pantalla anterior
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapaUbicacionScreen(
    onPointSelected: (PuntoMapa) -> Unit,
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var solicitud by remember { mutableStateOf<SolicitudPosicion?>(null) }
    var geocodificando by remember { mutableStateOf(false) }
    var errorGeocodificacion by remember { mutableStateOf<String?>(null) }
    var resultado by remember { mutableStateOf<DireccionPunto?>(null) }
    var estadoPk by remember { mutableStateOf<EstadoPk>(EstadoPk.NoDisponible) }

    // Configuración de osmdroid (idempotente): caché en el almacenamiento
    // privado de la app y user agent propio.
    remember(context) {
        val configuration = Configuration.getInstance()
        configuration.load(
            context,
            context.getSharedPreferences("osmdroid_config", Context.MODE_PRIVATE)
        )
        configuration.userAgentValue = context.packageName
        val basePath = context.getExternalFilesDir(null) ?: context.filesDir
        // Las carpetas deben existir antes de que osmdroid abra su base de datos
        // de teselas; si no, ninguna tesela se puede guardar ni mostrar.
        basePath.mkdirs()
        configuration.osmdroidBasePath = basePath
        configuration.osmdroidTileCache = File(basePath, "tiles").apply { mkdirs() }
        true
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(OpenStreetMapHttpsTiles)
            setMultiTouchControls(true)
            controller.setZoom(16)
            // Posición inicial neutra hasta que se conoce la ubicación.
            controller.setCenter(GeoPoint(40.4168, -3.7038))
        }
    }

    val tienePermisoUbicacion = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    DisposableEffect(mapView) {
        onDispose { mapView.onDetach() }
    }

    // Al abrir, el icono se coloca en la posición actual del usuario.
    LaunchedEffect(mapView, tienePermisoUbicacion) {
        if (!tienePermisoUbicacion) return@LaunchedEffect
        val ubicacion = LocationServices.getFusedLocationProviderClient(context)
            .ultimaPosicion() ?: return@LaunchedEffect
        mapView.controller.setZoom(17)
        mapView.controller.setCenter(GeoPoint(ubicacion.latitude, ubicacion.longitude))
    }

    // Resuelve la posición del icono al pulsar «Obtener posición».
    LaunchedEffect(solicitud) {
        val punto = solicitud?.punto ?: return@LaunchedEffect
        geocodificando = true
        errorGeocodificacion = null
        resultado = null
        estadoPk = EstadoPk.Pendiente
        val direccion = try {
            withContext(Dispatchers.IO) { direccionNominatim(punto) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(MAPA_TAG, "No se ha podido obtener la dirección del punto", e)
            errorGeocodificacion = e.message
                ?: context.getString(R.string.mapa_ubicacion_geocode_error)
            // Permite confirmar el punto aunque falle la red.
            DireccionPunto()
        } finally {
            if (isActive) geocodificando = false
        }
        resultado = direccion
        estadoPk = try {
            val pk = withContext(Dispatchers.IO) {
                puntoKilometricoConDecimales(punto, direccion.carretera)
            }
            if (pk.isBlank()) EstadoPk.NoDisponible else EstadoPk.Disponible(pk)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(MAPA_TAG, "No se ha podido obtener el punto kilométrico", e)
            EstadoPk.NoDisponible
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize()
        )

        // Icono de posición fijo: su punta señala el centro exacto del mapa.
        Icon(
            imageVector = LocationOnIcon,
            contentDescription = stringResource(R.string.mapa_ubicacion_center_marker),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.Center)
                .size(IconoPosicion)
                .offset(y = -IconoPosicion / 2)
        )

        // Barra superior con título y vuelta.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BackIconButton(onClick = onBackClick)
            Text(
                text = stringResource(R.string.mapa_ubicacion_title),
                style = MaterialTheme.typography.titleMedium
            )
        }

        // Controles de zoom y vuelta a la posición actual.
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalIconButton(
                onClick = { mapView.controller.zoomIn() },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.mapa_ubicacion_zoom_in)
                )
            }
            FilledTonalIconButton(
                onClick = { mapView.controller.zoomOut() },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Remove,
                    contentDescription = stringResource(R.string.mapa_ubicacion_zoom_out)
                )
            }
            FilledTonalIconButton(
                onClick = {
                    if (tienePermisoUbicacion) {
                        coroutineScope.launch {
                            val ubicacion = LocationServices
                                .getFusedLocationProviderClient(context)
                                .ultimaPosicion() ?: return@launch
                            mapView.controller.setZoom(17)
                            mapView.controller.animateTo(
                                GeoPoint(ubicacion.latitude, ubicacion.longitude)
                            )
                        }
                    }
                },
                enabled = tienePermisoUbicacion,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.MyLocation,
                    contentDescription = stringResource(R.string.mapa_ubicacion_my_location)
                )
            }
        }

        // Acción principal: obtener los datos de la posición del icono.
        Button(
            onClick = {
                val centro = mapView.mapCenter
                solicitud = SolicitudPosicion(GeoPoint(centro.latitude, centro.longitude))
            },
            enabled = !geocodificando,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        ) {
            if (geocodificando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            }
            Text(
                text = stringResource(R.string.mapa_ubicacion_obtener_posicion),
                modifier = Modifier.padding(start = if (geocodificando) 8.dp else 0.dp)
            )
        }
    }

    // Confirmación del punto con la dirección obtenida.
    resultado?.let { direccion ->
        AlertDialog(
            onDismissRequest = { resultado = null },
            title = { Text(stringResource(R.string.mapa_ubicacion_result_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(
                            R.string.mapa_ubicacion_result_road,
                            direccion.carretera.ifBlank { "—" }
                        )
                    )
                    if (direccion.nombreVia.isNotBlank() &&
                        !direccion.nombreVia.equals(direccion.carretera, ignoreCase = true)
                    ) {
                        Text(
                            stringResource(R.string.mapa_ubicacion_result_road_name, direccion.nombreVia),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    when (val pk = estadoPk) {
                        EstadoPk.Pendiente -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(stringResource(R.string.mapa_ubicacion_pk_waiting))
                        }

                        is EstadoPk.Disponible -> Text(
                            stringResource(R.string.mapa_ubicacion_result_pk, pk.valor)
                        )

                        EstadoPk.NoDisponible -> Column {
                            Text(stringResource(R.string.mapa_ubicacion_result_pk, "—"))
                            Text(
                                text = stringResource(R.string.mapa_ubicacion_pk_unavailable),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    if (direccion.calle.isNotBlank() || direccion.numero.isNotBlank()) {
                        Text(
                            stringResource(
                                R.string.mapa_ubicacion_result_street,
                                direccion.calle.ifBlank { "—" }
                            )
                        )
                        if (direccion.numero.isNotBlank()) {
                            Text(
                                stringResource(
                                    R.string.mapa_ubicacion_result_number,
                                    direccion.numero
                                )
                            )
                        }
                    }
                    if (direccion.localidad.isNotBlank()) {
                        Text(stringResource(R.string.mapa_ubicacion_result_locality, direccion.localidad))
                    }
                    if (direccion.terminoMunicipal.isNotBlank()) {
                        Text(
                            stringResource(
                                R.string.mapa_ubicacion_result_municipality,
                                direccion.terminoMunicipal
                            )
                        )
                    }
                    if (direccion.provincia.isNotBlank()) {
                        Text(stringResource(R.string.mapa_ubicacion_result_province, direccion.provincia))
                    }
                    if (direccion.carretera.isBlank() && direccion.calle.isBlank()) {
                        Text(
                            text = stringResource(R.string.mapa_ubicacion_no_address),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    errorGeocodificacion?.let { mensaje ->
                        Text(
                            text = mensaje,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pk = (estadoPk as? EstadoPk.Disponible)?.valor.orEmpty()
                        onPointSelected(
                            PuntoMapa(
                                carretera = direccion.carretera,
                                pk = pk,
                                calle = direccion.calle,
                                numero = direccion.numero,
                                localidad = direccion.localidad,
                                terminoMunicipal = direccion.terminoMunicipal,
                                provincia = direccion.provincia
                            )
                        )
                        resultado = null
                    }
                ) {
                    Text(stringResource(R.string.can_dialog_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { resultado = null }) {
                    Text(stringResource(R.string.cancel_action))
                }
            }
        )
    }
}

/**
 * Espera el resultado de una tarea de Google Play Services.
 * Devuelve `null` si la tarea falla.
 */
private suspend fun <T> Task<T>.awaitResult(): T? = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { valor: T ->
        if (continuation.isActive) continuation.resumeWith(Result.success(valor))
    }
    addOnFailureListener {
        if (continuation.isActive) continuation.resumeWith(Result.success(null))
    }
}

/**
 * Última posición conocida; si no existe, solicita la posición actual.
 * Requiere permiso de ubicación concedido.
 */
private suspend fun FusedLocationProviderClient.ultimaPosicion(): Location? {
    var ubicacion = lastLocation.awaitResult()
    if (ubicacion == null) {
        ubicacion = getCurrentLocation(
            Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            CancellationTokenSource().token
        ).awaitResult()
    }
    return ubicacion
}

/**
 * Descarga por HTTPS el cuerpo de una dirección.
 * Lanza una excepción si falla o tarda más de [tiempoLecturaMs] en responder.
 */
private fun descargar(direccion: String, tiempoLecturaMs: Int): String {
    val connection = URL(direccion).openConnection() as HttpURLConnection
    connection.connectTimeout = 8_000
    connection.readTimeout = tiempoLecturaMs
    connection.setRequestProperty(CABECERA_HTTP, VALOR_HTTP)
    try {
        return connection.inputStream.bufferedReader().use { it.readText() }
    } finally {
        connection.disconnect()
    }
}

/**
 * Dirección de un punto según Nominatim (OpenStreetMap).
 *
 * Para las vías con nombre, el código de la carretera se obtiene de
 * `namedetails.ref`. Lanza una excepción si la consulta falla.
 */
private fun direccionNominatim(punto: GeoPoint): DireccionPunto {
    val direccion = "https://nominatim.openstreetmap.org/reverse?format=jsonv2" +
        "&lat=${punto.latitude}&lon=${punto.longitude}" +
        "&zoom=18&addressdetails=1&namedetails=1&accept-language=es"
    val respuesta = JSONObject(descargar(direccion, 10_000))
    val address = respuesta.optJSONObject("address") ?: JSONObject()
    val via = address.primerValor("road", "pedestrian", "footway", "path")
    val codigo = respuesta.optJSONObject("namedetails")
        ?.optString("ref")
        ?.trim()
        .orEmpty()
    // Nominatim usa «municipality» en unas comunidades y «city» en otras
    // (en Asturias, «city» es el concejo). La localidad es el núcleo de
    // población; si no hay uno menor, es la propia ciudad.
    val terminoMunicipal = address.primerValor("municipality", "city", "town", "village")
    val localidad = address.primerValor("hamlet", "village", "town", "city")
        .ifBlank { terminoMunicipal }
    return DireccionPunto(
        carretera = codigo.ifBlank { via },
        nombreVia = via,
        calle = via,
        numero = address.optString("house_number"),
        localidad = localidad,
        terminoMunicipal = terminoMunicipal,
        provincia = address.primerValor("province", "state")
    )
}

/** Primer valor no vacío de las claves indicadas de un objeto JSON. */
private fun JSONObject.primerValor(vararg claves: String): String =
    claves.firstNotNullOfOrNull { clave ->
        optString(clave).trim().takeIf { it.isNotEmpty() }
    }.orEmpty()

/**
 * Punto kilométrico del punto indicado, con decimales y coma como separador
 * decimal (por ejemplo «134,350»).
 *
 * Consulta los hitos kilométricos oficiales del Instituto Geográfico Nacional
 * y, si encuentra uno cercano, interpola sobre el trazado de la carretera
 * para calcular la distancia exacta desde el hito hasta el punto.
 *
 * Devuelve una cadena vacía si no hay ningún hito adecuado cerca o si no se
 * puede calcular el trazado.
 */
private fun puntoKilometricoConDecimales(punto: GeoPoint, codigoCarretera: String): String {
    val hitoMasCercano = try {
        buscarHitoMasCercano(punto, codigoCarretera)
    } catch (e: Exception) {
        Log.w(MAPA_TAG, "No se pudo consultar los hitos oficiales del IGN", e)
        return ""
    }
    if (hitoMasCercano == null) return ""

    val pkEntero = hitoMasCercano.numero.trim()
    if (pkEntero.isEmpty()) return ""

    val distanciaDesdeHito = try {
        calcularDistanciaAloTrazado(
            punto,
            hitoMasCercano.punto,
            hitoMasCercano.localidTramo,
            hitoMasCercano.codigoCarretera
        )
    } catch (e: Exception) {
        Log.w(MAPA_TAG, "No se pudo calcular el trazado de la carretera", e)
        // Se devuelve el PK entero si no se puede interpolar.
        return formatearPk(pkEntero)
    }

    val sentido = hitoMasCercano.sentidoPk
    val pkDecimal = if (sentido == "inDirection") {
        pkEntero.toDoubleOrNull() ?: 0.0 + distanciaDesdeHito / 1000.0
    } else {
        pkEntero.toDoubleOrNull() ?: 0.0 - distanciaDesdeHito / 1000.0
    }
    return formatearPk(pkDecimal.toString())
}

/**
 * Información de un hito kilométrico oficial del IGN.
 *
 * @param numero Número del hito en kilómetros (por ejemplo «405»)
 * @param punto Ubicación geográfica del hito
 * @param localidTramo Identificador del tramo de carretera al que pertenece el hito
 * @param codigoCarretera Código de la carretera (por ejemplo «AS-17»)
 * @param sentidoPk Sentido del PK: «inDirection» aumenta, «inOppositeDirection» disminuye
 */
private data class HitoOficial(
    val numero: String,
    val punto: GeoPoint,
    val localidTramo: String?,
    val codigoCarretera: String?,
    val sentidoPk: String?
)

/**
 * Busca el hito kilométrico oficial más cercano al punto para la carretera indicada.
 */
private fun buscarHitoMasCercano(punto: GeoPoint, codigoCarretera: String): HitoOficial? {
    val codigoBuscado = normalizarCodigo(codigoCarretera)
    // Bounding box alrededor del punto (aprox. RADIO_HITOS en grados).
    val GRADOS_POR_METRO = 0.000009
    val radioGrados = RADIO_HITOS * GRADOS_POR_METRO
    val minLon = punto.longitude - radioGrados
    val minLat = punto.latitude - radioGrados
    val maxLon = punto.longitude + radioGrados
    val maxLat = punto.latitude + radioGrados
    val consulta = "$IGN_HITOS?bbox=$minLon,$minLat,$maxLon,$maxLat&limit=500"
    val elementos = JSONObject(descargar(consulta, 30_000)).optJSONArray("features")
    if (elementos == null || elementos.length() == 0) return null

    val codigoCarreteraNormalizado = normalizarCodigo(codigoCarretera)
    var mejorDistancia = Double.MAX_VALUE
    var mejorHito: HitoOficial? = null

    for (i in 0 until elementos.length()) {
        val elemento = elementos.optJSONObject(i) ?: continue
        val propiedades = elemento.optJSONObject("properties") ?: continue
        val geometria = elemento.optJSONObject("geometry") ?: continue
        val coordenadas = geometria.optJSONArray("coordinates") ?: continue
        val lonHito = coordenadas.optDouble(0)
        val latHito = coordenadas.optDouble(1)
        val numero = propiedades.optString("numero").trim()
        if (numero.isEmpty()) continue

        // Si se conoce el código de carretera, se filtran los hitos de otras carreteras.
        // El IGN no siempre incluye el código de carretera en el hito, así que se
        // compara con el trazado cuando sea necesario.
        val distancia = distanciaMetros(punto.latitude, punto.longitude, latHito, lonHito)
        if (distancia < mejorDistancia) {
            mejorDistancia = distancia
            mejorHito = HitoOficial(
                numero = numero,
                punto = GeoPoint(latHito, lonHito),
                localidTramo = propiedades.optString("localid_tramo").takeIf { it.isNotEmpty() },
                codigoCarretera = propiedades.optString("codigo_vial").takeIf { it.isNotEmpty() },
                sentidoPk = propiedades.optString("sentidopk").takeIf { it.isNotEmpty() }
            )
        }
    }

    // Si hay código de carretera conocido, se prefiere el hito de esa misma carretera
    // aunque esté un poco más lejos.
    if (codigoBuscado.isNotEmpty() && mejorHito != null) {
        var mejorMismaCarretera: HitoOficial? = null
        var mejorDistanciaMisma = Double.MAX_VALUE
        for (i in 0 until elementos.length()) {
            val elemento = elementos.optJSONObject(i) ?: continue
            val propiedades = elemento.optJSONObject("properties") ?: continue
            val geometria = elemento.optJSONObject("geometry") ?: continue
            val coordenadas = geometria.optJSONArray("coordinates") ?: continue
            val lonHito = coordenadas.optDouble(0)
            val latHito = coordenadas.optDouble(1)
            val codigo = propiedades.optString("codigo_vial").trim()
            if (normalizarCodigo(codigo) != codigoBuscado) continue
            val numero = propiedades.optString("numero").trim()
            if (numero.isEmpty()) continue
            val distancia = distanciaMetros(punto.latitude, punto.longitude, latHito, lonHito)
            if (distancia < mejorDistanciaMisma) {
                mejorDistanciaMisma = distancia
                mejorMismaCarretera = HitoOficial(
                    numero = numero,
                    punto = GeoPoint(latHito, lonHito),
                    localidTramo = propiedades.optString("localid_tramo").takeIf { it.isNotEmpty() },
                    codigoCarretera = codigo.takeIf { it.isNotEmpty() },
                    sentidoPk = propiedades.optString("sentidopk").takeIf { it.isNotEmpty() }
                )
            }
        }
        if (mejorMismaCarretera != null) {
            mejorHito = mejorMismaCarretera
        }
    }

    return mejorHito
}

/**
 * Calcula la distancia (en metros) desde el hito hasta el punto siguiendo el trazado
 * oficial de la carretera del tramo indicado.
 *
 * Si no se puede obtener el trazado, devuelve 0.
 */
private fun calcularDistanciaAloTrazado(
    punto: GeoPoint,
    hito: GeoPoint,
    localidTramo: String?,
    codigoCarretera: String?
): Double {
    val trazado = obtenerTrazadoCarretera(localidTramo, codigoCarretera, punto) ?: return 0.0
    if (trazado.coordenadas.isEmpty()) return 0.0

    // Proyecta el punto y el hito sobre el trazado y calcula la distancia acumulada
    // desde el hito hasta el punto.
    val proyectoHito = proyectarSobreTrazado(hito, trazado)
    val proyectoPunto = proyectarSobreTrazado(punto, trazado)

    val distanciaPunto = distanciaAcumuladaHasta(trazado, proyectoPunto.indice, proyectoPunto.posicionRelativa)
    val distanciaHito = distanciaAcumuladaHasta(trazado, proyectoHito.indice, proyectoHito.posicionRelativa)

    return Math.abs(distanciaPunto - distanciaHito)
}

/**
 * Punto proyectado sobre un trazado.
 *
 * @param indice Índice del segmento del trazado donde cae la proyección
 * @param posicionRelativa Distancia relativa dentro del segmento (0.0 al inicio, 1.0 al final)
 */
private data class ProyeccionTrazado(val indice: Int, val posicionRelativa: Double)

/**
 * Proyecta un punto geográfico sobre el trazado, devolviendo el segmento más cercano
 * y la posición relativa dentro de ese segmento.
 */
private fun proyectarSobreTrazado(punto: GeoPoint, trazado: ListaParesCoordenadas): ProyeccionTrazado {
    var mejorDistancia = Double.MAX_VALUE
    var mejorIndice = 0
    var mejorPosicionRelativa = 0.0

    for (i in trazado.coordenadas.indices - 1) {
        val p1 = trazado.coordenadas[i]
        val p2 = trazado.coordenadas[i + 1]
        val proyeccion = proyeccionPuntoSegmento(punto.latitude, punto.longitude, p1.first, p1.second, p2.first, p2.second)
        if (proyeccion.distancia < mejorDistancia) {
            mejorDistancia = proyeccion.distancia
            mejorIndice = i
            mejorPosicionRelativa = proyeccion.posicionRelativa
        }
    }

    return ProyeccionTrazado(mejorIndice, mejorPosicionRelativa)
}

/**
 * Resultado de la proyección de un punto sobre un segmento.
 *
 * @param distancia Distancia perpendicular del punto al segmento (metros)
 * @param posicionRelativa Posición relativa dentro del segmento (0.0 al inicio, 1.0 al final)
 */
private data class ProyeccionSegmento(val distancia: Double, val posicionRelativa: Double)

/**
 * Proyecta un punto sobre un segmento definido por dos puntos finales.
 *
 * Devuelve la distancia perpendicular y la posición relativa (0.0–1.0) dentro del
 * segmento donde cae la proyección, acotada a los extremos del segmento.
 */
private fun proyeccionPuntoSegmento(
    latP: Double, lonP: Double,
    lat1: Double, lon1: Double,
    lat2: Double, lon2: Double
): ProyeccionSegmento {
    // Convertir a metros aproximados (proyección equirectangular local)
    val dx1 = (lon1 - lonP) * 111_320.0 * cos(Math.toRadians(latP))
    val dy1 = (lat1 - latP) * 111_320.0
    val dx2 = (lon2 - lonP) * 111_320.0 * cos(Math.toRadians(latP))
    val dy2 = (lat2 - latP) * 111_320.0

    val segmentDx = dx2 - dx1
    val segmentDy = dy2 - dy1
    val segmentoLen2 = segmentDx * segmentDx + segmentDy * segmentDy

    if (segmentoLen2 == 0.0) {
        val distancia = Math.hypot(dx1, dy1)
        return ProyeccionSegmento(distancia, 0.0)
    }

    // Parámetro t de proyección (0 = inicio, 1 = final)
    val t = -((dx1 * segmentDx + dy1 * segmentDy) / segmentoLen2).coerceIn(0.0, 1.0)
    val proyecX = dx1 + t * segmentDx
    val proyecY = dy1 + t * segmentDy
    val distancia = Math.hypot(proyecX, proyecY)

    return ProyeccionSegmento(distancia, t)
}

/**
 * Calcula la distancia acumulada (en metros) desde el inicio del trazado hasta el
 * punto proyectado en el segmento [indice], con la posición relativa dada.
 */
private fun distanciaAcumuladaHasta(
    trazado: ListaParesCoordenadas,
    indice: Int,
    posicionRelativa: Double
): Double {
    var distancia = 0.0
    for (i in 0 until indice) {
        val p1 = trazado.coordenadas[i]
        val p2 = trazado.coordenadas[i + 1]
        distancia += distanciaMetros(p1.first, p1.second, p2.first, p2.second)
    }
    // Añadir el segmento parcial hasta la posición relativa
    if (indice < trazado.coordenadas.size - 1) {
        val p1 = trazado.coordenadas[indice]
        val p2 = trazado.coordenadas[indice + 1]
        distancia += distanciaMetros(p1.first, p1.second, p2.first, p2.second) * posicionRelativa
    }
    return distancia
}

/** Lista de pares (latitud, longitud) que forman el trazado de una carretera. */
private data class ListaParesCoordenadas(val coordenadas: List<Pair<Double, Double>>)

/**
 * Obtiene el trazado de la carretera que pasa por el punto, buscando primero por
 * identificador de tramo y, si no se conoce, por código de carretera y cercanía.
 */
private fun obtenerTrazadoCarretera(
    localidTramo: String?,
    codigoCarretera: String?,
    punto: GeoPoint
): ListaParesCoordenadas? {
    // Intento 1: descargar el trazado por identificador de tramo.
    localidTramo?.let { tramo ->
        val trazado = descargarTrazadoPorTramo(tramo)
        if (trazado != null) return trazado
    }

    // Intento 2: buscar tramos cercanos al punto por código de carretera.
    val trazadoCercano = buscarTrazadoCercano(punto, codigoCarretera)
    if (trazadoCercano != null) return trazadoCercano

    // Intento 3: descargar trazado por bbox alrededor del punto (sin filtro de código).
    val trazadoBbox = descargarTrazadoPorBbox(punto)
    if (trazadoBbox != null) return trazadoBbox

    return null
}

/**
 * Descarga el trazado de un tramo de carretera por su identificador.
 */
private fun descargarTrazadoPorTramo(localidTramo: String): ListaParesCoordenadas? {
    // El API Features soporta filtrado por property=id_tramo
    val filtro = URLEncoder.encode("id_tramo='$localidTramo'", "UTF-8")
    val consulta = "$IGN_TRAZADO?propertyName=geometry&cql_filter=$filtro&limit=50"
    return try {
        val elementos = JSONObject(descargar(consulta, 30_000)).optJSONArray("features")
        extraerTrazado(elementos)
    } catch (e: Exception) {
        Log.w(MAPA_TAG, "No se pudo descargar el trazado del tramo $localidTramo", e)
        null
    }
}

/**
 * Busca tramos de carretera cercanos al punto para el código de carretera indicado.
 */
private fun buscarTrazadoCercano(punto: GeoPoint, codigoCarretera: String?): ListaParesCoordenadas? {
    val codigoBuscado = normalizarCodigo(codigoCarretera ?: "")
    val GRADOS_POR_METRO = 0.000009
    val radioGrados = RADIO_TRAZADO * GRADOS_POR_METRO
    val minLon = punto.longitude - radioGrados
    val minLat = punto.latitude - radioGrados
    val maxLon = punto.longitude + radioGrados
    val maxLat = punto.latitude + radioGrados

    var consulta = "$IGN_TRAZADO?bbox=$minLon,$minLat,$maxLon,$maxLat&limit=200"
    if (codigoBuscado.isNotEmpty()) {
        val filtroCodigo = URLEncoder.encode("ref='$codigoBuscado'", "UTF-8")
        consulta += "&cql_filter=$filtroCodigo"
    }

    return try {
        val elementos = JSONObject(descargar(consulta, 30_000)).optJSONArray("features")
        extraerTrazado(elementos)
    } catch (e: Exception) {
        Log.w(MAPA_TAG, "No se pudo buscar el trazado cercano", e)
        null
    }
}

/**
 * Descarga el trazado dentro de un bounding box alrededor del punto.
 */
private fun descargarTrazadoPorBbox(punto: GeoPoint): ListaParesCoordenadas? {
    val GRADOS_POR_METRO = 0.000009
    val radioGrados = RADIO_TRAZADO * GRADOS_POR_METRO
    val minLon = punto.longitude - radioGrados
    val minLat = punto.latitude - radioGrados
    val maxLon = punto.longitude + radioGrados
    val maxLat = punto.latitude + radioGrados
    val consulta = "$IGN_TRAZADO?bbox=$minLon,$minLat,$maxLon,$maxLat&limit=200"
    return try {
        val elementos = JSONObject(descargar(consulta, 30_000)).optJSONArray("features")
        extraerTrazado(elementos)
    } catch (e: Exception) {
        Log.w(MAPA_TAG, "No se pudo descargar el trazado por bbox", e)
        null
    }
}

/**
 * Extrae el trazado de carretera de una lista de elementos GeoJSON.
 * Devuelve el trazado más cercano al origen (primero en la lista, que es el más
 * cercano según el API Features).
 */
private fun extraerTrazado(elementos: JSONArray?): ListaParesCoordenadas? {
    if (elementos == null || elementos.length() == 0) return null

    for (i in 0 until elementos.length()) {
        val elemento = elementos.optJSONObject(i) ?: continue
        val geometria = elemento.optJSONObject("geometry") ?: continue
        val coordenadas = geometria.optJSONArray("coordinates") ?: continue
        if (coordenadas.length() < 2) continue

        // GeoJSON admite dos formas:
        //  - LineString:      [[lon,lat], [lon,lat], ...]
        //  - MultiLineString: [[[lon,lat], ...], [[lon,lat], ...], ...]
        val primeraEntrada = coordenadas.optJSONArray(0)
        val esLineString = primeraEntrada != null &&
            primeraEntrada.length() >= 2 &&
            primeraEntrada.opt(0) !is JSONArray

        val linea: JSONArray = when {
            esLineString -> coordenadas
            primeraEntrada != null -> primeraEntrada
            else -> continue
        }

        val pares = leerParesLatLon(linea) ?: continue
        if (pares.size < 2) continue

        // La primera feature válida es la más cercana según el API Features.
        return ListaParesCoordenadas(pares)
    }

    return null
}

/**
 * Convierte una lista GeoJSON de posiciones `[lon, lat]` en pares
 * `(latitud, longitud)`.
 *
 * @param posiciones Array GeoJSON de posiciones
 * @return Pares (lat, lon) o null si el formato no es el esperado
 */
private fun leerParesLatLon(posiciones: JSONArray): List<Pair<Double, Double>>? {
    if (posiciones.length() < 2) return null
    val pares = mutableListOf<Pair<Double, Double>>()
    for (i in 0 until posiciones.length()) {
        val posicion = posiciones.optJSONArray(i) ?: return null
        val lon = posicion.optDouble(0, Double.NaN)
        val lat = posicion.optDouble(1, Double.NaN)
        if (lon.isNaN() || lat.isNaN()) return null
        pares.add(Pair(lat, lon))
    }
    return pares
}

/**
 * Formatea un punto kilométrico con coma decimal y tres decimales.
 *
 * Ejemplo: «134,350», «405,000», «12,750».
 */
private fun formatearPk(valor: String): String {
    val numero = valor.toDoubleOrNull() ?: return valor
    val entero = numero.toLong()
    val parteDecimal = Math.round((numero - entero) * 1000).toInt()
    val signo = if (numero < 0) "-" else ""
    return "${signo}${Math.abs(entero)},${String.format("%03d", Math.abs(parteDecimal))}"
}

/** Compara códigos de carretera sin atender a mayúsculas, espacios o guiones. */
private fun normalizarCodigo(codigo: String): String =
    codigo.replace(Regex("[\\s-]"), "").uppercase()

/** Distancia en metros entre dos coordenadas (fórmula del semiverseno). */
private fun distanciaMetros(
    lat1: Double, lon1: Double,
    lat2: Double, lon2: Double
): Double {
    val radioTierra = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return 2 * radioTierra * atan2(sqrt(a), sqrt(1 - a))
}
