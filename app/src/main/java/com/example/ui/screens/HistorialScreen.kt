package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.CierreEntity
import com.example.data.preferences.ConfiguracionTaller
import com.example.domain.CalculoTaller
import com.example.domain.FechaUtil
import com.example.ui.HistorialFilterState
import com.example.ui.components.FilaMontoDesglose
import com.example.ui.components.TarjetaSeccion
import com.example.ui.components.abrirWhatsAppConMensaje
import com.example.ui.theme.LocalTallerColors
import com.example.ui.theme.TabularNumberStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorialScreen(
    config: ConfiguracionTaller,
    todosLosCierres: List<CierreEntity>,
    cierresFiltrados: List<CierreEntity>,
    filtro: HistorialFilterState,
    onFiltrarTecnico: (String?) -> Unit,
    onFiltrarMes: (String?) -> Unit,
    onFiltrarRango: (String?, String?) -> Unit,
    onLimpiarFiltros: () -> Unit,
    onAlternarExpandido: (Long) -> Unit,
    onSolicitarEliminar: (CierreEntity) -> Unit,
    onConfirmarEliminar: () -> Unit,
    onCancelarEliminar: () -> Unit,
    onExportarCsv: () -> Unit,
    onMensajeError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTallerColors.current
    val context = LocalContext.current
    val decimales = config.cupConDecimales

    var pickerDesde by remember { mutableStateOf(false) }
    var pickerHasta by remember { mutableStateOf(false) }

    val mesesDisponibles = remember(todosLosCierres) {
        todosLosCierres.map { it.mesIso }.distinct().sortedDescending()
    }
    val tecnicosDisponibles = remember(config.tecnicos, todosLosCierres) {
        (config.tecnicos + todosLosCierres.map { it.tecnico }).distinct()
    }
    val hayFiltrosActivos = filtro.tecnicoFiltro != null ||
        filtro.mesFiltro != null ||
        filtro.fechaDesdeIso != null ||
        filtro.fechaHastaIso != null

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 800.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Barra de filtros y botón Exportar CSV
            TarjetaSeccion(elevada = true) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Historial de cierres",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "${cierresFiltrados.size} registro(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Button(
                            onClick = onExportarCsv,
                            enabled = cierresFiltrados.isNotEmpty(),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("exportar_csv_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Exportar CSV")
                        }
                    }

                    // Filtro por técnico
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = filtro.tecnicoFiltro == null,
                            onClick = { onFiltrarTecnico(null) },
                            label = { Text("Todos") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        tecnicosDisponibles.forEach { tec ->
                            FilterChip(
                                selected = filtro.tecnicoFiltro.equals(tec, ignoreCase = true),
                                onClick = {
                                    onFiltrarTecnico(
                                        if (filtro.tecnicoFiltro.equals(tec, ignoreCase = true)) null else tec
                                    )
                                },
                                label = { Text(tec) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    // Filtro por mes
                    if (mesesDisponibles.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = filtro.mesFiltro == null,
                                onClick = { onFiltrarMes(null) },
                                label = { Text("Todos los meses") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            mesesDisponibles.forEach { mes ->
                                FilterChip(
                                    selected = filtro.mesFiltro == mes,
                                    onClick = { onFiltrarMes(if (filtro.mesFiltro == mes) null else mes) },
                                    label = { Text(FechaUtil.formatearMesMostrar(mes)) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    // Rango de fechas y limpiar filtros
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { pickerDesde = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("filtro_desde_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = filtro.fechaDesdeIso?.let { FechaUtil.formatearFechaMostrar(it) } ?: "Desde",
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = { pickerHasta = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("filtro_hasta_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = filtro.fechaHastaIso?.let { FechaUtil.formatearFechaMostrar(it) } ?: "Hasta",
                                maxLines = 1
                            )
                        }

                        if (hayFiltrosActivos) {
                            IconButton(
                                onClick = onLimpiarFiltros,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("limpiar_filtros_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Limpiar filtros",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (cierresFiltrados.isEmpty()) {
                TarjetaSeccion {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = if (todosLosCierres.isEmpty()) {
                                "No hay cierres guardados todavía"
                            } else {
                                "No hay registros que coincidan con los filtros"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (todosLosCierres.isEmpty()) {
                                "Calcula y guarda tu primer cierre del día para construir el historial del taller."
                            } else {
                                "Prueba limpiando los filtros para ver todos los cierres."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(cierresFiltrados, key = { it.id }) { item ->
                        val expandido = filtro.expandidosIds.contains(item.id)
                        TarjetaSeccion(modifier = Modifier.testTag("historial_item_${item.id}")) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = item.tecnico,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                shape = MaterialTheme.shapes.small
                                            ) {
                                                Text(
                                                    text = FechaUtil.formatearFechaMostrar(item.fechaIso),
                                                    style = TabularNumberStyle.copy(
                                                        fontSize = MaterialTheme.typography.labelSmall.fontSize
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Ingreso: ${CalculoTaller.formatearCup(item.ingresoCup, decimales)}",
                                            style = TabularNumberStyle.copy(
                                                fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Restante: ${CalculoTaller.formatearCup(item.restanteCup, decimales)}",
                                            style = TabularNumberStyle.copy(
                                                fontSize = MaterialTheme.typography.bodySmall.fontSize,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = if (item.restanteCup < 0) ext.offlineText else MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    IconButton(
                                        onClick = { onAlternarExpandido(item.id) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("expandir_item_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (expandido) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = if (expandido) "Contraer desglose" else "Expandir desglose"
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = expandido) {
                                    Column(
                                        modifier = Modifier.padding(top = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        HorizontalDivider(color = ext.border)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        FilaMontoDesglose(
                                            etiqueta = "Tasa aplicada",
                                            valorPrincipal = "1 USD = ${CalculoTaller.formatearTasa(item.tasaUsd)} CUP"
                                        )
                                        FilaMontoDesglose(
                                            etiqueta = "Aporte alquiler (${item.numTecnicosDia} téc. / ${item.diasLaborablesMes}d)",
                                            valorPrincipal = CalculoTaller.formatearCup(item.aporteDiarioCup, decimales),
                                            valorSecundario = CalculoTaller.formatearUsd(item.aporteDiarioUsd)
                                        )
                                        FilaMontoDesglose(
                                            etiqueta = "Reserva (${item.reservaPct}%)",
                                            valorPrincipal = CalculoTaller.formatearCup(item.reservaCup, decimales)
                                        )
                                        FilaMontoDesglose(
                                            etiqueta = "Salario (${item.salarioPct}%)",
                                            valorPrincipal = CalculoTaller.formatearCup(item.salarioCup, decimales)
                                        )
                                        FilaMontoDesglose(
                                            etiqueta = "Ganancia dueños (${item.gananciaPct}%)",
                                            valorPrincipal = CalculoTaller.formatearCup(item.gananciaCup, decimales),
                                            destacado = true
                                        )

                                        Spacer(modifier = Modifier.height(6.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    val msg = CalculoTaller.generarMensajeWhatsApp(item, decimales)
                                                    abrirWhatsAppConMensaje(context, msg, onMensajeError)
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = ext.whatsApp,
                                                    contentColor = androidx.compose.ui.graphics.Color.White
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("whatsapp_item_${item.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Share,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("WhatsApp")
                                            }

                                            OutlinedButton(
                                                onClick = { onSolicitarEliminar(item) },
                                                border = BorderStroke(1.dp, ext.offlineText.copy(alpha = 0.5f)),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = ext.offlineText
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("eliminar_item_${item.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Eliminar")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }

    if (pickerDesde) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = filtro.fechaDesdeIso?.let { FechaUtil.fechaIsoAUtcMillis(it) }
        )
        DatePickerDialog(
            onDismissRequest = { pickerDesde = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val nuevaDesde = state.selectedDateMillis?.let { FechaUtil.millisAFechaIso(it) }
                        onFiltrarRango(nuevaDesde, filtro.fechaHastaIso)
                        pickerDesde = false
                    }
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { pickerDesde = false }) { Text("Cancelar") }
            }
        ) { DatePicker(state = state) }
    }

    if (pickerHasta) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = filtro.fechaHastaIso?.let { FechaUtil.fechaIsoAUtcMillis(it) }
        )
        DatePickerDialog(
            onDismissRequest = { pickerHasta = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val nuevaHasta = state.selectedDateMillis?.let { FechaUtil.millisAFechaIso(it) }
                        onFiltrarRango(filtro.fechaDesdeIso, nuevaHasta)
                        pickerHasta = false
                    }
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { pickerHasta = false }) { Text("Cancelar") }
            }
        ) { DatePicker(state = state) }
    }

    filtro.cierreAEliminar?.let { item ->
        AlertDialog(
            onDismissRequest = onCancelarEliminar,
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Eliminar cierre") },
            text = {
                Text(
                    "¿Seguro que deseas eliminar el cierre de ${item.tecnico} del ${FechaUtil.formatearFechaMostrar(item.fechaIso)}?"
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmarEliminar,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirmar_eliminar_btn")
                ) { Text("Eliminar") }
            },
            dismissButton = {
                OutlinedButton(onClick = onCancelarEliminar) { Text("Cancelar") }
            }
        )
    }
}
