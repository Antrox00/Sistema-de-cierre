package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ResultadoSincronizacion
import com.example.data.TallerRepository
import com.example.data.backup.ExportImportManager
import com.example.data.local.AppDatabase
import com.example.data.local.CierreEntity
import com.example.data.network.ElToqueClient
import com.example.data.preferences.ConfiguracionStore
import com.example.data.preferences.ConfiguracionTaller
import com.example.data.preferences.TipoTasaElToque
import com.example.domain.CalculoTaller
import com.example.domain.FechaUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class PestanaApp(val etiqueta: String) {
    CIERRE("Cierre"),
    ACUMULADO("Acumulado"),
    HISTORIAL("Historial"),
    AJUSTES("Ajustes")
}

enum class VistaAcumulado {
    GLOBAL,
    POR_TECNICO
}

data class CierreFormState(
    val fechaIso: String = FechaUtil.hoyIso(),
    val tecnicoSeleccionado: String = "Juan",
    val numTecnicosDia: Int = 3,
    val numTecnicosEditadoManual: Boolean = false,
    val ingresoInput: String = "",
    val errorIngreso: String? = null,
    val resultado: CalculoTaller.ResultadoDesglose? = null,
    val cierreParaSobrescribir: CierreEntity? = null
)

data class HistorialFilterState(
    val tecnicoFiltro: String? = null,
    val mesFiltro: String? = null,
    val fechaDesdeIso: String? = null,
    val fechaHastaIso: String? = null,
    val expandidosIds: Set<Long> = emptySet(),
    val cierreAEliminar: CierreEntity? = null
)

data class DialogosInicioState(
    val mostrarSolicitudTokenInicial: Boolean = false,
    val mostrarForzarOfflineSinCache: Boolean = false,
    val motivoForzarOffline: String = ""
)

class TallerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TallerRepository(
        cierreDao = AppDatabase.obtenerInstancia(application).cierreDao(),
        configStore = ConfiguracionStore(application),
        elToqueClient = ElToqueClient(application)
    )

    val configuracion: StateFlow<ConfiguracionTaller> = repository.configuracion
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ConfiguracionTaller()
        )

    val todosLosCierres: StateFlow<List<CierreEntity>> = repository.todosLosCierres
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _pestanaActual = MutableStateFlow(PestanaApp.CIERRE)
    val pestanaActual: StateFlow<PestanaApp> = _pestanaActual.asStateFlow()

    private val _cierreForm = MutableStateFlow(CierreFormState())
    val cierreForm: StateFlow<CierreFormState> = _cierreForm.asStateFlow()

    private val _mesAcumulado = MutableStateFlow(FechaUtil.mesActualIso())
    val mesAcumulado: StateFlow<String> = _mesAcumulado.asStateFlow()

    private val _vistaAcumulado = MutableStateFlow(VistaAcumulado.GLOBAL)
    val vistaAcumulado: StateFlow<VistaAcumulado> = _vistaAcumulado.asStateFlow()

    private val _historialFilter = MutableStateFlow(HistorialFilterState())
    val historialFilter: StateFlow<HistorialFilterState> = _historialFilter.asStateFlow()

    private val _sincronizandoTasa = MutableStateFlow(false)
    val sincronizandoTasa: StateFlow<Boolean> = _sincronizandoTasa.asStateFlow()

    private val _dialogosInicio = MutableStateFlow(DialogosInicioState())
    val dialogosInicio: StateFlow<DialogosInicioState> = _dialogosInicio.asStateFlow()

    private val _mensajesUi = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val mensajesUi: SharedFlow<String> = _mensajesUi.asSharedFlow()

    val resumenMensual: StateFlow<CalculoTaller.ResumenMensual> = combine(
        _mesAcumulado,
        todosLosCierres,
        configuracion
    ) { mes, cierres, cfg ->
        val delMes = cierres.filter { it.mesIso == mes }
        CalculoTaller.calcularResumenMensual(
            mesIso = mes,
            cierresDelMes = delMes,
            tecnicosConfigurados = cfg.tecnicos,
            alquilerMensualUsd = cfg.alquilerMensualUsd
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalculoTaller.calcularResumenMensual(
            mesIso = FechaUtil.mesActualIso(),
            cierresDelMes = emptyList(),
            tecnicosConfigurados = ConfiguracionTaller.TECNICOS_DEFECTO,
            alquilerMensualUsd = 100.0
        )
    )

    val cierresFiltrados: StateFlow<List<CierreEntity>> = combine(
        todosLosCierres,
        _historialFilter
    ) { cierres, filtro ->
        cierres.filter { item ->
            val okTecnico = filtro.tecnicoFiltro == null ||
                item.tecnico.equals(filtro.tecnicoFiltro, ignoreCase = true)
            val okMes = filtro.mesFiltro == null || item.mesIso == filtro.mesFiltro
            val okDesde = filtro.fechaDesdeIso == null || item.fechaIso >= filtro.fechaDesdeIso
            val okHasta = filtro.fechaHastaIso == null || item.fechaIso <= filtro.fechaHastaIso
            okTecnico && okMes && okDesde && okHasta
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        // Sincronizar técnico por defecto y cantidad de técnicos cuando cambie la configuración
        viewModelScope.launch {
            configuracion.collect { cfg ->
                _cierreForm.update { form ->
                    val tecnicoValido = if (cfg.tecnicos.contains(form.tecnicoSeleccionado)) {
                        form.tecnicoSeleccionado
                    } else {
                        cfg.tecnicos.firstOrNull() ?: "Juan"
                    }
                    val numTecs = if (form.numTecnicosEditadoManual) {
                        form.numTecnicosDia.coerceAtLeast(1)
                    } else {
                        cfg.tecnicos.size.coerceAtLeast(1)
                    }
                    form.copy(
                        tecnicoSeleccionado = tecnicoValido,
                        numTecnicosDia = numTecs
                    )
                }
            }
        }

        // Arranque inicial y ciclo de auto-refresco cada 30 minutos
        viewModelScope.launch {
            val cfgInicial = repository.obtenerConfigActual()
            if (cfgInicial.modoOnline) {
                if (cfgInicial.tokenElToque.isBlank()) {
                    repository.agregarEventoLog("Inicio en modo online sin token configurado", esError = true)
                    _dialogosInicio.update { it.copy(mostrarSolicitudTokenInicial = true) }
                } else {
                    refrescarTasa(mostrarExitoToast = false)
                }
            } else {
                val tasaFmt = CalculoTaller.formatearTasa(cfgInicial.tasaManualCup)
                repository.agregarEventoLog("Iniciado en modo offline (tasa manual $tasaFmt CUP)")
                _mensajesUi.tryEmit("Modo offline activo: 1 USD = $tasaFmt CUP")
            }

            // Ciclo de refresco cada 30 minutos en modo online (si ahorro de datos no está activo)
            while (isActive) {
                delay(30 * 60 * 1000L)
                val cfg = repository.obtenerConfigActual()
                if (cfg.modoOnline && !cfg.ahorroDatosManual && cfg.tokenElToque.isNotBlank()) {
                    refrescarTasa(mostrarExitoToast = false)
                }
            }
        }
    }

    fun seleccionarPestana(pestana: PestanaApp) {
        _pestanaActual.value = pestana
    }

    fun refrescarTasa(mostrarExitoToast: Boolean = true) {
        if (_sincronizandoTasa.value) return
        viewModelScope.launch {
            val cfg = repository.obtenerConfigActual()
            if (!cfg.modoOnline) {
                _mensajesUi.tryEmit("Modo offline activo. Cambia a online para consultar El Toque.")
                return@launch
            }
            _sincronizandoTasa.value = true
            try {
                when (val res = repository.sincronizarTasaElToque()) {
                    is ResultadoSincronizacion.Exito -> {
                        if (mostrarExitoToast) {
                            _mensajesUi.tryEmit(res.mensaje)
                        }
                        recalcularSiYaExisteResultado()
                    }

                    is ResultadoSincronizacion.FalloConCache -> {
                        _mensajesUi.tryEmit(res.mensaje)
                    }

                    is ResultadoSincronizacion.FalloSinCache -> {
                        if (res.faltaToken) {
                            _dialogosInicio.update { it.copy(mostrarSolicitudTokenInicial = true) }
                        } else {
                            _dialogosInicio.update {
                                it.copy(
                                    mostrarForzarOfflineSinCache = true,
                                    motivoForzarOffline = res.mensaje
                                )
                            }
                        }
                    }
                }
            } finally {
                _sincronizandoTasa.value = false
            }
        }
    }

    fun guardarTokenInicialYConectar(token: String) {
        val limpio = token.trim()
        if (limpio.isEmpty()) {
            _mensajesUi.tryEmit("Ingresa un token válido o cambia a modo offline.")
            return
        }
        viewModelScope.launch {
            repository.actualizarConfiguracion { it.copy(tokenElToque = limpio, modoOnline = true) }
            _dialogosInicio.update { it.copy(mostrarSolicitudTokenInicial = false) }
            refrescarTasa(mostrarExitoToast = true)
        }
    }

    fun pasarAModoOfflineConTasaManual(tasaStr: String) {
        val tasa = tasaStr.replace(",", ".").toDoubleOrNull()
        if (tasa == null || tasa <= 0.0) {
            _mensajesUi.tryEmit("Ingresa una tasa USD válida mayor que 0.")
            return
        }
        viewModelScope.launch {
            val tasaFmt = CalculoTaller.formatearTasa(tasa)
            repository.actualizarConfiguracion {
                it.copy(modoOnline = false, tasaManualCup = tasa)
            }
            repository.agregarEventoLog("Cambio a modo offline manual: $tasaFmt CUP")
            _dialogosInicio.value = DialogosInicioState()
            _mensajesUi.tryEmit("Modo offline activado (1 USD = $tasaFmt CUP)")
            recalcularSiYaExisteResultado()
        }
    }

    fun cerrarDialogoTokenInicial() {
        _dialogosInicio.update { it.copy(mostrarSolicitudTokenInicial = false) }
    }

    fun cerrarDialogoForzarOffline() {
        _dialogosInicio.update { it.copy(mostrarForzarOfflineSinCache = false) }
    }

    // --- PANTALLA 1: CIERRE ---

    fun actualizarFechaCierre(fechaIso: String) {
        _cierreForm.update { it.copy(fechaIso = fechaIso, resultado = null) }
    }

    fun seleccionarTecnicoCierre(tecnico: String) {
        _cierreForm.update { it.copy(tecnicoSeleccionado = tecnico, resultado = null) }
    }

    fun cambiarNumTecnicosDia(delta: Int) {
        _cierreForm.update { form ->
            val nuevo = (form.numTecnicosDia + delta).coerceIn(1, 30)
            form.copy(
                numTecnicosDia = nuevo,
                numTecnicosEditadoManual = true
            )
        }
        recalcularSiYaExisteResultado()
    }

    fun restablecerNumTecnicosDia() {
        val total = configuracion.value.tecnicos.size.coerceAtLeast(1)
        _cierreForm.update {
            it.copy(numTecnicosDia = total, numTecnicosEditadoManual = false)
        }
        recalcularSiYaExisteResultado()
    }

    fun actualizarIngresoInput(texto: String) {
        _cierreForm.update { it.copy(ingresoInput = texto, errorIngreso = null) }
    }

    fun diasLaborablesEfectivosParaFecha(fechaIso: String, cfg: ConfiguracionTaller): Int {
        return if (cfg.diasLaborablesManual) {
            cfg.diasLaborablesCustom.coerceIn(1, 31)
        } else {
            val (anio, mes) = FechaUtil.extraerAnioMes(fechaIso)
            FechaUtil.calcularDiasLaborablesSinDomingos(anio, mes)
        }
    }

    fun calcularCierre() {
        val form = _cierreForm.value
        val cfg = configuracion.value

        val textoLimpio = form.ingresoInput.trim().replace(",", ".")
        if (textoLimpio.isEmpty()) {
            _cierreForm.update { it.copy(errorIngreso = "Ingresa el total del día en CUP.") }
            return
        }
        val ingreso = textoLimpio.toDoubleOrNull()
        if (ingreso == null) {
            _cierreForm.update { it.copy(errorIngreso = "Número inválido. Usa solo dígitos y punto decimal.") }
            return
        }
        if (ingreso < 0.0) {
            _cierreForm.update { it.copy(errorIngreso = "El ingreso bruto no puede ser negativo.") }
            return
        }
        if (cfg.tasaActivaCup <= 0.0) {
            _mensajesUi.tryEmit("La tasa USD debe ser mayor que 0.")
            return
        }
        if (cfg.reservaPct + cfg.salarioPct + cfg.gananciaPct != 100) {
            _mensajesUi.tryEmit("Revisa Ajustes: los porcentajes deben sumar 100%.")
            return
        }

        val diasLab = diasLaborablesEfectivosParaFecha(form.fechaIso, cfg)
        val resultado = CalculoTaller.calcularDesglose(
            CalculoTaller.ParametrosCalculo(
                fechaIso = form.fechaIso,
                tecnico = form.tecnicoSeleccionado,
                ingresoCup = ingreso,
                tasaUsd = cfg.tasaActivaCup,
                alquilerMensualUsd = cfg.alquilerMensualUsd,
                diasLaborablesMes = diasLab,
                numTecnicosDia = form.numTecnicosDia,
                reservaPct = cfg.reservaPct,
                salarioPct = cfg.salarioPct,
                gananciaPct = cfg.gananciaPct,
                noPermitirNegativos = cfg.noPermitirNegativos
            )
        )
        _cierreForm.update { it.copy(resultado = resultado, errorIngreso = null) }
    }

    private fun recalcularSiYaExisteResultado() {
        if (_cierreForm.value.resultado != null) {
            calcularCierre()
        }
    }

    fun intentarGuardarCierre() {
        val res = _cierreForm.value.resultado ?: return
        viewModelScope.launch {
            val existente = repository.buscarCierreExistente(res.fechaIso, res.tecnico)
            if (existente != null) {
                _cierreForm.update { it.copy(cierreParaSobrescribir = existente) }
            } else {
                repository.guardarCierre(res.aEntidad())
                _mensajesUi.tryEmit("Cierre guardado")
            }
        }
    }

    fun confirmarSobrescribirCierre() {
        val res = _cierreForm.value.resultado ?: return
        val existente = _cierreForm.value.cierreParaSobrescribir ?: return
        viewModelScope.launch {
            repository.guardarCierre(res.aEntidad(idExistente = existente.id))
            _cierreForm.update { it.copy(cierreParaSobrescribir = null) }
            _mensajesUi.tryEmit("Cierre sobrescrito correctamente")
        }
    }

    fun cancelarSobrescribirCierre() {
        _cierreForm.update { it.copy(cierreParaSobrescribir = null) }
    }

    // --- PANTALLA 2: ACUMULADO ---

    fun cambiarMesAcumulado(deltaMeses: Int) {
        _mesAcumulado.update { FechaUtil.desplazarMes(it, deltaMeses) }
    }

    fun cambiarVistaAcumulado(vista: VistaAcumulado) {
        _vistaAcumulado.value = vista
    }

    // --- PANTALLA 3: HISTORIAL ---

    fun filtrarHistorialPorTecnico(tecnico: String?) {
        _historialFilter.update { it.copy(tecnicoFiltro = tecnico) }
    }

    fun filtrarHistorialPorMes(mesIso: String?) {
        _historialFilter.update { it.copy(mesFiltro = mesIso) }
    }

    fun filtrarHistorialPorRango(desdeIso: String?, hastaIso: String?) {
        _historialFilter.update { it.copy(fechaDesdeIso = desdeIso, fechaHastaIso = hastaIso) }
    }

    fun limpiarFiltrosHistorial() {
        _historialFilter.value = HistorialFilterState()
    }

    fun alternarExpandidoHistorial(id: Long) {
        _historialFilter.update { state ->
            val nuevos = if (state.expandidosIds.contains(id)) {
                state.expandidosIds - id
            } else {
                state.expandidosIds + id
            }
            state.copy(expandidosIds = nuevos)
        }
    }

    fun solicitarEliminarCierre(cierre: CierreEntity) {
        _historialFilter.update { it.copy(cierreAEliminar = cierre) }
    }

    fun confirmarEliminarCierre() {
        val cierre = _historialFilter.value.cierreAEliminar ?: return
        viewModelScope.launch {
            repository.eliminarCierre(cierre.id)
            _historialFilter.update { it.copy(cierreAEliminar = null) }
            _mensajesUi.tryEmit("Registro eliminado")
        }
    }

    fun cancelarEliminarCierre() {
        _historialFilter.update { it.copy(cierreAEliminar = null) }
    }

    fun generarCsvFiltrado(): String {
        return ExportImportManager.generarCsv(cierresFiltrados.value)
    }

    // --- PANTALLA 4: AJUSTES ---

    fun guardarConfigApi(
        token: String,
        endpoint: String,
        tipoTasa: TipoTasaElToque,
        modoOnline: Boolean,
        ahorroDatos: Boolean,
        tasaManualStr: String
    ) {
        val tasaManual = tasaManualStr.replace(",", ".").toDoubleOrNull()
        if (tasaManual == null || tasaManual <= 0.0) {
            _mensajesUi.tryEmit("La tasa manual debe ser un número mayor que 0.")
            return
        }
        viewModelScope.launch {
            repository.actualizarConfiguracion { cfg ->
                cfg.copy(
                    tokenElToque = token.trim(),
                    endpointElToque = endpoint.trim().ifEmpty { ConfiguracionTaller.ENDPOINT_EL_TOQUE_DEFECTO },
                    tipoTasa = tipoTasa,
                    modoOnline = modoOnline,
                    ahorroDatosManual = ahorroDatos,
                    tasaManualCup = tasaManual
                )
            }
            _mensajesUi.tryEmit("Configuración de API guardada")
            if (modoOnline && token.trim().isNotEmpty()) {
                refrescarTasa(mostrarExitoToast = true)
            }
        }
    }

    fun alternarModoOnline(online: Boolean) {
        viewModelScope.launch {
            repository.actualizarConfiguracion { it.copy(modoOnline = online) }
            if (online) {
                repository.agregarEventoLog("Modo online activado")
                refrescarTasa(mostrarExitoToast = true)
            } else {
                val tasaFmt = CalculoTaller.formatearTasa(configuracion.value.tasaManualCup)
                repository.agregarEventoLog("Modo offline activado (tasa manual $tasaFmt CUP)")
                _mensajesUi.tryEmit("Modo offline activado")
            }
        }
    }

    fun actualizarTasaManualDirecta(tasa: Double) {
        if (tasa <= 0.0) return
        viewModelScope.launch {
            repository.actualizarConfiguracion { it.copy(tasaManualCup = tasa) }
            recalcularSiYaExisteResultado()
        }
    }

    fun guardarParametrosTaller(
        tecnicos: List<String>,
        alquilerUsdStr: String,
        diasManual: Boolean,
        diasCustomStr: String,
        reservaStr: String,
        salarioStr: String,
        gananciaStr: String,
        noPermitirNegativos: Boolean,
        cupConDecimales: Boolean
    ) {
        val tecnicosLimpios = tecnicos.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (tecnicosLimpios.isEmpty()) {
            _mensajesUi.tryEmit("Debe existir al menos 1 técnico.")
            return
        }
        val alquilerUsd = alquilerUsdStr.replace(",", ".").toDoubleOrNull()
        if (alquilerUsd == null || alquilerUsd < 0.0) {
            _mensajesUi.tryEmit("El alquiler mensual USD es inválido.")
            return
        }
        val diasCustom = diasCustomStr.toIntOrNull()?.coerceIn(1, 31) ?: 26
        val rPct = reservaStr.toIntOrNull() ?: -1
        val sPct = salarioStr.toIntOrNull() ?: -1
        val gPct = gananciaStr.toIntOrNull() ?: -1
        if (rPct < 0 || sPct < 0 || gPct < 0 || (rPct + sPct + gPct) != 100) {
            _mensajesUi.tryEmit("Los porcentajes deben ser positivos y sumar 100%.")
            return
        }

        viewModelScope.launch {
            repository.actualizarConfiguracion { cfg ->
                cfg.copy(
                    tecnicos = tecnicosLimpios,
                    alquilerMensualUsd = alquilerUsd,
                    diasLaborablesManual = diasManual,
                    diasLaborablesCustom = diasCustom,
                    reservaPct = rPct,
                    salarioPct = sPct,
                    gananciaPct = gPct,
                    noPermitirNegativos = noPermitirNegativos,
                    cupConDecimales = cupConDecimales
                )
            }
            _cierreForm.update { it.copy(numTecnicosEditadoManual = false, numTecnicosDia = tecnicosLimpios.size) }
            _mensajesUi.tryEmit("Parámetros del taller guardados")
            recalcularSiYaExisteResultado()
        }
    }

    fun alternarTemaOscuro(oscuro: Boolean) {
        viewModelScope.launch {
            repository.actualizarConfiguracion { it.copy(temaOscuro = oscuro) }
        }
    }

    fun restaurarValoresPorDefecto() {
        viewModelScope.launch {
            repository.restaurarParametrosPorDefecto()
            _cierreForm.update {
                it.copy(
                    numTecnicosEditadoManual = false,
                    numTecnicosDia = 3,
                    tecnicoSeleccionado = "Juan",
                    resultado = null
                )
            }
            _mensajesUi.tryEmit("Valores por defecto restaurados")
        }
    }

    suspend fun generarRespaldoJson(): String {
        val cfg = repository.obtenerConfigActual()
        val cierres = repository.obtenerCierresSnapshot()
        return ExportImportManager.generarJsonRespaldo(cfg, cierres)
    }

    fun importarRespaldoJson(contenidoJson: String) {
        viewModelScope.launch {
            try {
                val cfgActual = repository.obtenerConfigActual()
                val importado = ExportImportManager.parsearJsonRespaldo(contenidoJson, cfgActual)
                repository.reemplazarTodo(importado.configuracion, importado.cierres)
                _mensajesUi.tryEmit("Respaldo importado: ${importado.cierres.size} cierres")
            } catch (e: Exception) {
                _mensajesUi.tryEmit("Archivo JSON inválido: ${e.message ?: "error de formato"}")
            }
        }
    }

    fun borrarTodosLosDatos() {
        viewModelScope.launch {
            repository.borrarTodosLosDatos()
            _cierreForm.value = CierreFormState()
            _historialFilter.value = HistorialFilterState()
            _mensajesUi.tryEmit("Todos los datos han sido borrados")
        }
    }

    fun mostrarMensaje(mensaje: String) {
        _mensajesUi.tryEmit(mensaje)
    }
}
