package com.example.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.preferences.TipoTasaElToque
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

sealed class ResultadoFetchTasa {
    data class Exito(
        val tasaUsdCup: Double,
        val codigoHttp: Int,
        val latenciaMs: Long,
        val detalleOrigen: String
    ) : ResultadoFetchTasa()

    data class Error(
        val mensajeLog: String,
        val codigoHttp: Int? = null,
        val esFaltaToken: Boolean = false,
        val esSinRed: Boolean = false
    ) : ResultadoFetchTasa()
}

/**
 * Cliente HTTP optimizado para redes lentas o con restricciones en Cuba:
 * - Verificación instantánea de conectividad previa vía ConnectivityManager (evita esperar timeouts sin red).
 * - Single-flight Mutex para no duplicar peticiones concurrentes.
 * - Compresión GZIP automática de OkHttp y payload mínimo.
 * - Timeouts calibrados (8s connect / 12s read) con 1 solo reintento ante fallos de red transitorios,
 *   evitando reintentos en errores 401/403/429 para ahorrar datos.
 */
class ElToqueClient(private val context: Context) {

    private val mutex = Mutex()

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    suspend fun consultarTasa(
        endpoint: String,
        token: String,
        tipoTasa: TipoTasaElToque
    ): ResultadoFetchTasa = mutex.withLock {
        val tokenLimpio = token.trim()
        if (tokenLimpio.isEmpty()) {
            return ResultadoFetchTasa.Error(
                mensajeLog = "Token de El Toque vacío",
                esFaltaToken = true
            )
        }

        if (!hayRedDisponible()) {
            return ResultadoFetchTasa.Error(
                mensajeLog = "Sin conexión de red activa en el dispositivo",
                esSinRed = true
            )
        }

        val urlFinal = endpoint.trim().ifEmpty { "https://api.eltoque.com/v1/trmi" }

        return withContext(Dispatchers.IO) {
            // Máximo 2 intentos (1 petición + 1 reintento breve solo si hay timeout/corte transitorio)
            var ultimoError: ResultadoFetchTasa.Error? = null
            for (intento in 1..2) {
                val inicioMs = System.currentTimeMillis()
                try {
                    val request = Request.Builder()
                        .url(urlFinal)
                        .get()
                        .header("Authorization", "Bearer $tokenLimpio")
                        .header("Accept", "application/json")
                        .header("User-Agent", "CierreTaller-Android/1.0")
                        .build()

                    httpClient.newCall(request).execute().use { response ->
                        val latencia = System.currentTimeMillis() - inicioMs
                        val code = response.code
                        val body = response.body?.string().orEmpty()

                        if (response.isSuccessful) {
                            val parseo = parsearRespuestaElToque(body, tipoTasa)
                            if (parseo != null && parseo.first > 0.0) {
                                return@withContext ResultadoFetchTasa.Exito(
                                    tasaUsdCup = parseo.first,
                                    codigoHttp = code,
                                    latenciaMs = latencia,
                                    detalleOrigen = parseo.second
                                )
                            } else {
                                return@withContext ResultadoFetchTasa.Error(
                                    mensajeLog = "HTTP $code pero no se encontró tasa USD válida en JSON",
                                    codigoHttp = code
                                )
                            }
                        }

                        // No reintentar en errores definitivos de auth/cuota/servidor para ahorrar datos
                        val mensaje = when (code) {
                            401 -> "Error 401 token inválido o expirado"
                            403 -> "Error 403 acceso denegado o bloqueado"
                            429 -> "Error 429 límite de peticiones excedido"
                            in 500..599 -> "Error $code del servidor El Toque"
                            else -> "Error HTTP $code al consultar tasa"
                        }
                        return@withContext ResultadoFetchTasa.Error(
                            mensajeLog = mensaje,
                            codigoHttp = code
                        )
                    }
                } catch (e: SocketTimeoutException) {
                    ultimoError = ResultadoFetchTasa.Error("Timeout (red lenta o bloqueada)")
                } catch (e: InterruptedIOException) {
                    ultimoError = ResultadoFetchTasa.Error("Timeout de conexión agotado")
                } catch (e: IOException) {
                    ultimoError = ResultadoFetchTasa.Error(
                        "Fallo de red: ${e.javaClass.simpleName}"
                    )
                } catch (e: Exception) {
                    return@withContext ResultadoFetchTasa.Error(
                        "Error inesperado: ${e.message ?: e.javaClass.simpleName}"
                    )
                }

                if (intento == 1) {
                    delay(850L)
                }
            }

            ultimoError ?: ResultadoFetchTasa.Error("Error de red desconocido")
        }
    }

    private fun hayRedDisponible(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    companion object {
        /**
         * Extrae la tasa USD->CUP soportando múltiples formatos reales de El Toque /v1/trmi:
         * 1) { "tasas": { "USD": 320, ... } }
         * 2) { "tasas": { "USD": { "informal": 320, "oficial": 120, "promedio": 220 } } }
         * 3) { "rates": { "USD": { "median": 320, "purchase": 318, "sale": 322 } } }
         * 4) { "USD": 320 }
         */
        fun parsearRespuestaElToque(
            jsonText: String,
            tipoPreferido: TipoTasaElToque
        ): Pair<Double, String>? {
            if (jsonText.isBlank()) return null
            return runCatching {
                val root = JSONObject(jsonText)
                val contenedor = root.optJSONObject("tasas")
                    ?: root.optJSONObject("rates")
                    ?: root

                val valorDirecto = contenedor.optDouble("USD", Double.NaN)
                if (!valorDirecto.isNaN() && valorDirecto > 0.0) {
                    return@runCatching valorDirecto to "TRMI USD"
                }

                val valorMinuscula = contenedor.optDouble("usd", Double.NaN)
                if (!valorMinuscula.isNaN() && valorMinuscula > 0.0) {
                    return@runCatching valorMinuscula to "TRMI usd"
                }

                val usdObj = contenedor.optJSONObject("USD") ?: contenedor.optJSONObject("usd")
                if (usdObj != null) {
                    val informal = extraerPrimeroValido(usdObj, "informal", "median", "trmi", "venta", "sale")
                    val oficial = extraerPrimeroValido(usdObj, "oficial", "official", "compra", "purchase")
                    val promedio = extraerPrimeroValido(usdObj, "promedio", "avg", "average")
                        ?: if (informal != null && oficial != null) (informal + oficial) / 2.0 else null

                    val elegido = when (tipoPreferido) {
                        TipoTasaElToque.INFORMAL -> informal ?: promedio ?: oficial
                        TipoTasaElToque.OFICIAL -> oficial ?: promedio ?: informal
                        TipoTasaElToque.PROMEDIO -> promedio ?: informal ?: oficial
                    }
                    if (elegido != null && elegido > 0.0) {
                        return@runCatching elegido to "USD (${tipoPreferido.clave})"
                    }
                }
                null
            }.getOrNull()
        }

        private fun extraerPrimeroValido(obj: JSONObject, vararg claves: String): Double? {
            for (clave in claves) {
                if (obj.has(clave)) {
                    val v = obj.optDouble(clave, Double.NaN)
                    if (!v.isNaN() && v > 0.0) return v
                }
            }
            return null
        }
    }
}
