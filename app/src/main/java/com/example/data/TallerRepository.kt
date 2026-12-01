package com.example.data

import com.example.data.local.CierreDao
import com.example.data.local.CierreEntity
import com.example.data.network.ElToqueClient
import com.example.data.network.ResultadoFetchTasa
import com.example.data.preferences.ConfiguracionStore
import com.example.data.preferences.ConfiguracionTaller
import com.example.domain.CalculoTaller
import com.example.domain.FechaUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

sealed class ResultadoSincronizacion {
    data class Exito(val tasa: Double, val mensaje: String) : ResultadoSincronizacion()
    data class FalloConCache(val tasaCacheada: Double, val mensaje: String) : ResultadoSincronizacion()
    data class FalloSinCache(val mensaje: String, val faltaToken: Boolean) : ResultadoSincronizacion()
}

class TallerRepository(
    private val cierreDao: CierreDao,
    private val configStore: ConfiguracionStore,
    private val elToqueClient: ElToqueClient
) {
    val todosLosCierres: Flow<List<CierreEntity>> = cierreDao.observarTodos()
    val configuracion: Flow<ConfiguracionTaller> = configStore.configuracionFlow

    suspend fun obtenerConfigActual(): ConfiguracionTaller = configStore.configuracionFlow.first()

    suspend fun obtenerCierresSnapshot(): List<CierreEntity> = cierreDao.obtenerTodosSnapshot()

    suspend fun buscarCierreExistente(fechaIso: String, tecnico: String): CierreEntity? =
        cierreDao.buscarPorFechaYTecnico(fechaIso, tecnico)

    suspend fun guardarCierre(cierre: CierreEntity): Long =
        cierreDao.insertarOReemplazar(cierre)

    suspend fun eliminarCierre(id: Long) =
        cierreDao.eliminarPorId(id)

    suspend fun reemplazarTodo(configNueva: ConfiguracionTaller?, cierres: List<CierreEntity>) {
        if (configNueva != null) {
            configStore.actualizar { actual ->
                configNueva.copy(
                    tokenElToque = actual.tokenElToque,
                    logConectividad = actual.logConectividad
                )
            }
        }
        cierreDao.reemplazarTodo(cierres)
    }

    suspend fun borrarTodosLosDatos() {
        cierreDao.eliminarTodos()
        configStore.borrarTodo()
    }

    suspend fun actualizarConfiguracion(bloque: (ConfiguracionTaller) -> ConfiguracionTaller) {
        configStore.actualizar(bloque)
    }

    suspend fun restaurarParametrosPorDefecto() {
        configStore.restaurarParametrosTallerPorDefecto()
    }

    suspend fun agregarEventoLog(mensaje: String, esError: Boolean = false) {
        configStore.agregarEventoLog(mensaje, esError)
    }

    /**
     * Consulta la API de El Toque registrando cada paso en el log de conectividad.
     * Si la red o el servidor fallan, recurre a la última tasa cacheada;
     * si tampoco hay caché en modo online, reporta FalloSinCache para guiar a modo offline.
     */
    suspend fun sincronizarTasaElToque(): ResultadoSincronizacion {
        val cfg = obtenerConfigActual()
        configStore.agregarEventoLog("Conectando a El Toque (${cfg.tipoTasa.clave})...")

        return when (val res = elToqueClient.consultarTasa(cfg.endpointElToque, cfg.tokenElToque, cfg.tipoTasa)) {
            is ResultadoFetchTasa.Exito -> {
                val hora = FechaUtil.horaActual()
                val tasaFmt = CalculoTaller.formatearTasa(res.tasaUsdCup)
                configStore.actualizar { actual ->
                    actual.copy(
                        tasaCacheadaCup = res.tasaUsdCup,
                        ultimaActualizacionTasa = hora
                    )
                }
                configStore.agregarEventoLog(
                    "${res.codigoHttp} OK — tasa $tasaFmt CUP (${res.latenciaMs} ms)"
                )
                ResultadoSincronizacion.Exito(
                    tasa = res.tasaUsdCup,
                    mensaje = "Tasa actualizada: 1 USD = $tasaFmt CUP"
                )
            }

            is ResultadoFetchTasa.Error -> {
                configStore.agregarEventoLog(res.mensajeLog, esError = true)
                if (cfg.tieneCacheValida) {
                    val tasaCacheFmt = CalculoTaller.formatearTasa(cfg.tasaCacheadaCup)
                    configStore.agregarEventoLog(
                        "Usando tasa cacheada ($tasaCacheFmt CUP)",
                        esError = false
                    )
                    ResultadoSincronizacion.FalloConCache(
                        tasaCacheada = cfg.tasaCacheadaCup,
                        mensaje = "${res.mensajeLog}. Usando caché: $tasaCacheFmt CUP"
                    )
                } else {
                    ResultadoSincronizacion.FalloSinCache(
                        mensaje = res.mensajeLog,
                        faltaToken = res.esFaltaToken
                    )
                }
            }
        }
    }
}
