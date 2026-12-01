package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Utilidades de fecha y calendario compatibles con API 24+ sin requerir desugaring.
 * Implementa el cálculo dinámico de días laborables excluyendo domingos.
 */
object FechaUtil {

    private val localeEs = Locale("es", "CU")

    private val nombresMeses = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )

    fun hoyIso(): String {
        val cal = Calendar.getInstance()
        return formatearCalendarIso(cal)
    }

    fun mesActualIso(): String = hoyIso().substring(0, 7)

    fun horaActual(): String {
        val sdf = SimpleDateFormat("HH:mm:ss", localeEs)
        return sdf.format(Date())
    }

    fun fechaHoraCorta(): String {
        val sdf = SimpleDateFormat("dd/MM HH:mm:ss", localeEs)
        return sdf.format(Date())
    }

    fun formatearCalendarIso(cal: Calendar): String {
        val anio = cal.get(Calendar.YEAR)
        val mes = cal.get(Calendar.MONTH) + 1
        val dia = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", anio, mes, dia)
    }

    /**
     * Convierte "yyyy-MM-dd" a "dd/MM/yyyy" para mostrar en pantalla y recibos de WhatsApp.
     */
    fun formatearFechaMostrar(fechaIso: String): String {
        val partes = fechaIso.split("-")
        if (partes.size != 3) return fechaIso
        return "${partes[2]}/${partes[1]}/${partes[0]}"
    }

    /**
     * Convierte "yyyy-MM" a "Noviembre 2026".
     */
    fun formatearMesMostrar(mesIso: String): String {
        val partes = mesIso.split("-")
        if (partes.size != 2) return mesIso
        val anio = partes[0].toIntOrNull() ?: return mesIso
        val mes = partes[1].toIntOrNull() ?: return mesIso
        if (mes !in 1..12) return mesIso
        return "${nombresMeses[mes - 1]} $anio"
    }

    fun extraerAnioMes(fechaIso: String): Pair<Int, Int> {
        val partes = fechaIso.split("-")
        val hoy = Calendar.getInstance()
        val anio = partes.getOrNull(0)?.toIntOrNull() ?: hoy.get(Calendar.YEAR)
        val mes = partes.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 12) ?: (hoy.get(Calendar.MONTH) + 1)
        return anio to mes
    }

    fun mesDeFecha(fechaIso: String): String {
        return if (fechaIso.length >= 7) fechaIso.substring(0, 7) else mesActualIso()
    }

    fun desplazarMes(mesIso: String, deltaMeses: Int): String {
        val (anio, mes) = extraerAnioMes(mesIso)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, anio)
            set(Calendar.MONTH, mes - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMeses)
        }
        return String.format(
            Locale.US,
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1
        )
    }

    fun fechaIsoAMillis(fechaIso: String): Long {
        val partes = fechaIso.split("-")
        val cal = Calendar.getInstance().apply {
            if (partes.size == 3) {
                set(
                    partes[0].toIntOrNull() ?: get(Calendar.YEAR),
                    (partes[1].toIntOrNull() ?: 1) - 1,
                    partes[2].toIntOrNull() ?: 1,
                    12, 0, 0
                )
            }
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun millisAFechaIso(millis: Long): String {
        // DatePicker de Material3 devuelve medianoche UTC; ajustamos usando zona horaria UTC para no perder 1 día
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = millis
        }
        val anio = cal.get(Calendar.YEAR)
        val mes = cal.get(Calendar.MONTH) + 1
        val dia = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", anio, mes, dia)
    }

    fun fechaIsoAUtcMillis(fechaIso: String): Long {
        val partes = fechaIso.split("-")
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            if (partes.size == 3) {
                set(
                    partes[0].toIntOrNull() ?: 2026,
                    (partes[1].toIntOrNull() ?: 1) - 1,
                    partes[2].toIntOrNull() ?: 1
                )
            }
        }
        return cal.timeInMillis
    }

    /**
     * Calcula cuántos días laborables tiene el mes indicado EXCLUYENDO todos los domingos.
     * Recorre del día 1 al último día del mes y cuenta únicamente los días cuyo
     * Calendar.DAY_OF_WEEK sea distinto de Calendar.SUNDAY.
     */
    fun calcularDiasLaborablesSinDomingos(anio: Int, mes1a12: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, anio)
            set(Calendar.MONTH, mes1a12.coerceIn(1, 12) - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val totalDiasMes = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        var laborables = 0
        for (dia in 1..totalDiasMes) {
            cal.set(Calendar.DAY_OF_MONTH, dia)
            if (cal.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY) {
                laborables++
            }
        }
        return laborables.coerceAtLeast(1)
    }
}
