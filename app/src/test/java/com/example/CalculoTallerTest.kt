package com.example

import com.example.data.backup.ExportImportManager
import com.example.data.network.ElToqueClient
import com.example.data.preferences.ConfiguracionTaller
import com.example.data.preferences.TipoTasaElToque
import com.example.domain.CalculoTaller
import com.example.domain.FechaUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CalculoTallerTest {

    @Test
    fun `dias laborables noviembre 2026 excluye 5 domingos`() {
        // Noviembre 2026 tiene 30 días y 5 domingos (1, 8, 15, 22, 29) -> 25 días laborables
        val dias = FechaUtil.calcularDiasLaborablesSinDomingos(2026, 11)
        assertEquals(25, dias)
    }

    @Test
    fun `calculo desglose aplica formula de alquiler diario dividido entre tecnicos activos`() {
        val res = CalculoTaller.calcularDesglose(
            CalculoTaller.ParametrosCalculo(
                fechaIso = "2026-11-25",
                tecnico = "Juan",
                ingresoCup = 12000.0,
                tasaUsd = 320.0,
                alquilerMensualUsd = 100.0,
                diasLaborablesMes = 25,
                numTecnicosDia = 2, // 1 técnico faltó: el alquiler diario (4 USD = 1280 CUP) se divide entre 2
                reservaPct = 10,
                salarioPct = 30,
                gananciaPct = 60,
                noPermitirNegativos = false
            )
        )

        // alquilerDiarioTallerUsd = 100 / 25 = 4.0 USD -> 1280 CUP
        assertEquals(4.0, res.alquilerDiarioTallerUsd, 0.001)
        assertEquals(1280.0, res.alquilerDiarioTallerCup, 0.001)
        // aporteDiarioCup = 1280 / 2 = 640 CUP (2.0 USD)
        assertEquals(2.0, res.aporteDiarioUsd, 0.001)
        assertEquals(640.0, res.aporteDiarioCup, 0.001)
        // restante = 12000 - 640 = 11360 CUP
        assertEquals(11360.0, res.restanteCup, 0.001)
        // 10% = 1136, 30% = 3408, 60% = 6816
        assertEquals(1136.0, res.reservaCup, 0.001)
        assertEquals(3408.0, res.salarioCup, 0.001)
        assertEquals(6816.0, res.gananciaCup, 0.001)
        assertFalse(res.esRestanteNegativo)
    }

    @Test
    fun `restante negativo se conserva por defecto y se fuerza a cero solo con toggle`() {
        val base = CalculoTaller.ParametrosCalculo(
            fechaIso = "2026-11-25",
            tecnico = "Pedro",
            ingresoCup = 200.0,
            tasaUsd = 320.0,
            alquilerMensualUsd = 100.0,
            diasLaborablesMes = 25,
            numTecnicosDia = 2, // aporte = 640 CUP -> restante = -440 CUP
            reservaPct = 10,
            salarioPct = 30,
            gananciaPct = 60,
            noPermitirNegativos = false
        )

        val conNegativo = CalculoTaller.calcularDesglose(base)
        assertTrue(conNegativo.esRestanteNegativo)
        assertFalse(conNegativo.fueLimitadoACero)
        assertEquals(-440.0, conNegativo.restanteCup, 0.001)
        assertEquals(-44.0, conNegativo.reservaCup, 0.001)

        val limitadoACero = CalculoTaller.calcularDesglose(base.copy(noPermitirNegativos = true))
        assertTrue(limitadoACero.esRestanteNegativo)
        assertTrue(limitadoACero.fueLimitadoACero)
        assertEquals(-440.0, limitadoACero.restanteRealCup, 0.001)
        assertEquals(0.0, limitadoACero.restanteCup, 0.001)
        assertEquals(0.0, limitadoACero.gananciaCup, 0.001)
    }

    @Test
    fun `parseo flexible de respuesta El Toque soporta tasas y rates`() {
        val jsonClasico = """{"tasas":{"USD":325.0,"EUR":340.0}}"""
        val r1 = ElToqueClient.parsearRespuestaElToque(jsonClasico, TipoTasaElToque.INFORMAL)
        assertNotNull(r1)
        assertEquals(325.0, r1!!.first, 0.001)

        val jsonComplejo = """{"rates":{"USD":{"purchase":120.0,"sale":330.0,"median":328.0}}}"""
        val rInformal = ElToqueClient.parsearRespuestaElToque(jsonComplejo, TipoTasaElToque.INFORMAL)
        val rOficial = ElToqueClient.parsearRespuestaElToque(jsonComplejo, TipoTasaElToque.OFICIAL)
        val rPromedio = ElToqueClient.parsearRespuestaElToque(jsonComplejo, TipoTasaElToque.PROMEDIO)

        assertEquals(328.0, rInformal!!.first, 0.001)
        assertEquals(120.0, rOficial!!.first, 0.001)
        assertEquals(224.0, rPromedio!!.first, 0.001)
    }

    @Test
    fun `exportacion CSV y respaldo JSON preservan cierres`() {
        val desglose = CalculoTaller.calcularDesglose(
            CalculoTaller.ParametrosCalculo(
                fechaIso = "2026-11-25",
                tecnico = "Luis",
                ingresoCup = 10000.0,
                tasaUsd = 320.0,
                alquilerMensualUsd = 100.0,
                diasLaborablesMes = 25,
                numTecnicosDia = 3,
                reservaPct = 10,
                salarioPct = 30,
                gananciaPct = 60,
                noPermitirNegativos = false
            )
        ).aEntidad(idExistente = 1L)

        val csv = ExportImportManager.generarCsv(listOf(desglose))
        assertTrue(csv.contains("2026-11-25"))
        assertTrue(csv.contains("Luis"))

        val cfg = ConfiguracionTaller()
        val json = ExportImportManager.generarJsonRespaldo(cfg, listOf(desglose))
        val importado = ExportImportManager.parsearJsonRespaldo(json, cfg)
        assertEquals(1, importado.cierres.size)
        assertEquals("Luis", importado.cierres[0].tecnico)
        assertEquals(10000.0, importado.cierres[0].ingresoCup, 0.001)
    }
}
