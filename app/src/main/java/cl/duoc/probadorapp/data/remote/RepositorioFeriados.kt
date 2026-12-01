package cl.duoc.probadorapp.data.remote

import cl.duoc.probadorapp.domain.model.Feriado
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

fun FeriadoDto.aModelo(): Feriado? {
    val fecha = date ?: return null
    val nombre = localName ?: name ?: return null
    return Feriado(fecha = fecha, nombre = nombre, nombreIngles = name ?: nombre, nacional = global ?: true)
}

/**
 * Feriados de Chile desde la API externa Nager.Date (vía Retrofit).
 * Guarda en memoria los años ya consultados para no repetir la llamada.
 * No toca Room ni los microservicios propios.
 */
class RepositorioFeriados(private val api: ApiFeriados, private val pais: String = "CL") {

    private val cache = mutableMapOf<Int, List<Feriado>>()
    private val mutex = Mutex()

    suspend fun delAnio(anio: Int): Result<List<Feriado>> = mutex.withLock {
        cache[anio]?.let { return@withLock Result.success(it) }
        intentar { api.feriados(anio, pais).mapNotNull { it.aModelo() }.sortedBy { it.fecha } }
            .onSuccess { cache[anio] = it }
    }

    /** Feriados desde [hoy] (incluido), de este año y del siguiente. */
    suspend fun proximos(hoy: String): Result<List<Feriado>> {
        val anio = hoy.take(4).toIntOrNull() ?: return Result.failure(IllegalArgumentException("Fecha no válida: $hoy"))
        val este = delAnio(anio).getOrElse { return Result.failure(it) }
        val siguiente = delAnio(anio + 1).getOrDefault(emptyList())
        return Result.success((este + siguiente).filter { it.fecha >= hoy }.distinctBy { it.fecha + it.nombre })
    }

    fun limpiar() {
        cache.clear()
    }
}
