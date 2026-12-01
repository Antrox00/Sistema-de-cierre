package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Registro persistido en SQLite (Room) para el cierre diario de un técnico.
 * Índice único compuesto por (fechaIso, tecnico) para detectar sobrescrituras de forma segura.
 */
@Entity(
    tableName = "cierres",
    indices = [
        Index(value = ["fechaIso", "tecnico"], unique = true),
        Index(value = ["mesIso"])
    ]
)
data class CierreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fechaIso: String,
    val mesIso: String,
    val tecnico: String,
    val ingresoCup: Double,
    val tasaUsd: Double,
    val alquilerMensualUsd: Double,
    val diasLaborablesMes: Int,
    val alquilerDiarioTallerUsd: Double,
    val numTecnicosDia: Int,
    val aporteDiarioUsd: Double,
    val aporteDiarioCup: Double,
    val restanteCup: Double,
    val restanteRealCup: Double,
    val reservaPct: Int,
    val salarioPct: Int,
    val gananciaPct: Int,
    val reservaCup: Double,
    val salarioCup: Double,
    val gananciaCup: Double,
    val actualizadoEnMs: Long = System.currentTimeMillis()
)
