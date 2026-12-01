package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.CalculoTaller
import com.example.domain.FechaUtil
import com.example.ui.PestanaApp
import com.example.ui.TallerViewModel
import com.example.ui.components.BadgeEstadoApi
import com.example.ui.components.DialogoConfigurarTokenInicial
import com.example.ui.components.DialogoForzarOfflineSinCache
import com.example.ui.screens.AcumuladoScreen
import com.example.ui.screens.AjustesScreen
import com.example.ui.screens.CierreScreen
import com.example.ui.screens.HistorialScreen
import com.example.ui.theme.CierreTallerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: TallerViewModel = viewModel()
            CierreTallerApp(viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CierreTallerApp(viewModel: TallerViewModel) {
    val config by viewModel.configuracion.collectAsStateWithLifecycle()
    val pestanaActual by viewModel.pestanaActual.collectAsStateWithLifecycle()
    val cierreForm by viewModel.cierreForm.collectAsStateWithLifecycle()
    val mesAcumulado by viewModel.mesAcumulado.collectAsStateWithLifecycle()
    val vistaAcumulado by viewModel.vistaAcumulado.collectAsStateWithLifecycle()
    val resumenMensual by viewModel.resumenMensual.collectAsStateWithLifecycle()
    val todosLosCierres by viewModel.todosLosCierres.collectAsStateWithLifecycle()
    val cierresFiltrados by viewModel.cierresFiltrados.collectAsStateWithLifecycle()
    val historialFilter by viewModel.historialFilter.collectAsStateWithLifecycle()
    val sincronizandoTasa by viewModel.sincronizandoTasa.collectAsStateWithLifecycle()
    val dialogosInicio by viewModel.dialogosInicio.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.mensajesUi.collect { mensaje ->
            snackbarHostState.showSnackbar(mensaje)
        }
    }

    // Volver a la pantalla principal Cierre al pulsar Atrás en pestañas secundarias
    BackHandler(enabled = pestanaActual != PestanaApp.CIERRE) {
        viewModel.seleccionarPestana(PestanaApp.CIERRE)
    }

    // Launchers SAF sin necesidad de permisos amplios de almacenamiento
    val exportarCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val contenido = viewModel.generarCsvFiltrado()
                val exito = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(contenido.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                viewModel.mostrarMensaje(
                    if (exito) "CSV exportado correctamente" else "No se pudo guardar el CSV"
                )
            }
        }
    }

    val exportarJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val contenido = viewModel.generarRespaldoJson()
                val exito = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(contenido.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                viewModel.mostrarMensaje(
                    if (exito) "Respaldo JSON exportado" else "No se pudo exportar el respaldo"
                )
            }
        }
    }

    val importarJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val texto = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        }
                    }.getOrNull()
                }
                if (texto != null) {
                    viewModel.importarRespaldoJson(texto)
                } else {
                    viewModel.mostrarMensaje("No se pudo leer el archivo seleccionado")
                }
            }
        }
    }

    CierreTallerTheme(darkTheme = config.temaOscuro) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val usarRailLateral = maxWidth >= 640.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Text(
                                text = "Cierre Taller",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        actions = {
                            if (pestanaActual != PestanaApp.CIERRE) {
                                BadgeEstadoApi(
                                    modoOnline = config.modoOnline,
                                    tieneCache = config.tieneCacheValida,
                                    modifier = Modifier.padding(end = 12.dp)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                },
                bottomBar = {
                    if (!usarRailLateral) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            PestanaApp.entries.forEach { pestana ->
                                val seleccionada = pestana == pestanaActual
                                val (iconoActivo, iconoInactivo) = iconosPestana(pestana)
                                NavigationBarItem(
                                    selected = seleccionada,
                                    onClick = { viewModel.seleccionarPestana(pestana) },
                                    icon = {
                                        Icon(
                                            imageVector = if (seleccionada) iconoActivo else iconoInactivo,
                                            contentDescription = pestana.etiqueta
                                        )
                                    },
                                    label = { Text(pestana.etiqueta) },
                                    modifier = Modifier.testTag("nav_${pestana.name.lowercase()}")
                                )
                            }
                        }
                    }
                },
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (usarRailLateral) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            PestanaApp.entries.forEach { pestana ->
                                val seleccionada = pestana == pestanaActual
                                val (iconoActivo, iconoInactivo) = iconosPestana(pestana)
                                NavigationRailItem(
                                    selected = seleccionada,
                                    onClick = { viewModel.seleccionarPestana(pestana) },
                                    icon = {
                                        Icon(
                                            imageVector = if (seleccionada) iconoActivo else iconoInactivo,
                                            contentDescription = pestana.etiqueta
                                        )
                                    },
                                    label = { Text(pestana.etiqueta) },
                                    modifier = Modifier.testTag("rail_${pestana.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (pestanaActual) {
                            PestanaApp.CIERRE -> {
                                val diasLab = viewModel.diasLaborablesEfectivosParaFecha(
                                    cierreForm.fechaIso,
                                    config
                                )
                                CierreScreen(
                                    config = config,
                                    form = cierreForm,
                                    sincronizandoTasa = sincronizandoTasa,
                                    diasLaborablesEfectivos = diasLab,
                                    onFechaCambiada = viewModel::actualizarFechaCierre,
                                    onRefrescarTasa = { viewModel.refrescarTasa(mostrarExitoToast = true) },
                                    onTecnicoSeleccionado = viewModel::seleccionarTecnicoCierre,
                                    onCambiarTecnicosDia = viewModel::cambiarNumTecnicosDia,
                                    onRestablecerTecnicosDia = viewModel::restablecerNumTecnicosDia,
                                    onIngresoCambiado = viewModel::actualizarIngresoInput,
                                    onCalcular = viewModel::calcularCierre,
                                    onGuardarCierre = viewModel::intentarGuardarCierre,
                                    onConfirmarSobrescribir = viewModel::confirmarSobrescribirCierre,
                                    onCancelarSobrescribir = viewModel::cancelarSobrescribirCierre,
                                    onMensajeError = viewModel::mostrarMensaje,
                                    onAbrirAjustes = { viewModel.seleccionarPestana(PestanaApp.AJUSTES) }
                                )
                            }

                            PestanaApp.ACUMULADO -> {
                                AcumuladoScreen(
                                    config = config,
                                    mesIso = mesAcumulado,
                                    vistaActual = vistaAcumulado,
                                    resumen = resumenMensual,
                                    onCambiarMes = viewModel::cambiarMesAcumulado,
                                    onCambiarVista = viewModel::cambiarVistaAcumulado
                                )
                            }

                            PestanaApp.HISTORIAL -> {
                                HistorialScreen(
                                    config = config,
                                    todosLosCierres = todosLosCierres,
                                    cierresFiltrados = cierresFiltrados,
                                    filtro = historialFilter,
                                    onFiltrarTecnico = viewModel::filtrarHistorialPorTecnico,
                                    onFiltrarMes = viewModel::filtrarHistorialPorMes,
                                    onFiltrarRango = viewModel::filtrarHistorialPorRango,
                                    onLimpiarFiltros = viewModel::limpiarFiltrosHistorial,
                                    onAlternarExpandido = viewModel::alternarExpandidoHistorial,
                                    onSolicitarEliminar = viewModel::solicitarEliminarCierre,
                                    onConfirmarEliminar = viewModel::confirmarEliminarCierre,
                                    onCancelarEliminar = viewModel::cancelarEliminarCierre,
                                    onExportarCsv = {
                                        val nombre = "cierre_taller_${FechaUtil.hoyIso()}.csv"
                                        exportarCsvLauncher.launch(nombre)
                                    },
                                    onMensajeError = viewModel::mostrarMensaje
                                )
                            }

                            PestanaApp.AJUSTES -> {
                                AjustesScreen(
                                    config = config,
                                    sincronizandoTasa = sincronizandoTasa,
                                    onGuardarApi = viewModel::guardarConfigApi,
                                    onAlternarModoOnline = viewModel::alternarModoOnline,
                                    onProbarConexion = { viewModel.refrescarTasa(mostrarExitoToast = true) },
                                    onGuardarParametrosTaller = viewModel::guardarParametrosTaller,
                                    onRestaurarDefecto = viewModel::restaurarValoresPorDefecto,
                                    onAlternarTemaOscuro = viewModel::alternarTemaOscuro,
                                    onExportarJson = {
                                        val nombre = "respaldo_cierre_taller_${FechaUtil.hoyIso()}.json"
                                        exportarJsonLauncher.launch(nombre)
                                    },
                                    onImportarJson = {
                                        importarJsonLauncher.launch(arrayOf("application/json", "*/*"))
                                    },
                                    onBorrarTodosLosDatos = viewModel::borrarTodosLosDatos
                                )
                            }
                        }
                    }
                }
            }

            if (dialogosInicio.mostrarSolicitudTokenInicial) {
                DialogoConfigurarTokenInicial(
                    tasaManualPorDefecto = CalculoTaller.formatearTasa(config.tasaManualCup).replace(",", ""),
                    onGuardarToken = viewModel::guardarTokenInicialYConectar,
                    onUsarOfflineManual = viewModel::pasarAModoOfflineConTasaManual,
                    onCerrar = viewModel::cerrarDialogoTokenInicial
                )
            }

            if (dialogosInicio.mostrarForzarOfflineSinCache) {
                DialogoForzarOfflineSinCache(
                    motivo = dialogosInicio.motivoForzarOffline,
                    tasaActual = CalculoTaller.formatearTasa(config.tasaManualCup).replace(",", ""),
                    onActivarOffline = viewModel::pasarAModoOfflineConTasaManual,
                    onCerrar = viewModel::cerrarDialogoForzarOffline
                )
            }
        }
    }
}

private fun iconosPestana(pestana: PestanaApp): Pair<ImageVector, ImageVector> = when (pestana) {
    PestanaApp.CIERRE -> Icons.Filled.Build to Icons.Outlined.Build
    PestanaApp.ACUMULADO -> Icons.Filled.BarChart to Icons.Outlined.BarChart
    PestanaApp.HISTORIAL -> Icons.Filled.History to Icons.Outlined.History
    PestanaApp.AJUSTES -> Icons.Filled.Settings to Icons.Outlined.Settings
}
