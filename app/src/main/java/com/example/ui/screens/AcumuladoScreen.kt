package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.preferences.ConfiguracionTaller
import com.example.domain.CalculoTaller
import com.example.domain.FechaUtil
import com.example.ui.VistaAcumulado
import com.example.ui.components.FilaMontoDesglose
import com.example.ui.components.TarjetaSeccion
import com.example.ui.theme.LocalTallerColors
import com.example.ui.theme.TabularNumberStyle

@Composable
fun AcumuladoScreen(
    config: ConfiguracionTaller,
    mesIso: String,
    vistaActual: VistaAcumulado,
    resumen: CalculoTaller.ResumenMensual,
    onCambiarMes: (Int) -> Unit,
    onCambiarVista: (VistaAcumulado) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTallerColors.current
    val decimales = config.cupConDecimales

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Navegador de mes < Mes Año >
            TarjetaSeccion(elevada = true) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onCambiarMes(-1) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mes_anterior_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Mes anterior"
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = FechaUtil.formatearMesMostrar(mesIso),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.testTag("mes_acumulado_titulo")
                        )
                        Text(
                            text = "${resumen.numeroCierres} cierres registrados",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = { onCambiarMes(1) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mes_siguiente_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Mes siguiente"
                        )
                    }
                }
            }

            // Selector Vista Global vs Por Técnico
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                SegmentedButton(
                    selected = vistaActual == VistaAcumulado.GLOBAL,
                    onClick = { onCambiarVista(VistaAcumulado.GLOBAL) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.testTag("vista_global_tab")
                ) {
                    Text("Vista global")
                }
                SegmentedButton(
                    selected = vistaActual == VistaAcumulado.POR_TECNICO,
                    onClick = { onCambiarVista(VistaAcumulado.POR_TECNICO) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.testTag("vista_tecnico_tab")
                ) {
                    Text("Por técnico")
                }
            }

            if (resumen.numeroCierres == 0) {
                TarjetaSeccion {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Sin cierres en ${FechaUtil.formatearMesMostrar(mesIso)}",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Registra cierres diarios en la pestaña Cierre para ver aquí los acumulados del taller y el rendimiento por técnico.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (vistaActual == VistaAcumulado.GLOBAL) {
                // Tarjeta protagonista: Ingresos brutos totales y cobertura de alquiler mensual
                TarjetaSeccion(elevada = true) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "INGRESOS BRUTOS DEL MES",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = CalculoTaller.formatearCup(resumen.totalIngresosCup, decimales),
                            style = TabularNumberStyle.copy(
                                fontSize = MaterialTheme.typography.displaySmall.fontSize,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )

                        HorizontalDivider(color = ext.border)

                        val progresoAlquiler = if (resumen.metaAlquilerMensualUsd > 0.0) {
                            (resumen.totalAlquilerUsd / resumen.metaAlquilerMensualUsd).toFloat().coerceIn(0f, 1f)
                        } else 1f

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HomeWork,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Aporte total al alquiler",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Text(
                                text = "${CalculoTaller.formatearUsd(resumen.totalAlquilerUsd)} / ${CalculoTaller.formatearUsd(resumen.metaAlquilerMensualUsd)}",
                                style = TabularNumberStyle.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        LinearProgressIndicator(
                            progress = { progresoAlquiler },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = if (resumen.totalAlquilerUsd >= resumen.metaAlquilerMensualUsd) {
                                ext.onlineText
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )

                        Text(
                            text = "Equivalente recaudado: ${CalculoTaller.formatearCup(resumen.totalAlquilerCup, decimales)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Tarjetas en grilla adaptativa para las partidas financieras
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val esAncho = maxWidth >= 520.dp
                    if (esAncho) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MetricaCard(
                                    titulo = "Total reserva",
                                    valor = CalculoTaller.formatearCup(resumen.totalReservaCup, decimales),
                                    modifier = Modifier.weight(1f)
                                )
                                MetricaCard(
                                    titulo = "Total salarios",
                                    valor = CalculoTaller.formatearCup(resumen.totalSalariosCup, decimales),
                                    modifier = Modifier.weight(1f)
                                )
                                MetricaCard(
                                    titulo = "Total ganancia dueños",
                                    valor = CalculoTaller.formatearCup(resumen.totalGananciaCup, decimales),
                                    destacado = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MetricaCard(
                                    titulo = "Nº de cierres",
                                    valor = "${resumen.numeroCierres}",
                                    modifier = Modifier.weight(1f)
                                )
                                MetricaCard(
                                    titulo = "Promedio diario",
                                    valor = CalculoTaller.formatearCup(resumen.promedioDiarioCup, decimales),
                                    modifier = Modifier.weight(1f)
                                )
                                MetricaMejorDia(
                                    fechaIso = resumen.mejorDiaFechaIso,
                                    montoCup = resumen.mejorDiaMontoCup,
                                    decimales = decimales,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricaCard(
                                    titulo = "Total reserva",
                                    valor = CalculoTaller.formatearCup(resumen.totalReservaCup, decimales),
                                    modifier = Modifier.weight(1f)
                                )
                                MetricaCard(
                                    titulo = "Total salarios",
                                    valor = CalculoTaller.formatearCup(resumen.totalSalariosCup, decimales),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            MetricaCard(
                                titulo = "Total ganancia dueños",
                                valor = CalculoTaller.formatearCup(resumen.totalGananciaCup, decimales),
                                destacado = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricaCard(
                                    titulo = "Nº de cierres",
                                    valor = "${resumen.numeroCierres}",
                                    modifier = Modifier.weight(1f)
                                )
                                MetricaCard(
                                    titulo = "Promedio diario",
                                    valor = CalculoTaller.formatearCup(resumen.promedioDiarioCup, decimales),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            MetricaMejorDia(
                                fechaIso = resumen.mejorDiaFechaIso,
                                montoCup = resumen.mejorDiaMontoCup,
                                decimales = decimales,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else {
                // Vista Por Técnico: desglose detallado de cada técnico en el mes
                resumen.porTecnico.forEach { tec ->
                    TarjetaSeccion(elevada = tec.cierresCount > 0) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = tec.tecnico,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = "${tec.cierresCount} cierres",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = ext.border)

                            FilaMontoDesglose(
                                etiqueta = "Ingresos totales",
                                valorPrincipal = CalculoTaller.formatearCup(tec.ingresosCup, decimales),
                                destacado = true
                            )
                            FilaMontoDesglose(
                                etiqueta = "Alquiler aportado",
                                valorPrincipal = CalculoTaller.formatearCup(tec.alquilerAportadoCup, decimales),
                                valorSecundario = CalculoTaller.formatearUsd(tec.alquilerAportadoUsd)
                            )
                            FilaMontoDesglose(
                                etiqueta = "Reserva acumulada",
                                valorPrincipal = CalculoTaller.formatearCup(tec.reservaCup, decimales)
                            )
                            FilaMontoDesglose(
                                etiqueta = "Salario acumulado",
                                valorPrincipal = CalculoTaller.formatearCup(tec.salarioCup, decimales)
                            )
                            FilaMontoDesglose(
                                etiqueta = "Ganancia dueños",
                                valorPrincipal = CalculoTaller.formatearCup(tec.gananciaCup, decimales),
                                destacado = true
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MetricaCard(
    titulo: String,
    valor: String,
    destacado: Boolean = false,
    modifier: Modifier = Modifier
) {
    TarjetaSeccion(modifier = modifier, elevada = destacado) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valor,
                style = TabularNumberStyle.copy(
                    fontSize = MaterialTheme.typography.titleLarge.fontSize,
                    fontWeight = FontWeight.Bold
                ),
                color = if (destacado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun MetricaMejorDia(
    fechaIso: String?,
    montoCup: Double,
    decimales: Boolean,
    modifier: Modifier = Modifier
) {
    val ext = LocalTallerColors.current
    TarjetaSeccion(modifier = modifier) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, ext.border)
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = "Mejor día",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Mejor día del mes",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (fechaIso != null) {
                        "${FechaUtil.formatearFechaMostrar(fechaIso)} — ${CalculoTaller.formatearCup(montoCup, decimales)}"
                    } else {
                        "—"
                    },
                    style = TabularNumberStyle.copy(
                        fontSize = MaterialTheme.typography.titleMedium.fontSize,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
