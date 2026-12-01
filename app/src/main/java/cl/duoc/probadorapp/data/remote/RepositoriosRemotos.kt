package cl.duoc.probadorapp.data.remote

import cl.duoc.probadorapp.domain.model.Incidencia
import cl.duoc.probadorapp.domain.model.Movimiento
import cl.duoc.probadorapp.domain.model.ObjetoEncontrado
import cl.duoc.probadorapp.domain.model.SolicitudRefuerzo
import retrofit2.HttpException
import retrofit2.Response
import kotlin.coroutines.cancellation.CancellationException

/**
 * Ejecuta una llamada de red y devuelve el resultado o el error, sin lanzar excepciones.
 * La cancelación de la corrutina sí se propaga.
 */
suspend fun <T> intentar(bloque: suspend () -> T): Result<T> =
    try {
        Result.success(bloque())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

/** Un DELETE de algo que ya no existe en el servidor (404) también deja el dato borrado. */
private fun comprobarBorrado(respuesta: Response<Unit>) {
    if (!respuesta.isSuccessful && respuesta.code() != 404) throw HttpException(respuesta)
}

/** CRUD de incidencias y objetos encontrados contra ms-incidencias. */
class RepositorioRemotoIncidencias(private val api: ApiIncidencias) {

    suspend fun listarIncidencias(): Result<List<Incidencia>> =
        intentar { api.listarIncidencias().mapNotNull { it.aModelo() } }

    suspend fun crearIncidencia(i: Incidencia): Result<Unit> = intentar { api.crearIncidencia(i.aDto()); Unit }

    suspend fun actualizarIncidencia(i: Incidencia): Result<Unit> = intentar { api.guardarIncidencia(i.id, i.aDto()); Unit }

    suspend fun eliminarIncidencia(id: String): Result<Unit> = intentar { comprobarBorrado(api.eliminarIncidencia(id)) }

    suspend fun listarObjetos(): Result<List<ObjetoEncontrado>> =
        intentar { api.listarObjetos().mapNotNull { it.aModelo() } }

    suspend fun crearObjeto(o: ObjetoEncontrado): Result<Unit> = intentar { api.crearObjeto(o.aDto()); Unit }

    suspend fun actualizarObjeto(o: ObjetoEncontrado): Result<Unit> = intentar { api.guardarObjeto(o.id, o.aDto()); Unit }

    suspend fun eliminarObjeto(id: String): Result<Unit> = intentar { comprobarBorrado(api.eliminarObjeto(id)) }
}

/** Movimientos de personal y solicitudes de refuerzo contra ms-personal. */
class RepositorioRemotoPersonal(private val api: ApiPersonal) {

    suspend fun listarMovimientos(): Result<List<Movimiento>> =
        intentar { api.listarMovimientos().mapNotNull { it.aModelo() } }

    suspend fun crearMovimiento(m: Movimiento): Result<Unit> = intentar { api.crearMovimiento(m.aDto()); Unit }

    suspend fun actualizarMovimiento(m: Movimiento): Result<Unit> = intentar { api.guardarMovimiento(m.id, m.aDto()); Unit }

    suspend fun listarSolicitudes(): Result<List<SolicitudRefuerzo>> =
        intentar { api.listarSolicitudes().mapNotNull { it.aModelo() } }

    suspend fun crearSolicitud(s: SolicitudRefuerzo): Result<Unit> = intentar { api.crearSolicitud(s.aDto()); Unit }

    suspend fun actualizarSolicitud(s: SolicitudRefuerzo): Result<Unit> = intentar { api.guardarSolicitud(s.id, s.aDto()); Unit }
}
