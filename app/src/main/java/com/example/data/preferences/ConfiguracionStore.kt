package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.FechaUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.tallerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cierre_taller_prefs"
)

enum class TipoTasaElToque(val clave: String, val etiqueta: String) {
    INFORMAL("informal", "Informal (TRMI)"),
    OFICIAL("oficial", "Oficial"),
    PROMEDIO("promedio", "Promedio");

    companion object {
        fun desdeClave(clave: String?): TipoTasaElToque =
            entries.firstOrNull { it.clave.equals(clave, ignoreCase = true) } ?: INFORMAL
    }
}

data class EventoLog(
    val timestamp: String,
    val mensaje: String,
    val esError: Boolean = false
)

data class ConfiguracionTaller(
    val tokenElToque: String = "",
    val endpointElToque: String = ENDPOINT_EL_TOQUE_DEFECTO,
    val tipoTasa: TipoTasaElToque = TipoTasaElToque.INFORMAL,
    val modoOnline: Boolean = true,
    val ahorroDatosManual: Boolean = false,
    val tasaManualCup: Double = 320.0,
    val tasaCacheadaCup: Double = 0.0,
    val ultimaActualizacionTasa: String = "",
    val tecnicos: List<String> = TECNICOS_DEFECTO,
    val alquilerMensualUsd: Double = 100.0,
    val diasLaborablesManual: Boolean = false,
    val diasLaborablesCustom: Int = 26,
    val reservaPct: Int = 10,
    val salarioPct: Int = 30,
    val gananciaPct: Int = 60,
    val noPermitirNegativos: Boolean = false,
    val cupConDecimales: Boolean = false,
    val temaOscuro: Boolean = true,
    val logConectividad: List<EventoLog> = emptyList()
) {
    val tieneCacheValida: Boolean
        get() = tasaCacheadaCup > 0.0

    /**
     * Tasa efectiva para mostrar y calcular:
     * - En modo offline: siempre usa la tasa manual configurada.
     * - En modo online: usa la última tasa válida cacheada (si existe), o la manual si aún no hay caché.
     */
    val tasaActivaCup: Double
        get() = when {
            !modoOnline -> tasaManualCup
            tasaCacheadaCup > 0.0 -> tasaCacheadaCup
            else -> tasaManualCup
        }

    companion object {
        const val ENDPOINT_EL_TOQUE_DEFECTO = "https://api.eltoque.com/v1/trmi"
        val TECNICOS_DEFECTO = listOf("Juan", "Pedro", "Luis")
    }
}

class ConfiguracionStore(private val context: Context) {

    private object Keys {
        val TOKEN = stringPreferencesKey("token_el_toque")
        val ENDPOINT = stringPreferencesKey("endpoint_el_toque")
        val TIPO_TASA = stringPreferencesKey("tipo_tasa")
        val MODO_ONLINE = booleanPreferencesKey("modo_online")
        val AHORRO_DATOS = booleanPreferencesKey("ahorro_datos_manual")
        val TASA_MANUAL = doublePreferencesKey("tasa_manual_cup")
        val TASA_CACHEADA = doublePreferencesKey("tasa_cacheada_cup")
        val ULTIMA_ACTUALIZACION = stringPreferencesKey("ultima_actualizacion_tasa")
        val TECNICOS_JSON = stringPreferencesKey("tecnicos_json")
        val ALQUILER_MENSUAL_USD = doublePreferencesKey("alquiler_mensual_usd")
        val DIAS_LAB_MANUAL = booleanPreferencesKey("dias_lab_manual")
        val DIAS_LAB_CUSTOM = intPreferencesKey("dias_lab_custom")
        val RESERVA_PCT = intPreferencesKey("reserva_pct")
        val SALARIO_PCT = intPreferencesKey("salario_pct")
        val GANANCIA_PCT = intPreferencesKey("ganancia_pct")
        val NO_NEGATIVOS = booleanPreferencesKey("no_permitir_negativos")
        val CUP_DECIMALES = booleanPreferencesKey("cup_con_decimales")
        val TEMA_OSCURO = booleanPreferencesKey("tema_oscuro")
        val LOG_JSON = stringPreferencesKey("log_conectividad_json")
    }

    val configuracionFlow: Flow<ConfiguracionTaller> = context.tallerDataStore.data.map { prefs ->
        ConfiguracionTaller(
            tokenElToque = prefs[Keys.TOKEN] ?: "",
            endpointElToque = prefs[Keys.ENDPOINT] ?: ConfiguracionTaller.ENDPOINT_EL_TOQUE_DEFECTO,
            tipoTasa = TipoTasaElToque.desdeClave(prefs[Keys.TIPO_TASA]),
            modoOnline = prefs[Keys.MODO_ONLINE] ?: true,
            ahorroDatosManual = prefs[Keys.AHORRO_DATOS] ?: false,
            tasaManualCup = prefs[Keys.TASA_MANUAL] ?: 320.0,
            tasaCacheadaCup = prefs[Keys.TASA_CACHEADA] ?: 0.0,
            ultimaActualizacionTasa = prefs[Keys.ULTIMA_ACTUALIZACION] ?: "",
            tecnicos = deserializarTecnicos(prefs[Keys.TECNICOS_JSON]),
            alquilerMensualUsd = prefs[Keys.ALQUILER_MENSUAL_USD] ?: 100.0,
            diasLaborablesManual = prefs[Keys.DIAS_LAB_MANUAL] ?: false,
            diasLaborablesCustom = prefs[Keys.DIAS_LAB_CUSTOM] ?: 26,
            reservaPct = prefs[Keys.RESERVA_PCT] ?: 10,
            salarioPct = prefs[Keys.SALARIO_PCT] ?: 30,
            gananciaPct = prefs[Keys.GANANCIA_PCT] ?: 60,
            noPermitirNegativos = prefs[Keys.NO_NEGATIVOS] ?: false,
            cupConDecimales = prefs[Keys.CUP_DECIMALES] ?: false,
            temaOscuro = prefs[Keys.TEMA_OSCURO] ?: true,
            logConectividad = deserializarLogs(prefs[Keys.LOG_JSON])
        )
    }

    suspend fun actualizar(bloque: (ConfiguracionTaller) -> ConfiguracionTaller) {
        context.tallerDataStore.edit { prefs ->
            val actual = ConfiguracionTaller(
                tokenElToque = prefs[Keys.TOKEN] ?: "",
                endpointElToque = prefs[Keys.ENDPOINT] ?: ConfiguracionTaller.ENDPOINT_EL_TOQUE_DEFECTO,
                tipoTasa = TipoTasaElToque.desdeClave(prefs[Keys.TIPO_TASA]),
                modoOnline = prefs[Keys.MODO_ONLINE] ?: true,
                ahorroDatosManual = prefs[Keys.AHORRO_DATOS] ?: false,
                tasaManualCup = prefs[Keys.TASA_MANUAL] ?: 320.0,
                tasaCacheadaCup = prefs[Keys.TASA_CACHEADA] ?: 0.0,
                ultimaActualizacionTasa = prefs[Keys.ULTIMA_ACTUALIZACION] ?: "",
                tecnicos = deserializarTecnicos(prefs[Keys.TECNICOS_JSON]),
                alquilerMensualUsd = prefs[Keys.ALQUILER_MENSUAL_USD] ?: 100.0,
                diasLaborablesManual = prefs[Keys.DIAS_LAB_MANUAL] ?: false,
                diasLaborablesCustom = prefs[Keys.DIAS_LAB_CUSTOM] ?: 26,
                reservaPct = prefs[Keys.RESERVA_PCT] ?: 10,
                salarioPct = prefs[Keys.SALARIO_PCT] ?: 30,
                gananciaPct = prefs[Keys.GANANCIA_PCT] ?: 60,
                noPermitirNegativos = prefs[Keys.NO_NEGATIVOS] ?: false,
                cupConDecimales = prefs[Keys.CUP_DECIMALES] ?: false,
                temaOscuro = prefs[Keys.TEMA_OSCURO] ?: true,
                logConectividad = deserializarLogs(prefs[Keys.LOG_JSON])
            )
            val nuevo = bloque(actual)
            prefs[Keys.TOKEN] = nuevo.tokenElToque
            prefs[Keys.ENDPOINT] = nuevo.endpointElToque
            prefs[Keys.TIPO_TASA] = nuevo.tipoTasa.clave
            prefs[Keys.MODO_ONLINE] = nuevo.modoOnline
            prefs[Keys.AHORRO_DATOS] = nuevo.ahorroDatosManual
            prefs[Keys.TASA_MANUAL] = nuevo.tasaManualCup
            prefs[Keys.TASA_CACHEADA] = nuevo.tasaCacheadaCup
            prefs[Keys.ULTIMA_ACTUALIZACION] = nuevo.ultimaActualizacionTasa
            prefs[Keys.TECNICOS_JSON] = serializarTecnicos(nuevo.tecnicos)
            prefs[Keys.ALQUILER_MENSUAL_USD] = nuevo.alquilerMensualUsd
            prefs[Keys.DIAS_LAB_MANUAL] = nuevo.diasLaborablesManual
            prefs[Keys.DIAS_LAB_CUSTOM] = nuevo.diasLaborablesCustom
            prefs[Keys.RESERVA_PCT] = nuevo.reservaPct
            prefs[Keys.SALARIO_PCT] = nuevo.salarioPct
            prefs[Keys.GANANCIA_PCT] = nuevo.gananciaPct
            prefs[Keys.NO_NEGATIVOS] = nuevo.noPermitirNegativos
            prefs[Keys.CUP_DECIMALES] = nuevo.cupConDecimales
            prefs[Keys.TEMA_OSCURO] = nuevo.temaOscuro
            prefs[Keys.LOG_JSON] = serializarLogs(nuevo.logConectividad.take(20))
        }
    }

    suspend fun agregarEventoLog(mensaje: String, esError: Boolean = false) {
        val nuevoEvento = EventoLog(
            timestamp = FechaUtil.fechaHoraCorta(),
            mensaje = mensaje,
            esError = esError
        )
        actualizar { cfg ->
            val lista = (listOf(nuevoEvento) + cfg.logConectividad).take(20)
            cfg.copy(logConectividad = lista)
        }
    }

    suspend fun restaurarParametrosTallerPorDefecto() {
        actualizar { cfg ->
            cfg.copy(
                tecnicos = ConfiguracionTaller.TECNICOS_DEFECTO,
                alquilerMensualUsd = 100.0,
                diasLaborablesManual = false,
                diasLaborablesCustom = 26,
                reservaPct = 10,
                salarioPct = 30,
                gananciaPct = 60,
                noPermitirNegativos = false,
                cupConDecimales = false
            )
        }
    }

    suspend fun borrarTodo() {
        context.tallerDataStore.edit { it.clear() }
    }

    private fun serializarTecnicos(lista: List<String>): String {
        val array = JSONArray()
        lista.forEach { array.put(it) }
        return array.toString()
    }

    private fun deserializarTecnicos(json: String?): List<String> {
        if (json.isNullOrBlank()) return ConfiguracionTaller.TECNICOS_DEFECTO
        return runCatching {
            val arr = JSONArray(json)
            val result = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val nombre = arr.optString(i).trim()
                if (nombre.isNotEmpty()) result.add(nombre)
            }
            if (result.isEmpty()) ConfiguracionTaller.TECNICOS_DEFECTO else result
        }.getOrDefault(ConfiguracionTaller.TECNICOS_DEFECTO)
    }

    private fun serializarLogs(logs: List<EventoLog>): String {
        val arr = JSONArray()
        logs.take(20).forEach { evento ->
            arr.put(
                JSONObject().apply {
                    put("t", evento.timestamp)
                    put("m", evento.mensaje)
                    put("e", evento.esError)
                }
            )
        }
        return arr.toString()
    }

    private fun deserializarLogs(json: String?): List<EventoLog> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        EventoLog(
                            timestamp = obj.optString("t"),
                            mensaje = obj.optString("m"),
                            esError = obj.optBoolean("e", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
