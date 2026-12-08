package com.oscar.sincarnet

import org.junit.Assert.assertEquals
import org.junit.Test

class ResultadoPuntoMapaTest {

    @Test
    fun empaquetarYDesempaquetarConservaTodosLosCampos() {
        val punto = PuntoMapa(
            carretera = "AS-17",
            pk = "22",
            calle = "Carretera Avilés-Riaño",
            numero = "4",
            localidad = "Versalles",
            terminoMunicipal = "Avilés",
            provincia = "Asturias"
        )

        assertEquals(punto, ResultadoPuntoMapa.desempaquetar(ResultadoPuntoMapa.empaquetar(punto)))
    }

    @Test
    fun desempaquetarUnaCadenaVaciaDaUnPuntoSinDatos() {
        assertEquals(PuntoMapa(), ResultadoPuntoMapa.desempaquetar(ResultadoPuntoMapa.LEIDO))
    }

    @Test
    fun desempaquetarToleraUnValorConMenosCampos() {
        val punto = ResultadoPuntoMapa.desempaquetar("AS-17")

        assertEquals("AS-17", punto.carretera)
        assertEquals("", punto.pk)
        assertEquals("", punto.provincia)
    }
}
