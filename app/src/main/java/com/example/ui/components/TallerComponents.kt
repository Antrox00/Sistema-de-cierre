package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalTallerColors
import com.example.ui.theme.TabularNumberStyle

fun abrirWhatsAppConMensaje(context: Context, mensaje: String, onError: (String) -> Unit) {
    val uri = Uri.parse("https://wa.me/?text=${Uri.encode(mensaje)}")
    val intentWa = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intentWa)
    } catch (_: ActivityNotFoundException) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, mensaje)
        }
        try {
            context.startActivity(Intent.createChooser(shareIntent, "Compartir cierre"))
        } catch (_: Exception) {
            onError("No se encontró aplicación para compartir el mensaje.")
        }
    }
}

@Composable
fun BadgeEstadoApi(
    modoOnline: Boolean,
    tieneCache: Boolean,
    modifier: Modifier = Modifier
) {
    val ext = LocalTallerColors.current
    val (texto, fondo, colorTexto, icono) = when {
        modoOnline -> QuadEstado(
            "Online",
            ext.onlineContainer,
            ext.onlineText,
            Icons.Default.CloudDone
        )
        tieneCache -> QuadEstado(
            "Offline",
            ext.offlineContainer,
            ext.offlineText,
            Icons.Default.CloudOff
        )
        else -> QuadEstado(
            "Offline",
            ext.offlineContainer,
            ext.offlineText,
            Icons.Default.CloudOff
        )
    }

    Surface(
        modifier = modifier.testTag("badge_estado_api"),
        color = fondo,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, colorTexto.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(colorTexto)
            )
            Icon(
                imageVector = icono,
                contentDescription = texto,
                tint = colorTexto,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = texto,
                style = MaterialTheme.typography.labelMedium,
                color = colorTexto,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private data class QuadEstado(
    val texto: String,
    val fondo: androidx.compose.ui.graphics.Color,
    val colorTexto: androidx.compose.ui.graphics.Color,
    val icono: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
fun TarjetaSeccion(
    modifier: Modifier = Modifier,
    elevada: Boolean = false,
    content: @Composable () -> Unit
) {
    val ext = LocalTallerColors.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (elevada) ext.surfaceElevated else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, ext.border)
    ) {
        content()
    }
}

@Composable
fun FilaMontoDesglose(
    etiqueta: String,
    valorPrincipal: String,
    valorSecundario: String? = null,
    destacado: Boolean = false,
    esAlerta: Boolean = false
) {
    val ext = LocalTallerColors.current
    val colorValor = when {
        esAlerta -> ext.offlineText
        destacado -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = etiqueta,
            style = if (destacado) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (destacado) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = valorPrincipal,
                style = TabularNumberStyle.copy(
                    fontSize = if (destacado) MaterialTheme.typography.titleMedium.fontSize else MaterialTheme.typography.bodyLarge.fontSize,
                    fontWeight = if (destacado) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = colorValor
            )
            if (!valorSecundario.isNullOrBlank()) {
                Text(
                    text = "≈ $valorSecundario",
                    style = TabularNumberStyle.copy(
                        fontSize = MaterialTheme.typography.bodySmall.fontSize
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun DialogoConfigurarTokenInicial(
    tasaManualPorDefecto: String,
    onGuardarToken: (String) -> Unit,
    onUsarOfflineManual: (String) -> Unit,
    onCerrar: () -> Unit
) {
    var tokenInput by remember { mutableStateOf("") }
    var tasaInput by remember { mutableStateOf(tasaManualPorDefecto) }
    var mostrarToken by remember { mutableStateOf(false) }
    var mostrarCampoOffline by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onCerrar,
        icon = {
            Icon(
                imageVector = Icons.Default.Key,
                contentDescription = "Token El Toque",
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Conectar API El Toque",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "La app inicia en modo online. Pega tu token de El Toque para obtener la tasa USD/CUP o cambia a modo offline con tasa manual.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                                contentDescription = "Mostrar u ocultar token"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_token_input")
                )

                if (mostrarCampoOffline) {
                    OutlinedTextField(
                        value = tasaInput,
                        onValueChange = { tasaInput = it },
                        label = { Text("Tasa USD manual (CUP)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_tasa_manual_input")
                    )
                }
            }
        },
        confirmButton = {
            if (!mostrarCampoOffline) {
                Button(
                    onClick = { onGuardarToken(tokenInput) },
                    modifier = Modifier.testTag("dialog_conectar_token_btn")
                ) {
                    Text("Conectar")
                }
            } else {
                Button(
                    onClick = { onUsarOfflineManual(tasaInput) },
                    modifier = Modifier.testTag("dialog_confirmar_offline_btn")
                ) {
                    Text("Usar tasa manual")
                }
            }
        },
        dismissButton = {
            if (!mostrarCampoOffline) {
                OutlinedButton(
                    onClick = { mostrarCampoOffline = true },
                    modifier = Modifier.testTag("dialog_pasar_offline_btn")
                ) {
                    Text("Modo offline")
                }
            } else {
                TextButton(onClick = { mostrarCampoOffline = false }) {
                    Text("Volver al token")
                }
            }
        }
    )
}

@Composable
fun DialogoForzarOfflineSinCache(
    motivo: String,
    tasaActual: String,
    onActivarOffline: (String) -> Unit,
    onCerrar: () -> Unit
) {
    var tasaInput by remember { mutableStateOf(tasaActual) }
    AlertDialog(
        onDismissRequest = onCerrar,
        icon = {
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = "Sin tasa cacheada",
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Sin conexión ni tasa cacheada") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "No se pudo obtener la tasa de El Toque ($motivo) y no hay ningún valor guardado en caché.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Pasa a modo offline e introduce una tasa USD manual para continuar calculando.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = tasaInput,
                    onValueChange = { tasaInput = it },
                    label = { Text("Tasa USD manual (CUP)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onActivarOffline(tasaInput) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Activar Offline")
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text("Cancelar")
            }
        }
    )
}
