package cl.duoc.probadorapp.domain.model

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Feriado público de Chile obtenido de la API externa. [fecha] tiene formato yyyy-MM-dd. */
data class Feriado(
    val fecha: String,
    val nombre: String,
    val nombreIngles: String,
    val nacional: Boolean,
)

/** Cálculos de fechas para los feriados. Funciones puras para poder probarlas. */
object CalendarioFeriados {

    private const val DIA_MS = 86_400_000L
    private val ES_CL: Locale = Locale.forLanguageTag("es-CL")
    private val UTC: TimeZone = TimeZone.getTimeZone("UTC")

    private fun milisegundos(fecha: String): Long? = try {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = UTC
            isLenient = false
        }.parse(fecha)?.time
    } catch (e: ParseException) {
        null
    }

    /** Días desde [desde] hasta [hasta] (negativo si ya pasó); null si una fecha no es válida. */
    fun diasEntre(desde: String, hasta: String): Int? {
        val a = milisegundos(desde) ?: return null
        val b = milisegundos(hasta) ?: return null
        return ((b - a) / DIA_MS).toInt()
    }

    /** "jueves 25 de diciembre". Si la fecha no es válida, la devuelve tal cual. */
    fun fechaLarga(fecha: String): String {
        val ms = milisegundos(fecha) ?: return fecha
        return SimpleDateFormat("EEEE d 'de' MMMM", ES_CL).apply { timeZone = UTC }.format(ms)
    }

    fun textoDias(dias: Int): String = when (dias) {
        0 -> "Hoy"
        1 -> "Mañana"
        else -> "En $dias días"
    }

    /** Un feriado de lunes o viernes arma fin de semana largo: se espera más público. */
    fun esFinDeSemanaLargo(fecha: String): Boolean {
        val ms = milisegundos(fecha) ?: return false
        val dia = java.util.Calendar.getInstance(UTC).apply { timeInMillis = ms }.get(java.util.Calendar.DAY_OF_WEEK)
        return dia == java.util.Calendar.MONDAY || dia == java.util.Calendar.FRIDAY
    }
}
