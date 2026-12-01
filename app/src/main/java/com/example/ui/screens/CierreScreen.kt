package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.preferences.ConfiguracionTaller
import com.example.domain.CalculoTaller
import com.example.domain.FechaUtil
import com.example.ui.CierreFormState
import com.example.ui.components.BadgeEstadoApi
import com.example.ui.components.FilaMontoDesglose
import com.example.ui.components.TarjetaSeccion
import com.example.ui.components.abrirWhatsAppConMensaje
import com.example.ui.theme.LocalTallerColors
import com.example.ui.theme.TabularNumberStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CierreScreen(
    config: ConfiguracionTaller,
    form: CierreFormState,
    sincronizandoTasa: Boolean,
    diasLaborablesEfectivos: Int,
    onFechaCambiada: (String) -> Unit,
    onRefrescarTasa: () -> Unit,
    onTecnicoSeleccionado: (String) -> Unit,
    onCambiarTecnicosDia: (Int) -> Unit,
    onRestablecerTecnicosDia: () -> Unit,
    onIngresoCambiado: (String) -> Unit,
    onCalcular: () -> Unit,
    onGuardarCierre: () -> Unit,
    onConfirmarSobrescribir: () -> Unit,
    onCancelarSobrescribir: () -> Unit,
    onMensajeError: (String) -> Unit,
    onAbrirAjustes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTallerColors.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var mostrarDatePicker by remember { mutableStateOf(false) }

    val tasaEfectiva = config.tasaActivaCup
    val alquilerDiarioTallerUsd = config.alquilerMensualUsd / diasLaborablesEfectivos.coerceAtLeast(1)
    val alquilerDiarioTallerCup = alquilerDiarioTallerUsd * tasaEfectiva

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 700.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cabecera de tasa y estado API con fondo degradado industrial sutil
            TarjetaSeccion(elevada = true) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.0f)
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, ext.border),
                                modifier = Modifier
                                    .testTag("selector_fecha_cierre")
                                    .clickable { mostrarDatePicker = true }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarToday,
                                        contentDescription = "Cambiar fecha del cierre",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = FechaUtil.formatearFechaMostrar(form.fechaIso),
                                        style = TabularNumberStyle.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = MaterialTheme.typography.titleSmall.fontSize
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            BadgeEstadoApi(
                                modoOnline = config.modoOnline,
                                tieneCache = config.tieneCacheValida
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (config.modoOnline) {
                                        "TASA USD / CUP (${config.tipoTasa.etiqueta.uppercase()})"
                                    } else {
                                        "TASA MANUAL OFFLINE"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "1 USD = ${CalculoTaller.formatearTasa(tasaEfectiva)} CUP",
                                    style = TabularNumberStyle.copy(
                                        fontSize = MaterialTheme.typography.headlineMedium.fontSize,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("tasa_actual_texto")
                                )
                                val textoAct = when {
                                    !config.modoOnline -> "Modo offline — editable en Ajustes"
                                    config.ultimaActualizacionTasa.isNotBlank() ->
                                        "Actualizada: ${config.ultimaActualizacionTasa}"
                                    config.tokenElToque.isBlank() ->
                                        "Sin token El Toque (usando tasa base)"
                                    else -> "Pendiente de sincronización"
                                }
                                Text(
                                    text = textoAct,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (config.modoOnline) {
                                IconButton(
                                    onClick = onRefrescarTasa,
                                    enabled = !sincronizandoTasa,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("refrescar_tasa_btn")
                                ) {
                                    if (sincronizandoTasa) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            strokeWidth = 2.5.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Refrescar tasa El Toque",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        // Resumen rápido de la meta fija diaria de alquiler del taller
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, ext.border)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Meta alquiler hoy ($diasLaborablesEfectivos días lab.)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${CalculoTaller.formatearUsd(alquilerDiarioTallerUsd)} (${CalculoTaller.formatearCup(alquilerDiarioTallerCup, config.cupConDecimales)})",
                                    style = TabularNumberStyle.copy(
                                        fontSize = MaterialTheme.typography.labelMedium.fontSize,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (config.modoOnline && config.tokenElToque.isBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ext.warningContainer,
                                border = BorderStroke(1.dp, ext.warningText.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onAbrirAjustes() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = ext.warningText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Falta el token de El Toque. Toca aquí para configurarlo en Ajustes.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.warningText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Formulario de cálculo diario
            TarjetaSeccion {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Datos del cierre",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    // Selector de técnico
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Técnico",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            config.tecnicos.forEach { tecnico ->
                                val seleccionado = tecnico == form.tecnicoSeleccionado
                                FilterChip(
                                    selected = seleccionado,
                                    onClick = { onTecnicoSeleccionado(tecnico) },
                                    label = {
                                        Text(
                                            text = tecnico,
                                            fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("tecnico_chip_$tecnico")
                                )
                            }
                        }
                    }

                    // Control flexible de técnicos que dividen la meta de alquiler del día
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ext.surfaceElevated,
                        border = BorderStroke(1.dp, ext.border)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Técnicos que cubren el alquiler hoy",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                val aportePreview = alquilerDiarioTallerCup / form.numTecnicosDia.coerceAtLeast(1)
                                Text(
                                    text = "Cuota hoy: ${CalculoTaller.formatearCup(aportePreview, config.cupConDecimales)} c/u",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (form.numTecnicosEditadoManual) {
                                    Text(
                                        text = "Ajustado manual (toca para restablecer a ${config.tecnicos.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .clickable { onRestablecerTecnicosDia() }
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onCambiarTecnicosDia(-1) },
                                    enabled = form.numTecnicosDia > 1,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("menos_tecnicos_dia_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = "Reducir técnicos del día"
                                    )
                                }
                                Text(
                                    text = "${form.numTecnicosDia}",
                                    style = TabularNumberStyle.copy(
                                        fontSize = MaterialTheme.typography.titleLarge.fontSize,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                IconButton(
                                    onClick = { onCambiarTecnicosDia(1) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("mas_tecnicos_dia_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Aumentar técnicos del día"
                                    )
                                }
                            }
                        }
                    }

                    // Ingreso total del día en CUP
                    OutlinedTextField(
                        value = form.ingresoInput,
                        onValueChange = onIngresoCambiado,
                        label = { Text("Ingreso total del día (CUP)") },
                        placeholder = { Text("Ej: 12000") },
                        suffix = { Text("CUP", fontWeight = FontWeight.SemiBold) },
                        singleLine = true,
                        isError = form.errorIngreso != null,
                        supportingText = form.errorIngreso?.let { err -> { Text(err) } },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                onCalcular()
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ingreso_cup_input")
                    )

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onCalcular()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("calcular_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Calcular",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }

            // Tarjeta de desglose financiero
            AnimatedVisibility(
                visible = form.resultado != null,
                enter = fadeIn() + expandVertically()
            ) {
                form.resultado?.let { res ->
                    TarjetaSeccion(elevada = true) {
                        Column(
                            modifier = Modifier
                                .padding(16.dp)
                                .testTag("desglose_card"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Desglose financiero",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = res.tecnico,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (res.esRestanteNegativo) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ext.warningContainer,
                                    border = BorderStroke(1.dp, ext.warningText.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = "Advertencia saldo negativo",
                                            tint = ext.warningText
                                        )
                                        val msg = if (res.fueLimitadoACero) {
                                            "El ingreso no cubrió el aporte del alquiler (déficit real: ${CalculoTaller.formatearCup(res.restanteRealCup, config.cupConDecimales)}). Ajustado a 0 CUP según configuración."
                                        } else {
                                            "El ingreso no cubrió el aporte del alquiler. El restante es negativo; puedes ajustarlo o guardarlo así."
                                        }
                                        Text(
                                            text = msg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.warningText
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = ext.border)

                            FilaMontoDesglose(
                                etiqueta = "Ingreso bruto",
                                valorPrincipal = CalculoTaller.formatearCup(res.ingresoCup, config.cupConDecimales),
                                valorSecundario = CalculoTaller.formatearUsd(res.ingresoUsd)
                            )
                            FilaMontoDesglose(
                                etiqueta = "Tasa usada",
                                valorPrincipal = "1 USD = ${CalculoTaller.formatearTasa(res.tasaUsd)} CUP"
                            )
                            FilaMontoDesglose(
                                etiqueta = "Aporte alquiler (${res.numTecnicosDia} téc.)",
                                valorPrincipal = "- ${CalculoTaller.formatearCup(res.aporteDiarioCup, config.cupConDecimales)}",
                                valorSecundario = "${CalculoTaller.formatearUsd(res.aporteDiarioUsd)} de ${CalculoTaller.formatearUsd(res.alquilerDiarioTallerUsd)}"
                            )

                            HorizontalDivider(color = ext.border)

                            FilaMontoDesglose(
                                etiqueta = "Restante tras alquiler",
                                valorPrincipal = CalculoTaller.formatearCup(res.restanteCup, config.cupConDecimales),
                                valorSecundario = CalculoTaller.formatearUsd(res.restanteUsd),
                                destacado = true,
                                esAlerta = res.restanteCup < 0.0
                            )

                            HorizontalDivider(color = ext.border)

                            FilaMontoDesglose(
                                etiqueta = "Reserva (${res.reservaPct}%)",
                                valorPrincipal = CalculoTaller.formatearCup(res.reservaCup, config.cupConDecimales),
                                valorSecundario = CalculoTaller.formatearUsd(res.reservaUsd)
                            )
                            FilaMontoDesglose(
                                etiqueta = "Salario trabajador (${res.salarioPct}%)",
                                valorPrincipal = CalculoTaller.formatearCup(res.salarioCup, config.cupConDecimales),
                                valorSecundario = CalculoTaller.formatearUsd(res.salarioUsd)
                            )
                            FilaMontoDesglose(
                                etiqueta = "Ganancia dueños (${res.gananciaPct}%)",
                                valorPrincipal = CalculoTaller.formatearCup(res.gananciaCup, config.cupConDecimales),
                                valorSecundario = CalculoTaller.formatearUsd(res.gananciaUsd),
                                destacado = true
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onGuardarCierre,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("guardar_cierre_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Save,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Guardar cierre")
                                }

                                Button(
                                    onClick = {
                                        val msg = CalculoTaller.generarMensajeWhatsApp(
                                            res.aEntidad(),
                                            config.cupConDecimales
                                        )
                                        abrirWhatsAppConMensaje(context, msg, onMensajeError)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ext.whatsApp,
                                        contentColor = androidx.compose.ui.graphics.Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("compartir_whatsapp_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("WhatsApp")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (mostrarDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = FechaUtil.fechaIsoAUtcMillis(form.fechaIso)
        )
        DatePickerDialog(
            onDismissRequest = { mostrarDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            onFechaCambiada(FechaUtil.millisAFechaIso(millis))
                        }
                        mostrarDatePicker = false
                    }
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    form.cierreParaSobrescribir?.let { existente ->
        AlertDialog(
            onDismissRequest = onCancelarSobrescribir,
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Cierre ya registrado") },
            text = {
                Text(
                    "Ya existe un cierre guardado para ${existente.tecnico} el ${FechaUtil.formatearFechaMostrar(existente.fechaIso)} con ingreso de ${CalculoTaller.formatearCup(existente.ingresoCup, config.cupConDecimales)}. ¿Deseas sobrescribirlo?"
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmarSobrescribir,
                    modifier = Modifier.testTag("confirmar_sobrescribir_btn")
                ) {
                    Text("Sobrescribir")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = onCancelarSobrescribir) {
                    Text("Cancelar")
                }
            }
        )
    }
}
