package com.example.domain

import com.example.data.local.CierreEntity
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Motor de cálculo financiero de Cierre Taller.
 * Toda la lógica de negocio (alquiler diario sin domingos, reparto por técnicos activos,
 * manejo de saldos negativos, desglose porcentual y formatos) reside aquí.
 */
object CalculoTaller {

    data class ParametrosCalculo(
        val fechaIso: String,
        val tecnico: String,
        val ingresoCup: Double,
        val tasaUsd: Double,
        val alquilerMensualUsd: Double,
        val diasLaborablesMes: Int,
        val numTecnicosDia: Int,
        val reservaPct: Int,
        val salarioPct: Int,
        val gananciaPct: Int,
        val noPermitirNegativos: Boolean
    )

    data class ResultadoDesglose(
        val fechaIso: String,
        val mesIso: String,
        val tecnico: String,
        val ingresoCup: Double,
        val ingresoUsd: Double,
        val tasaUsd: Double,
        val alquilerMensualUsd: Double,
        val diasLaborablesMes: Int,
        val alquilerDiarioTallerUsd: Double,
        val alquilerDiarioTallerCup: Double,
        val numTecnicosDia: Int,
        val aporteDiarioUsd: Double,
        val aporteDiarioCup: Double,
        val restanteRealCup: Double,
        val restanteCup: Double,
        val restanteUsd: Double,
        val esRestanteNegativo: Boolean,
        val fueLimitadoACero: Boolean,
        val reservaPct: Int,
        val salarioPct: Int,
        val gananciaPct: Int,
        val reservaCup: Double,
        val reservaUsd: Double,
        val salarioCup: Double,
        val salarioUsd: Double,
        val gananciaCup: Double,
        val gananciaUsd: Double
    ) {
        fun aEntidad(idExistente: Long = 0L): CierreEntity = CierreEntity(
            id = idExistente,
            fechaIso = fechaIso,
            mesIso = mesIso,
            tecnico = tecnico,
            ingresoCup = ingresoCup,
            tasaUsd = tasaUsd,
            alquilerMensualUsd = alquilerMensualUsd,
            diasLaborablesMes = diasLaborablesMes,
            alquilerDiarioTallerUsd = alquilerDiarioTallerUsd,
            numTecnicosDia = numTecnicosDia,
            aporteDiarioUsd = aporteDiarioUsd,
            aporteDiarioCup = aporteDiarioCup,
            restanteCup = restanteCup,
            restanteRealCup = restanteRealCup,
            reservaPct = reservaPct,
            salarioPct = salarioPct,
            gananciaPct = gananciaPct,
            reservaCup = reservaCup,
            salarioCup = salarioCup,
            gananciaCup = gananciaCup,
            actualizadoEnMs = System.currentTimeMillis()
        )
    }

    data class ResumenTecnicoMensual(
        val tecnico: String,
        val cierresCount: Int,
        val ingresosCup: Double,
        val alquilerAportadoCup: Double,
        val alquilerAportadoUsd: Double,
        val reservaCup: Double,
        val salarioCup: Double,
        val gananciaCup: Double
    )

    data class ResumenMensual(
        val mesIso: String,
        val totalIngresosCup: Double,
        val totalAlquilerCup: Double,
        val totalAlquilerUsd: Double,
        val metaAlquilerMensualUsd: Double,
        val totalReservaCup: Double,
        val totalSalariosCup: Double,
        val totalGananciaCup: Double,
        val numeroCierres: Int,
        val promedioDiarioCup: Double,
        val mejorDiaFechaIso: String?,
        val mejorDiaMontoCup: Double,
        val porTecnico: List<ResumenTecnicoMensual>
    )

    /**
     * Ejecuta el cálculo diario por técnico siguiendo la fórmula del taller:
     *
     * 1. alquiler_diario_taller_usd = alquiler_mensual_usd / dias_laborables_mes
     *    (Meta fija diaria del taller para cubrir la renta mensual excluyendo domingos).
     * 2. aporte_diario_cup = (alquiler_diario_taller_usd * tasa_usd) / num_tecnicos_dia
     *    (Se divide el alquiler del día entre los técnicos que realmente trabajaron/cobran ese día).
     * 3. restante_real_cup = ingreso_cup - aporte_diario_cup
     * 4. Si restante_real_cup < 0:
     *    - Por defecto se mantiene negativo para reflejar el déficit real.
     *    - Si "noPermitirNegativos" está activo en Ajustes, el restante para desglose se fuerza a 0.
     * 5. Reserva, salario y ganancia se calculan EXCLUSIVAMENTE sobre el restante después del alquiler.
     */
    fun calcularDesglose(params: ParametrosCalculo): ResultadoDesglose {
        val diasLab = params.diasLaborablesMes.coerceAtLeast(1)
        val tecnicosActivos = params.numTecnicosDia.coerceAtLeast(1)
        val tasa = params.tasaUsd.coerceAtLeast(0.01)

        // Paso 1: Meta diaria del taller en USD y su equivalente completo en CUP
        val alquilerDiarioTallerUsd = params.alquilerMensualUsd / diasLab
        val alquilerDiarioTallerCup = alquilerDiarioTallerUsd * tasa

        // Paso 2: Parte que aporta el técnico hoy según la cantidad de técnicos activos en el día
        val aporteDiarioCup = alquilerDiarioTallerCup / tecnicosActivos
        val aporteDiarioUsd = alquilerDiarioTallerUsd / tecnicosActivos

        // Paso 3: Restante después de descontar el aporte al alquiler
        val restanteRealCup = params.ingresoCup - aporteDiarioCup
        val esNegativo = restanteRealCup < 0.0
        val fueLimitadoACero = esNegativo && params.noPermitirNegativos
        val restanteCup = if (fueLimitadoACero) 0.0 else restanteRealCup

        // Paso 4: Desglose porcentual aplicado SOLO sobre el restante (no sobre el ingreso bruto)
        val reservaCup = restanteCup * (params.reservaPct / 100.0)
        val salarioCup = restanteCup * (params.salarioPct / 100.0)
        val gananciaCup = restanteCup * (params.gananciaPct / 100.0)

        return ResultadoDesglose(
            fechaIso = params.fechaIso,
            mesIso = FechaUtil.mesDeFecha(params.fechaIso),
            tecnico = params.tecnico,
            ingresoCup = params.ingresoCup,
            ingresoUsd = params.ingresoCup / tasa,
            tasaUsd = tasa,
            alquilerMensualUsd = params.alquilerMensualUsd,
            diasLaborablesMes = diasLab,
            alquilerDiarioTallerUsd = alquilerDiarioTallerUsd,
            alquilerDiarioTallerCup = alquilerDiarioTallerCup,
            numTecnicosDia = tecnicosActivos,
            aporteDiarioUsd = aporteDiarioUsd,
            aporteDiarioCup = aporteDiarioCup,
            restanteRealCup = restanteRealCup,
            restanteCup = restanteCup,
            restanteUsd = restanteCup / tasa,
            esRestanteNegativo = esNegativo,
            fueLimitadoACero = fueLimitadoACero,
            reservaPct = params.reservaPct,
            salarioPct = params.salarioPct,
            gananciaPct = params.gananciaPct,
            reservaCup = reservaCup,
            reservaUsd = reservaCup / tasa,
            salarioCup = salarioCup,
            salarioUsd = salarioCup / tasa,
            gananciaCup = gananciaCup,
            gananciaUsd = gananciaCup / tasa
        )
    }

    /**
     * Calcula los acumulados globales y por técnico para el mes seleccionado.
     * El promedio diario y el mejor día se calculan agrupando los ingresos brutos totales por fecha.
     */
    fun calcularResumenMensual(
        mesIso: String,
        cierresDelMes: List<CierreEntity>,
        tecnicosConfigurados: List<String>,
        alquilerMensualUsd: Double
    ): ResumenMensual {
        val totalIngresos = cierresDelMes.sumOf { it.ingresoCup }
        val totalAlquilerCup = cierresDelMes.sumOf { it.aporteDiarioCup }
        val totalAlquilerUsd = cierresDelMes.sumOf { it.aporteDiarioUsd }
        val totalReserva = cierresDelMes.sumOf { it.reservaCup }
        val totalSalarios = cierresDelMes.sumOf { it.salarioCup }
        val totalGanancia = cierresDelMes.sumOf { it.gananciaCup }

        // Agrupar por fecha para obtener el mejor día del taller y el promedio por día trabajado
        val ingresosPorDia = cierresDelMes.groupBy { it.fechaIso }
            .mapValues { (_, lista) -> lista.sumOf { it.ingresoCup } }
        val mejorDiaEntry = ingresosPorDia.maxByOrNull { it.value }
        val promedioDiario = if (ingresosPorDia.isEmpty()) 0.0 else totalIngresos / ingresosPorDia.size

        // Incluir tanto los técnicos configurados como cualquiera que aparezca en el historial del mes
        val nombresOrdenados = (tecnicosConfigurados + cierresDelMes.map { it.tecnico }).distinct()
        val porTecnico = nombresOrdenados.map { nombre ->
            val delTecnico = cierresDelMes.filter { it.tecnico.equals(nombre, ignoreCase = true) }
            ResumenTecnicoMensual(
                tecnico = nombre,
                cierresCount = delTecnico.size,
                ingresosCup = delTecnico.sumOf { it.ingresoCup },
                alquilerAportadoCup = delTecnico.sumOf { it.aporteDiarioCup },
                alquilerAportadoUsd = delTecnico.sumOf { it.aporteDiarioUsd },
                reservaCup = delTecnico.sumOf { it.reservaCup },
                salarioCup = delTecnico.sumOf { it.salarioCup },
                gananciaCup = delTecnico.sumOf { it.gananciaCup }
            )
        }

        return ResumenMensual(
            mesIso = mesIso,
            totalIngresosCup = totalIngresos,
            totalAlquilerCup = totalAlquilerCup,
            totalAlquilerUsd = totalAlquilerUsd,
            metaAlquilerMensualUsd = alquilerMensualUsd,
            totalReservaCup = totalReserva,
            totalSalariosCup = totalSalarios,
            totalGananciaCup = totalGanancia,
            numeroCierres = cierresDelMes.size,
            promedioDiarioCup = promedioDiario,
            mejorDiaFechaIso = mejorDiaEntry?.key,
            mejorDiaMontoCup = mejorDiaEntry?.value ?: 0.0,
            porTecnico = porTecnico
        )
    }

    /**
     * Formatea montos en CUP con separador de miles estilo es-CU (coma miles, punto decimal)
     * configurable entre enteros redondeados o 2 decimales.
     */
    fun formatearCup(valor: Double, conDecimales: Boolean): String {
        val simbolos = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ','
            decimalSeparator = '.'
        }
        val patron = if (conDecimales) "#,##0.00" else "#,##0"
        val df = DecimalFormat(patron, simbolos)
        return "${df.format(valor)} CUP"
    }

    /**
     * Formatea montos en USD siempre con 2 decimales.
     */
    fun formatearUsd(valor: Double): String {
        val simbolos = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ','
            decimalSeparator = '.'
        }
        val df = DecimalFormat("#,##0.00", simbolos)
        return "${df.format(valor)} USD"
    }

    fun formatearTasa(tasa: Double): String {
        val simbolos = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ','
            decimalSeparator = '.'
        }
        val patron = if (tasa % 1.0 == 0.0) "#,##0" else "#,##0.00"
        return DecimalFormat(patron, simbolos).format(tasa)
    }

    /**
     * Genera el recibo formateado listo para compartir por WhatsApp (wa.me/?text=...).
     */
    fun generarMensajeWhatsApp(cierre: CierreEntity, cupConDecimales: Boolean): String {
        val fechaMostrar = FechaUtil.formatearFechaMostrar(cierre.fechaIso)
        val tasaTexto = formatearTasa(cierre.tasaUsd)
        val alquilerUsd = formatearUsd(cierre.aporteDiarioUsd)
        val alquilerCup = formatearCup(cierre.aporteDiarioCup, cupConDecimales)

        return buildString {
            appendLine("\uD83E\uDDFE *CIERRE TALLER — $fechaMostrar*")
            appendLine("\uD83D\uDC68\u200D\uD83D\uDD27 Técnico: ${cierre.tecnico}")
            appendLine("\uD83D\uDCB5 Ingreso bruto: ${formatearCup(cierre.ingresoCup, cupConDecimales)}")
            appendLine("\uD83D\uDCB1 Tasa: 1 USD = $tasaTexto CUP")
            appendLine("\uD83C\uDFE0 Aporte alquiler (${cierre.numTecnicosDia} téc.): $alquilerUsd ($alquilerCup)")
            appendLine("\u2796 Restante: ${formatearCup(cierre.restanteCup, cupConDecimales)}")
            appendLine()
            appendLine("\uD83D\uDCCA *Desglose:*")
            appendLine("• Reserva (${cierre.reservaPct}%): ${formatearCup(cierre.reservaCup, cupConDecimales)}")
            appendLine("• Salario (${cierre.salarioPct}%): ${formatearCup(cierre.salarioCup, cupConDecimales)}")
            appendLine("• Ganancia dueños (${cierre.gananciaPct}%): ${formatearCup(cierre.gananciaCup, cupConDecimales)}")
            appendLine()
            append("_Generado por Cierre Taller_")
        }
    }
}
