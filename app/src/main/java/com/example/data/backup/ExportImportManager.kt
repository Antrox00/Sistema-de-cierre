package com.example.data.backup

import com.example.data.local.CierreEntity
import com.example.data.preferences.ConfiguracionTaller
import com.example.data.preferences.TipoTasaElToque
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class RespaldoImportado(
    val configuracion: ConfiguracionTaller?,
    val cierres: List<CierreEntity>
)

/**
 * Serialización y deserialización local para exportación CSV de registros filtrados
 * y respaldo completo en JSON (configuración + historial de cierres).
 */
object ExportImportManager {

    fun generarCsv(cierres: List<CierreEntity>): String {
        val sb = StringBuilder()
        // BOM UTF-8 para correcta lectura de tildes en Excel móvil/escritorio
        sb.append('\uFEFF')
        sb.appendLine(
            "Fecha,Mes,Tecnico,Ingreso_CUP,Tasa_USD,Alquiler_Mensual_USD,Dias_Laborables,Tecnicos_Dia,Aporte_Alquiler_USD,Aporte_Alquiler_CUP,Restante_CUP,Reserva_Pct,Reserva_CUP,Salario_Pct,Salario_CUP,Ganancia_Pct,Ganancia_CUP"
        )
        for (c in cierres) {
            sb.appendLine(
                listOf(
                    escaparCsv(c.fechaIso),
                    escaparCsv(c.mesIso),
                    escaparCsv(c.tecnico),
                    numCsv(c.ingresoCup),
                    numCsv(c.tasaUsd),
                    numCsv(c.alquilerMensualUsd),
                    c.diasLaborablesMes.toString(),
                    c.numTecnicosDia.toString(),
                    numCsv(c.aporteDiarioUsd),
                    numCsv(c.aporteDiarioCup),
                    numCsv(c.restanteCup),
                    c.reservaPct.toString(),
                    numCsv(c.reservaCup),
                    c.salarioPct.toString(),
                    numCsv(c.salarioCup),
                    c.gananciaPct.toString(),
                    numCsv(c.gananciaCup)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun generarJsonRespaldo(
        config: ConfiguracionTaller,
        cierres: List<CierreEntity>
    ): String {
        val root = JSONObject().apply {
            put("app", "Cierre Taller")
            put("version", 1)
            put("exportadoEnMs", System.currentTimeMillis())

            put("configuracion", JSONObject().apply {
                put("endpointElToque", config.endpointElToque)
                put("tipoTasa", config.tipoTasa.clave)
                put("modoOnline", config.modoOnline)
                put("ahorroDatosManual", config.ahorroDatosManual)
                put("tasaManualCup", config.tasaManualCup)
                put("tasaCacheadaCup", config.tasaCacheadaCup)
                put("ultimaActualizacionTasa", config.ultimaActualizacionTasa)
                put("tecnicos", JSONArray(config.tecnicos))
                put("alquilerMensualUsd", config.alquilerMensualUsd)
                put("diasLaborablesManual", config.diasLaborablesManual)
                put("diasLaborablesCustom", config.diasLaborablesCustom)
                put("reservaPct", config.reservaPct)
                put("salarioPct", config.salarioPct)
                put("gananciaPct", config.gananciaPct)
                put("noPermitirNegativos", config.noPermitirNegativos)
                put("cupConDecimales", config.cupConDecimales)
                put("temaOscuro", config.temaOscuro)
            })

            val cierresArr = JSONArray()
            cierres.forEach { c ->
                cierresArr.put(
                    JSONObject().apply {
                        put("fechaIso", c.fechaIso)
                        put("mesIso", c.mesIso)
                        put("tecnico", c.tecnico)
                        put("ingresoCup", c.ingresoCup)
                        put("tasaUsd", c.tasaUsd)
                        put("alquilerMensualUsd", c.alquilerMensualUsd)
                        put("diasLaborablesMes", c.diasLaborablesMes)
                        put("alquilerDiarioTallerUsd", c.alquilerDiarioTallerUsd)
                        put("numTecnicosDia", c.numTecnicosDia)
                        put("aporteDiarioUsd", c.aporteDiarioUsd)
                        put("aporteDiarioCup", c.aporteDiarioCup)
                        put("restanteCup", c.restanteCup)
                        put("restanteRealCup", c.restanteRealCup)
                        put("reservaPct", c.reservaPct)
                        put("salarioPct", c.salarioPct)
                        put("gananciaPct", c.gananciaPct)
                        put("reservaCup", c.reservaCup)
                        put("salarioCup", c.salarioCup)
                        put("gananciaCup", c.gananciaCup)
                        put("actualizadoEnMs", c.actualizadoEnMs)
                    }
                )
            }
            put("cierres", cierresArr)
        }
        return root.toString(2)
    }

    fun parsearJsonRespaldo(
        jsonTexto: String,
        configActual: ConfiguracionTaller
    ): RespaldoImportado {
        val root = JSONObject(jsonTexto)
        val cfgObj = root.optJSONObject("configuracion")
        val nuevaConfig = if (cfgObj != null) {
            val tecsArr = cfgObj.optJSONArray("tecnicos")
            val tecnicos = if (tecsArr != null) {
                buildList {
                    for (i in 0 until tecsArr.length()) {
                        val t = tecsArr.optString(i).trim()
                        if (t.isNotEmpty()) add(t)
                    }
                }.ifEmpty { configActual.tecnicos }
            } else {
                configActual.tecnicos
            }
            val rPct = cfgObj.optInt("reservaPct", configActual.reservaPct)
            val sPct = cfgObj.optInt("salarioPct", configActual.salarioPct)
            val gPct = cfgObj.optInt("gananciaPct", configActual.gananciaPct)
            val sumaValida = (rPct + sPct + gPct) == 100

            configActual.copy(
                endpointElToque = cfgObj.optString("endpointElToque", configActual.endpointElToque),
                tipoTasa = TipoTasaElToque.desdeClave(cfgObj.optString("tipoTasa")),
                modoOnline = cfgObj.optBoolean("modoOnline", configActual.modoOnline),
                ahorroDatosManual = cfgObj.optBoolean("ahorroDatosManual", configActual.ahorroDatosManual),
                tasaManualCup = cfgObj.optDouble("tasaManualCup", configActual.tasaManualCup),
                tasaCacheadaCup = cfgObj.optDouble("tasaCacheadaCup", configActual.tasaCacheadaCup),
                ultimaActualizacionTasa = cfgObj.optString("ultimaActualizacionTasa", configActual.ultimaActualizacionTasa),
                tecnicos = tecnicos,
                alquilerMensualUsd = cfgObj.optDouble("alquilerMensualUsd", configActual.alquilerMensualUsd),
                diasLaborablesManual = cfgObj.optBoolean("diasLaborablesManual", configActual.diasLaborablesManual),
                diasLaborablesCustom = cfgObj.optInt("diasLaborablesCustom", configActual.diasLaborablesCustom),
                reservaPct = if (sumaValida) rPct else configActual.reservaPct,
                salarioPct = if (sumaValida) sPct else configActual.salarioPct,
                gananciaPct = if (sumaValida) gPct else configActual.gananciaPct,
                noPermitirNegativos = cfgObj.optBoolean("noPermitirNegativos", configActual.noPermitirNegativos),
                cupConDecimales = cfgObj.optBoolean("cupConDecimales", configActual.cupConDecimales),
                temaOscuro = cfgObj.optBoolean("temaOscuro", configActual.temaOscuro)
            )
        } else {
            null
        }

        val cierresArr = root.optJSONArray("cierres") ?: JSONArray()
        val cierres = buildList {
            for (i in 0 until cierresArr.length()) {
                val obj = cierresArr.optJSONObject(i) ?: continue
                val fechaIso = obj.optString("fechaIso")
                val tecnico = obj.optString("tecnico")
                if (fechaIso.isBlank() || tecnico.isBlank()) continue
                add(
                    CierreEntity(
                        fechaIso = fechaIso,
                        mesIso = obj.optString("mesIso", fechaIso.take(7)),
                        tecnico = tecnico,
                        ingresoCup = obj.optDouble("ingresoCup", 0.0),
                        tasaUsd = obj.optDouble("tasaUsd", 320.0),
                        alquilerMensualUsd = obj.optDouble("alquilerMensualUsd", 100.0),
                        diasLaborablesMes = obj.optInt("diasLaborablesMes", 26),
                        alquilerDiarioTallerUsd = obj.optDouble("alquilerDiarioTallerUsd", 0.0),
                        numTecnicosDia = obj.optInt("numTecnicosDia", 3),
                        aporteDiarioUsd = obj.optDouble("aporteDiarioUsd", 0.0),
                        aporteDiarioCup = obj.optDouble("aporteDiarioCup", 0.0),
                        restanteCup = obj.optDouble("restanteCup", 0.0),
                        restanteRealCup = obj.optDouble("restanteRealCup", obj.optDouble("restanteCup", 0.0)),
                        reservaPct = obj.optInt("reservaPct", 10),
                        salarioPct = obj.optInt("salarioPct", 30),
                        gananciaPct = obj.optInt("gananciaPct", 60),
                        reservaCup = obj.optDouble("reservaCup", 0.0),
                        salarioCup = obj.optDouble("salarioCup", 0.0),
                        gananciaCup = obj.optDouble("gananciaCup", 0.0),
                        actualizadoEnMs = obj.optLong("actualizadoEnMs", System.currentTimeMillis())
                    )
                )
            }
        }
        return RespaldoImportado(configuracion = nuevaConfig, cierres = cierres)
    }

    private fun escaparCsv(valor: String): String {
        val limpio = valor.replace("\"", "\"\"")
        return if (limpio.contains(",") || limpio.contains("\"") || limpio.contains("\n")) {
            "\"$limpio\""
        } else {
            limpio
        }
    }

    private fun numCsv(valor: Double): String = String.format(Locale.US, "%.2f", valor)
}
