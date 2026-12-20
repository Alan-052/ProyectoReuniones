package com.example.proyreuniones.ui

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Utilidades de fecha/hora para las reuniones.
 *
 * - No usa java.time: con minSdk 24 esas clases no existen en Android 7.x y la app se cerraba
 *   al abrir la ventana de creación en esos dispositivos.
 * - Usa Locale.US siempre: con idiomas que usan otros dígitos (árabe, persa...) el formato
 *   "dd/MM/yyyy" producía texto que luego no pasaba la validación.
 */
object MeetingFormat {
    private val DATE_SHAPE = Regex("^\\d{2}/\\d{2}/\\d{4}$")
    private val TIME_SHAPE = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

    // SimpleDateFormat no es thread-safe: se crea uno nuevo por uso.
    private fun dateFormat() = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }

    /** Devuelve la fecha o null si el texto no es una fecha real dd/MM/aaaa (p. ej. 31/02/2026). */
    fun parseDate(text: String): Date? {
        val clean = text.trim()
        if (!DATE_SHAPE.matches(clean)) return null
        return try { dateFormat().parse(clean) } catch (_: Exception) { null }
    }

    fun formatDate(calendar: Calendar): String = dateFormat().format(calendar.time)

    fun today(): String = formatDate(Calendar.getInstance())

    fun formatDate(year: Int, month1to12: Int, day: Int): String =
        String.format(Locale.US, "%02d/%02d/%04d", day, month1to12, year)

    fun formatTime(hour: Int, minute: Int): String = String.format(Locale.US, "%02d:%02d", hour, minute)

    fun isValidTime(text: String): Boolean = TIME_SHAPE.matches(text.trim())

    /** true si la fecha es anterior al día de hoy (hoy sí se permite). */
    fun isPast(text: String): Boolean {
        val date = parseDate(text) ?: return false
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        return date.time < startOfToday.timeInMillis
    }

    /** Clave yyyyMMdd para ordenar cronológicamente (ordenar "dd/MM/yyyy" como texto es incorrecto). */
    fun sortKey(text: String): String {
        val clean = text.trim()
        return if (DATE_SHAPE.matches(clean)) clean.substring(6, 10) + clean.substring(3, 5) + clean.substring(0, 2)
        else "99999999"
    }

    fun daysInMonth(month1to12: Int, year: Int): Int =
        Calendar.getInstance().apply {
            clear()
            set(year, month1to12.coerceIn(1, 12) - 1, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
}
