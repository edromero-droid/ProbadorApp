package cl.duoc.probadorapp.data.remote

import cl.duoc.probadorapp.domain.model.EstadoObjeto
import cl.duoc.probadorapp.domain.model.EstadoSolicitud
import cl.duoc.probadorapp.domain.model.Incidencia
import cl.duoc.probadorapp.domain.model.Movimiento
import cl.duoc.probadorapp.domain.model.ObjetoEncontrado
import cl.duoc.probadorapp.domain.model.SolicitudRefuerzo
import cl.duoc.probadorapp.domain.model.TipoIncidencia
import cl.duoc.probadorapp.domain.model.TipoMovimiento
import cl.duoc.probadorapp.domain.model.TipoObjeto

/*
 * Objetos que viajan en JSON entre la app y los microservicios.
 * Los campos son anulables porque Gson no usa los valores por omisión de Kotlin:
 * un registro incompleto se descarta al convertirlo (aModelo devuelve null).
 */

// ---------------------------------------------------------------------- ms-incidencias

data class IncidenciaDto(
    val id: String? = null,
    val probadorId: String? = null,
    val tipo: String? = null,
    val descripcion: String? = null,
    val fotoUri: String? = null,
    val usuarioUid: String? = null,
    val fecha: Long? = null,
    val abierta: Boolean? = null,
    val cierre: Long? = null,
)

data class ObjetoDto(
    val id: String? = null,
    val probadorId: String? = null,
    val tipo: String? = null,
    val descripcion: String? = null,
    val fotoUri: String? = null,
    val ocupacionId: String? = null,
    val numero: Int? = null,
    val registradoPor: String? = null,
    val fecha: Long? = null,
    val estado: String? = null,
    val cierre: Long? = null,
    val cerradoPor: String? = null,
)

// ---------------------------------------------------------------------- ms-personal

data class MovimientoDto(
    val id: String? = null,
    val usuarioUid: String? = null,
    val origenId: String? = null,
    val destinoId: String? = null,
    val tipo: String? = null,
    val hora: Long? = null,
    val autorUid: String? = null,
)

data class SolicitudDto(
    val id: String? = null,
    val solicitanteUid: String? = null,
    val departamentoOrigen: String? = null,
    val departamentoPedido: String? = null,
    val estado: String? = null,
    val creada: Long? = null,
    val respuesta: Long? = null,
    val respondidaPor: String? = null,
    val vendedorUid: String? = null,
    val motivo: String? = null,
)

// ---------------------------------------------------------------------- API externa: Nager.Date

/** Feriado público según https://date.nager.at (fecha en formato yyyy-MM-dd). */
data class FeriadoDto(
    val date: String? = null,
    val localName: String? = null,
    val name: String? = null,
    val countryCode: String? = null,
    val global: Boolean? = null,
    val types: List<String>? = null,
)

// ---------------------------------------------------------------------- Conversiones

private inline fun <reified T : Enum<T>> enumDe(nombre: String?): T? =
    enumValues<T>().firstOrNull { it.name == nombre }

fun Incidencia.aDto() = IncidenciaDto(id, probadorId, tipo.name, descripcion, fotoUri, usuarioUid, fecha, abierta, cierre)

fun IncidenciaDto.aModelo(): Incidencia? {
    return Incidencia(
        id = id ?: return null,
        probadorId = probadorId ?: return null,
        tipo = enumDe<TipoIncidencia>(tipo) ?: return null,
        descripcion = descripcion.orEmpty(),
        fotoUri = fotoUri,
        usuarioUid = usuarioUid ?: return null,
        fecha = fecha ?: return null,
        abierta = abierta ?: true,
        cierre = cierre,
    )
}

fun ObjetoEncontrado.aDto() = ObjetoDto(
    id, probadorId, tipo.name, descripcion, fotoUri, ocupacionId, numero, registradoPor, fecha, estado.name, cierre, cerradoPor,
)

fun ObjetoDto.aModelo(): ObjetoEncontrado? {
    return ObjetoEncontrado(
        id = id ?: return null,
        probadorId = probadorId ?: return null,
        tipo = enumDe<TipoObjeto>(tipo) ?: return null,
        descripcion = descripcion.orEmpty(),
        fotoUri = fotoUri,
        ocupacionId = ocupacionId,
        numero = numero,
        registradoPor = registradoPor ?: return null,
        fecha = fecha ?: return null,
        estado = enumDe<EstadoObjeto>(estado) ?: EstadoObjeto.GUARDADO,
        cierre = cierre,
        cerradoPor = cerradoPor,
    )
}

fun Movimiento.aDto() = MovimientoDto(id, usuarioUid, origenId, destinoId, tipo.name, hora, autorUid)

fun MovimientoDto.aModelo(): Movimiento? {
    return Movimiento(
        id = id ?: return null,
        usuarioUid = usuarioUid ?: return null,
        origenId = origenId,
        destinoId = destinoId,
        tipo = enumDe<TipoMovimiento>(tipo) ?: return null,
        hora = hora ?: return null,
        autorUid = autorUid ?: return null,
    )
}

fun SolicitudRefuerzo.aDto() = SolicitudDto(
    id, solicitanteUid, departamentoOrigen, departamentoPedido, estado.name, creada, respuesta, respondidaPor, vendedorUid, motivo,
)

fun SolicitudDto.aModelo(): SolicitudRefuerzo? {
    return SolicitudRefuerzo(
        id = id ?: return null,
        solicitanteUid = solicitanteUid ?: return null,
        departamentoOrigen = departamentoOrigen ?: return null,
        departamentoPedido = departamentoPedido ?: return null,
        estado = enumDe<EstadoSolicitud>(estado) ?: return null,
        creada = creada ?: return null,
        respuesta = respuesta,
        respondidaPor = respondidaPor,
        vendedorUid = vendedorUid,
        motivo = motivo,
    )
}
