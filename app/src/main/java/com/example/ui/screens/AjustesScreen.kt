package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.preferences.ConfiguracionTaller
import com.example.data.preferences.TipoTasaElToque
import com.example.domain.FechaUtil
import com.example.ui.components.TarjetaSeccion
import com.example.ui.theme.LocalTallerColors
import com.example.ui.theme.TabularNumberStyle
import java.util.Calendar

@Composable
fun AjustesScreen(
    config: ConfiguracionTaller,
    sincronizandoTasa: Boolean,
    onGuardarApi: (
        token: String,
        endpoint: String,
        tipoTasa: TipoTasaElToque,
        modoOnline: Boolean,
        ahorroDatos: Boolean,
        tasaManualStr: String
    ) -> Unit,
    onAlternarModoOnline: (Boolean) -> Unit,
    onProbarConexion: () -> Unit,
    onGuardarParametrosTaller: (
        tecnicos: List<String>,
        alquilerUsdStr: String,
        diasManual: Boolean,
        diasCustomStr: String,
        reservaStr: String,
        salarioStr: String,
        gananciaStr: String,
        noPermitirNegativos: Boolean,
        cupConDecimales: Boolean
    ) -> Unit,
    onRestaurarDefecto: () -> Unit,
    onAlternarTemaOscuro: (Boolean) -> Unit,
    onExportarJson: () -> Unit,
    onImportarJson: () -> Unit,
    onBorrarTodosLosDatos: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTallerColors.current

    // Estados locales editables sincronizados con DataStore
    var tokenInput by remember { mutableStateOf(config.tokenElToque) }
    var mostrarToken by remember { mutableStateOf(false) }
    var endpointInput by remember { mutableStateOf(config.endpointElToque) }
    var tipoTasa by remember { mutableStateOf(config.tipoTasa) }
    var modoOnline by remember { mutableStateOf(config.modoOnline) }
    var ahorroDatos by remember { mutableStateOf(config.ahorroDatosManual) }
    var tasaManualInput by remember { mutableStateOf(config.tasaManualCup.toString()) }

    val tecnicosEditables = remember { mutableStateListOf<String>() }
    var nuevoTecnicoInput by remember { mutableStateOf("") }
    var alquilerInput by remember { mutableStateOf(config.alquilerMensualUsd.toString()) }
    var diasManual by remember { mutableStateOf(config.diasLaborablesManual) }
    var diasCustomInput by remember { mutableStateOf(config.diasLaborablesCustom.toString()) }
    var reservaInput by remember { mutableStateOf(config.reservaPct.toString()) }
    var salarioInput by remember { mutableStateOf(config.salarioPct.toString()) }
    var gananciaInput by remember { mutableStateOf(config.gananciaPct.toString()) }
    var noNegativos by remember { mutableStateOf(config.noPermitirNegativos) }
    var cupDecimales by remember { mutableStateOf(config.cupConDecimales) }

    var confirmarBorrarPaso1 by remember { mutableStateOf(false) }
    var confirmarBorrarPaso2 by remember { mutableStateOf(false) }

    LaunchedEffect(config) {
        tokenInput = config.tokenElToque
        endpointInput = config.endpointElToque
        tipoTasa = config.tipoTasa
        modoOnline = config.modoOnline
        ahorroDatos = config.ahorroDatosManual
        tasaManualInput = if (config.tasaManualCup % 1.0 == 0.0) {
            config.tasaManualCup.toInt().toString()
        } else {
            config.tasaManualCup.toString()
        }
        tecnicosEditables.clear()
        tecnicosEditables.addAll(config.tecnicos)
        alquilerInput = if (config.alquilerMensualUsd % 1.0 == 0.0) {
            config.alquilerMensualUsd.toInt().toString()
        } else {
            config.alquilerMensualUsd.toString()
        }
        diasManual = config.diasLaborablesManual
        diasCustomInput = config.diasLaborablesCustom.toString()
        reservaInput = config.reservaPct.toString()
        salarioInput = config.salarioPct.toString()
        gananciaInput = config.gananciaPct.toString()
        noNegativos = config.noPermitirNegativos
        cupDecimales = config.cupConDecimales
    }

    val sumaPorcentajes = (reservaInput.toIntOrNull() ?: 0) +
        (salarioInput.toIntOrNull() ?: 0) +
        (gananciaInput.toIntOrNull() ?: 0)

    val calHoy = Calendar.getInstance()
    val diasLabAutoHoy = FechaUtil.calcularDiasLaborablesSinDomingos(
        calHoy.get(Calendar.YEAR),
        calHoy.get(Calendar.MONTH) + 1
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 800.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // SECCIÓN A: API Y CONECTIVIDAD
            TarjetaSeccion(elevada = true) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cloud,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "A) API El Toque y conectividad",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (modoOnline) "Modo Online" else "Modo Offline",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (modoOnline) {
                                    "Consulta El Toque y cachea la última tasa válida"
                                } else {
                                    "Usa siempre la tasa USD manual configurada abajo"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = modoOnline,
                            onCheckedChange = {
                                modoOnline = it
                                onAlternarModoOnline(it)
                            },
                            modifier = Modifier.testTag("switch_modo_online")
                        )
                    }

                    if (modoOnline) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Modo ahorro (solo refresco manual)",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Ideal para redes lentas en Cuba; desactiva el refresco automático cada 30 min",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = ahorroDatos,
                                onCheckedChange = { ahorroDatos = it },
                                modifier = Modifier.testTag("switch_ahorro_datos")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = { Text("Token API El Toque") },
                        singleLine = true,
                        visualTransformation = if (mostrarToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { mostrarToken = !mostrarToken }) {
                                Icon(
                                    imageVector = if (mostrarToken) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Ver u ocultar token"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ajustes_token_input")
                    )

                    OutlinedTextField(
                        value = endpointInput,
                        onValueChange = { endpointInput = it },
                        label = { Text("Endpoint TRMI") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ajustes_endpoint_input")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Valor de tasa a utilizar",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TipoTasaElToque.entries.forEach { opcion ->
                                FilterChip(
                                    selected = tipoTasa == opcion,
                                    onClick = { tipoTasa = opcion },
                                    label = { Text(opcion.etiqueta) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = tasaManualInput,
                        onValueChange = { tasaManualInput = it },
                        label = {
                            Text(
                                if (!modoOnline) "Tasa USD manual (CUP) — Activa"
                                else "Tasa USD de respaldo manual (CUP)"
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ajustes_tasa_manual_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                onGuardarApi(
                                    tokenInput,
                                    endpointInput,
                                    tipoTasa,
                                    modoOnline,
                                    ahorroDatos,
                                    tasaManualInput
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("guardar_api_btn")
                        ) {
                            Text("Guardar API")
                        }

                        OutlinedButton(
                            onClick = {
                                onGuardarApi(
                                    tokenInput,
                                    endpointInput,
                                    tipoTasa,
                                    modoOnline,
                                    ahorroDatos,
                                    tasaManualInput
                                )
                                onProbarConexion()
                            },
                            enabled = !sincronizandoTasa,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("probar_conexion_btn")
                        ) {
                            if (sincronizandoTasa) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.WifiFind,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Probar conexión")
                        }
                    }

                    // Panel visible de LOG de conectividad (últimos 20 eventos)
                    HorizontalDivider(color = ext.border)
                    Text(
                        text = "Log de conectividad (últimos ${config.logConectividad.size}/20 eventos)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, ext.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("panel_log_conectividad")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (config.logConectividad.isEmpty()) {
                                Text(
                                    text = "Sin eventos registrados todavía.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                config.logConectividad.forEach { ev ->
                                    Text(
                                        text = "[${ev.timestamp}] ${ev.mensaje}",
                                        style = TabularNumberStyle.copy(
                                            fontSize = MaterialTheme.typography.labelSmall.fontSize
                                        ),
                                        color = if (ev.esError) ext.offlineText else ext.onlineText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // SECCIÓN B: PARÁMETROS DEL TALLER
            TarjetaSeccion {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "B) Parámetros del taller",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    // Control numérico de técnicos + lista editable sincronizada
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Número de técnicos base",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (tecnicosEditables.size > 1) {
                                        tecnicosEditables.removeAt(tecnicosEditables.lastIndex)
                                    }
                                },
                                enabled = tecnicosEditables.size > 1,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Quitar técnico")
                            }
                            Text(
                                text = "${tecnicosEditables.size}",
                                style = TabularNumberStyle.copy(
                                    fontSize = MaterialTheme.typography.titleLarge.fontSize,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            IconButton(
                                onClick = {
                                    val num = tecnicosEditables.size + 1
                                    tecnicosEditables.add("Técnico $num")
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Añadir técnico")
                            }
                        }
                    }

                    // Lista editable de nombres de técnicos
                    tecnicosEditables.forEachIndexed { idx, nombre ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = nombre,
                                onValueChange = { tecnicosEditables[idx] = it },
                                label = { Text("Técnico ${idx + 1}") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("nombre_tecnico_input_$idx")
                            )
                            if (tecnicosEditables.size > 1) {
                                IconButton(
                                    onClick = { tecnicosEditables.removeAt(idx) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteForever,
                                        contentDescription = "Eliminar técnico ${idx + 1}",
                                        tint = ext.offlineText
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = nuevoTecnicoInput,
                            onValueChange = { nuevoTecnicoInput = it },
                            label = { Text("Agregar nuevo técnico") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val limpio = nuevoTecnicoInput.trim()
                                if (limpio.isNotEmpty() && !tecnicosEditables.contains(limpio)) {
                                    tecnicosEditables.add(limpio)
                                    nuevoTecnicoInput = ""
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Agregar")
                        }
                    }

                    HorizontalDivider(color = ext.border)

                    OutlinedTextField(
                        value = alquilerInput,
                        onValueChange = { alquilerInput = it },
                        label = { Text("Alquiler mensual (USD)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alquiler_mensual_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Días laborables manuales",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (diasManual) {
                                    "Usando valor fijo manual"
                                } else {
                                    "Automático excluyendo domingos (este mes: $diasLabAutoHoy días)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = diasManual,
                            onCheckedChange = { diasManual = it },
                            modifier = Modifier.testTag("switch_dias_manual")
                        )
                    }

                    if (diasManual) {
                        OutlinedTextField(
                            value = diasCustomInput,
                            onValueChange = { diasCustomInput = it },
                            label = { Text("Días laborables del mes") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dias_manual_input")
                        )
                    }

                    HorizontalDivider(color = ext.border)

                    Text(
                        text = "Porcentajes de reparto sobre el restante (deben sumar 100%)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = reservaInput,
                            onValueChange = { reservaInput = it },
                            label = { Text("Reserva %") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reserva_pct_input")
                        )
                        OutlinedTextField(
                            value = salarioInput,
                            onValueChange = { salarioInput = it },
                            label = { Text("Salario %") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("salario_pct_input")
                        )
                        OutlinedTextField(
                            value = gananciaInput,
                            onValueChange = { gananciaInput = it },
                            label = { Text("Dueños %") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ganancia_pct_input")
                        )
                    }

                    Text(
                        text = "Suma actual: $sumaPorcentajes% ${if (sumaPorcentajes == 100) "✓" else "(debe ser 100%)"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (sumaPorcentajes == 100) ext.onlineText else ext.offlineText
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "No permitir restante negativo",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Si es negativo, fija el restante en 0 CUP para el desglose",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = noNegativos,
                            onCheckedChange = { noNegativos = it },
                            modifier = Modifier.testTag("switch_no_negativos")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mostrar 2 decimales en CUP",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Desactivado muestra enteros redondeados; USD siempre 2 decimales",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = cupDecimales,
                            onCheckedChange = { cupDecimales = it },
                            modifier = Modifier.testTag("switch_cup_decimales")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                onGuardarParametrosTaller(
                                    tecnicosEditables.toList(),
                                    alquilerInput,
                                    diasManual,
                                    diasCustomInput,
                                    reservaInput,
                                    salarioInput,
                                    gananciaInput,
                                    noNegativos,
                                    cupDecimales
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("guardar_parametros_btn")
                        ) {
                            Text("Guardar parámetros")
                        }

                        OutlinedButton(
                            onClick = onRestaurarDefecto,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("restaurar_defecto_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Por defecto")
                        }
                    }
                }
            }

            // SECCIÓN C: APARIENCIA Y DATOS
            TarjetaSeccion {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "C) Apariencia y respaldo",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tema oscuro industrial",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (config.temaOscuro) "Oscuro activado" else "Tema claro activado",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.temaOscuro,
                            onCheckedChange = onAlternarTemaOscuro,
                            modifier = Modifier.testTag("switch_tema_oscuro")
                        )
                    }

                    HorizontalDivider(color = ext.border)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportarJson,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("exportar_json_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Backup,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Exportar JSON")
                        }

                        OutlinedButton(
                            onClick = onImportarJson,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("importar_json_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.UploadFile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Importar JSON")
                        }
                    }

                    OutlinedButton(
                        onClick = { confirmarBorrarPaso1 = true },
                        border = BorderStroke(1.dp, ext.offlineText),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.offlineText),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("borrar_todo_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Borrar todos los datos")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Doble confirmación para borrar todos los datos
    if (confirmarBorrarPaso1) {
        AlertDialog(
            onDismissRequest = { confirmarBorrarPaso1 = false },
            title = { Text("¿Borrar todos los datos?") },
            text = {
                Text("Se eliminarán todos los cierres del historial, ajustes, caché de tasa y técnicos personalizados.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmarBorrarPaso1 = false
                        confirmarBorrarPaso2 = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Continuar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarBorrarPaso1 = false }) { Text("Cancelar") }
            }
        )
    }

    if (confirmarBorrarPaso2) {
        AlertDialog(
            onDismissRequest = { confirmarBorrarPaso2 = false },
            title = { Text("Confirmación definitiva") },
            text = {
                Text("Esta acción no se puede deshacer. ¿Confirmas que deseas vaciar la base de datos por completo?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmarBorrarPaso2 = false
                        onBorrarTodosLosDatos()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirmar_borrar_todo_btn")
                ) { Text("Sí, borrar todo") }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmarBorrarPaso2 = false }) { Text("Cancelar") }
            }
        )
    }
}
