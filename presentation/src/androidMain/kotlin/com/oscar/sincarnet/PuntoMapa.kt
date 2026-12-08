package com.oscar.sincarnet

/**
 * Datos de lugar obtenidos al elegir un punto en el mapa de OpenStreetMap.
 *
 * @param carretera Código de la carretera (por ejemplo «AS-17») o su nombre
 * @param pk Punto kilométrico, si hay un hito registrado cerca del punto
 * @param calle Nombre de la vía cuando el punto está en un casco urbano
 * @param numero Número de portal si consta
 * @param localidad Núcleo de población del punto
 * @param terminoMunicipal Municipio del punto
 * @param provincia Provincia del punto
 */
data class PuntoMapa(
    val carretera: String = "",
    val pk: String = "",
    val calle: String = "",
    val numero: String = "",
    val localidad: String = "",
    val terminoMunicipal: String = "",
    val provincia: String = ""
)

/**
 * Traslado de un [PuntoMapa] desde la pantalla del mapa hasta la de datos.
 *
 * Se usa el estado guardado de la pantalla de datos, que solo admite tipos
 * simples, así que los campos viajan empaquetados en una única cadena.
 */
internal object ResultadoPuntoMapa {

    /** Clave con la que la pantalla del mapa entrega el punto a la pantalla de datos. */
    const val CLAVE = "mapa_ubicacion_resultado"

    // Carácter de control que no aparece en los nombres de vías ni de lugares.
    private const val SEPARADOR = "\u001F"

    /** Valor que queda en la clave una vez leído el punto, para no procesarlo dos veces. */
    const val LEIDO = ""

    fun empaquetar(punto: PuntoMapa): String = listOf(
        punto.carretera,
        punto.pk,
        punto.calle,
        punto.numero,
        punto.localidad,
        punto.terminoMunicipal,
        punto.provincia
    ).joinToString(SEPARADOR)

    fun desempaquetar(valor: String): PuntoMapa {
        val campos = valor.split(SEPARADOR)
        fun campo(indice: Int): String = campos.getOrNull(indice).orEmpty()
        return PuntoMapa(
            carretera = campo(0),
            pk = campo(1),
            calle = campo(2),
            numero = campo(3),
            localidad = campo(4),
            terminoMunicipal = campo(5),
            provincia = campo(6)
        )
    }
}
