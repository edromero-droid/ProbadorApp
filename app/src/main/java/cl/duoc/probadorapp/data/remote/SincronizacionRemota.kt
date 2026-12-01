package cl.duoc.probadorapp.data.remote

import cl.duoc.probadorapp.data.repository.EstadoTienda
import cl.duoc.probadorapp.data.repository.RepositorioTienda
import cl.duoc.probadorapp.domain.Reloj
import cl.duoc.probadorapp.domain.model.EstadoGuardado
import cl.duoc.probadorapp.domain.model.Incidencia
import cl.duoc.probadorapp.domain.model.Movimiento
import cl.duoc.probadorapp.domain.model.ObjetoEncontrado
import cl.duoc.probadorapp.domain.model.SolicitudRefuerzo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.IOException

enum class EstadoServicio(val texto: String) {
    SIN_PROBAR("Conectando…"),
    EN_LINEA("En línea"),
    SIN_CONEXION("Sin conexión"),
}

data class EstadoSincronizacion(
    val incidencias: EstadoServicio = EstadoServicio.SIN_PROBAR,
    val personal: EstadoServicio = EstadoServicio.SIN_PROBAR,
    val sincronizando: Boolean = false,
    val ultima: Long? = null,
    /** Cantidad de registros en cada microservicio, según la última consulta. */
    val enServidor: Map<String, Int> = emptyMap(),
    /** Registros locales que todavía no están en el servidor. */
    val pendientes: Int = 0,
    val enviados: Int = 0,
    val recibidos: Int = 0,
    val error: String? = null,
)

/** Resultado de enviar una colección: lo que queda en el servidor y si hubo error. */
data class Envio<T>(val servidor: Map<String, T>, val enviados: Int, val error: Throwable?)

/**
 * Conecta el estado de la tienda con los microservicios:
 * - Envía (POST, PUT, DELETE) cada incidencia, objeto, movimiento y solicitud que cambia en la app.
 * - Recibe (GET) cada [intervaloMs] los registros del servidor y aplica los que cambiaron allí
 *   (por ejemplo, desde otra tablet o desde Postman).
 * Si el servidor no responde, la app sigue funcionando con Room y envía lo pendiente al reconectar.
 */
class SincronizacionRemota(
    private val repo: RepositorioTienda,
    private val remotoIncidencias: RepositorioRemotoIncidencias,
    private val remotoPersonal: RepositorioRemotoPersonal,
    private val reloj: Reloj,
    private val alCerrarIncidencia: suspend (String) -> Unit = {},
    private val alEliminarIncidencia: suspend (String) -> Unit = {},
    private val intervaloMs: Long = 15_000L,
) {
    private val flujo = MutableStateFlow(EstadoSincronizacion())
    val estado: StateFlow<EstadoSincronizacion> = flujo.asStateFlow()

    private val mutex = Mutex()

    // Última versión conocida de cada registro en el servidor.
    private var srvIncidencias: Map<String, Incidencia> = emptyMap()
    private var srvObjetos: Map<String, ObjetoEncontrado> = emptyMap()
    private var srvMovimientos: Map<String, Movimiento> = emptyMap()
    private var srvSolicitudes: Map<String, SolicitudRefuerzo> = emptyMap()

    private data class Registros(
        val incidencias: Map<String, Incidencia>,
        val objetos: Map<String, ObjetoEncontrado>,
        val movimientos: Map<String, Movimiento>,
        val solicitudes: Map<String, SolicitudRefuerzo>,
    ) {
        fun mismos(o: Registros) = incidencias === o.incidencias && objetos === o.objetos &&
            movimientos === o.movimientos && solicitudes === o.solicitudes
    }

    fun iniciar(scope: CoroutineScope): Job = scope.launch {
        sincronizar()
        launch {
            repo.estado
                .map { Registros(it.incidencias, it.objetos, it.movimientos, it.solicitudes) }
                .distinctUntilChanged { a, b -> a.mismos(b) }
                .drop(1)
                .collect { enviarPendientes() }
        }
        while (isActive) {
            delay(intervaloMs)
            sincronizar()
        }
    }

    /** Recibe los datos de los dos microservicios y luego envía los cambios locales. */
    suspend fun sincronizar() {
        mutex.withLock {
            flujo.update { it.copy(sincronizando = true, error = null) }
            val recibidos = recibirIncidencias() + recibirPersonal()
            val enviados = enviarCambios(repo.estado.value)
            flujo.update {
                it.copy(
                    sincronizando = false,
                    ultima = reloj.ahora(),
                    recibidos = it.recibidos + recibidos,
                    enviados = it.enviados + enviados,
                    pendientes = pendientes(repo.estado.value),
                    enServidor = conteos(it),
                )
            }
        }
    }

    /** Envía lo que cambió en la app, si algún microservicio está en línea. */
    suspend fun enviarPendientes() {
        mutex.withLock {
            val e = flujo.value
            if (e.incidencias == EstadoServicio.EN_LINEA || e.personal == EstadoServicio.EN_LINEA) {
                val enviados = enviarCambios(repo.estado.value)
                flujo.update { it.copy(enviados = it.enviados + enviados) }
            }
            flujo.update { it.copy(pendientes = pendientes(repo.estado.value), enServidor = conteos(it)) }
        }
    }

    /** Registros en cada microservicio, contando lo que se acaba de enviar. */
    private fun conteos(e: EstadoSincronizacion): Map<String, Int> = buildMap {
        putAll(e.enServidor)
        if (e.incidencias == EstadoServicio.EN_LINEA) {
            put("Incidencias", srvIncidencias.size)
            put("Objetos encontrados", srvObjetos.size)
        }
        if (e.personal == EstadoServicio.EN_LINEA) {
            put("Movimientos", srvMovimientos.size)
            put("Solicitudes", srvSolicitudes.size)
        }
    }

    // ------------------------------------------------------------------ Recibir

    private suspend fun recibirIncidencias(): Int {
        val rInc = remotoIncidencias.listarIncidencias()
        val rObj = remotoIncidencias.listarObjetos()
        val listaInc = rInc.getOrNull()
        val listaObj = rObj.getOrNull()
        if (listaInc == null || listaObj == null) {
            val error = rInc.exceptionOrNull() ?: rObj.exceptionOrNull()
            flujo.update { it.copy(incidencias = EstadoServicio.SIN_CONEXION, error = mensaje(error)) }
            return 0
        }
        val servidorInc = listaInc.associateBy { it.id }
        val servidorObj = listaObj.associateBy { it.id }
        val local = repo.estado.value

        val inc = compararConServidor(local.incidencias, srvIncidencias, servidorInc, borrarLocales = true)
        val cerradas = inc.cambiados.filter { srv -> local.incidencias[srv.id]?.abierta == true && !srv.abierta }
        val reemplazar = inc.cambiados - cerradas.toSet()
        val obj = compararConServidor(local.objetos, srvObjetos, servidorObj, borrarLocales = true)

        // Primero se guarda lo que hay en el servidor, para que estos cambios no se vuelvan a enviar.
        srvIncidencias = servidorInc
        srvObjetos = servidorObj

        if (inc.nuevos.isNotEmpty() || reemplazar.isNotEmpty() || obj.hayCambios) {
            repo.transaccion { e ->
                var s = e.copy(
                    incidencias = e.incidencias + (inc.nuevos + reemplazar).associateBy { it.id },
                    objetos = e.objetos + (obj.nuevos + obj.cambiados).associateBy { it.id } - obj.borrados.toSet(),
                )
                // RN-22: una incidencia abierta que llega del servidor deja el probador libre En revisión.
                for (i in inc.nuevos.filter { it.abierta }) {
                    val p = s.probadores[i.probadorId] ?: continue
                    if (p.estado == EstadoGuardado.LIBRE) s = s.copy(probadores = s.probadores + (p.id to p.copy(estado = EstadoGuardado.EN_REVISION)))
                }
                s to Unit
            }
        }
        // Cierres y eliminaciones hechos en el servidor: pasan por el motor para liberar el probador.
        cerradas.forEach { alCerrarIncidencia(it.id) }
        inc.borrados.forEach { alEliminarIncidencia(it) }
        if (cerradas.isNotEmpty()) {
            repo.transaccion { e ->
                val conHoraDelServidor = cerradas.filter { e.incidencias[it.id]?.abierta == false }.associateBy { it.id }
                e.copy(incidencias = e.incidencias + conHoraDelServidor) to Unit
            }
        }
        flujo.update {
            it.copy(
                incidencias = EstadoServicio.EN_LINEA,
                enServidor = it.enServidor + mapOf("Incidencias" to servidorInc.size, "Objetos encontrados" to servidorObj.size),
            )
        }
        return inc.total + obj.total
    }

    private suspend fun recibirPersonal(): Int {
        val rMov = remotoPersonal.listarMovimientos()
        val rSol = remotoPersonal.listarSolicitudes()
        val listaMov = rMov.getOrNull()
        val listaSol = rSol.getOrNull()
        if (listaMov == null || listaSol == null) {
            val error = rMov.exceptionOrNull() ?: rSol.exceptionOrNull()
            flujo.update { it.copy(personal = EstadoServicio.SIN_CONEXION, error = it.error ?: mensaje(error)) }
            return 0
        }
        val servidorMov = listaMov.associateBy { it.id }
        val servidorSol = listaSol.associateBy { it.id }
        val local = repo.estado.value
        // Los movimientos y solicitudes no se borran desde el servidor: son el historial del personal.
        val mov = compararConServidor(local.movimientos, srvMovimientos, servidorMov, borrarLocales = false)
        val sol = compararConServidor(local.solicitudes, srvSolicitudes, servidorSol, borrarLocales = false)
        srvMovimientos = servidorMov
        srvSolicitudes = servidorSol
        if (mov.hayCambios || sol.hayCambios) {
            repo.transaccion { e ->
                e.copy(
                    movimientos = e.movimientos + (mov.nuevos + mov.cambiados).associateBy { it.id },
                    solicitudes = e.solicitudes + (sol.nuevos + sol.cambiados).associateBy { it.id },
                ) to Unit
            }
        }
        flujo.update {
            it.copy(
                personal = EstadoServicio.EN_LINEA,
                enServidor = it.enServidor + mapOf("Movimientos" to servidorMov.size, "Solicitudes" to servidorSol.size),
            )
        }
        return mov.total + sol.total
    }

    // ------------------------------------------------------------------ Enviar

    private suspend fun enviarCambios(e: EstadoTienda): Int {
        var enviados = 0
        if (flujo.value.incidencias == EstadoServicio.EN_LINEA) {
            val inc = enviarColeccion(e.incidencias, srvIncidencias, remotoIncidencias::crearIncidencia,
                remotoIncidencias::actualizarIncidencia, remotoIncidencias::eliminarIncidencia)
            srvIncidencias = inc.servidor
            enviados += inc.enviados
            val obj = if (inc.error == null) {
                enviarColeccion(e.objetos, srvObjetos, remotoIncidencias::crearObjeto,
                    remotoIncidencias::actualizarObjeto, remotoIncidencias::eliminarObjeto)
            } else {
                null
            }
            obj?.let {
                srvObjetos = it.servidor
                enviados += it.enviados
            }
            val error = inc.error ?: obj?.error
            if (error != null) flujo.update { it.copy(incidencias = EstadoServicio.SIN_CONEXION, error = mensaje(error)) }
        }
        if (flujo.value.personal == EstadoServicio.EN_LINEA) {
            val mov = enviarColeccion(e.movimientos, srvMovimientos, remotoPersonal::crearMovimiento,
                remotoPersonal::actualizarMovimiento, null)
            srvMovimientos = mov.servidor
            enviados += mov.enviados
            val sol = if (mov.error == null) {
                enviarColeccion(e.solicitudes, srvSolicitudes, remotoPersonal::crearSolicitud,
                    remotoPersonal::actualizarSolicitud, null)
            } else {
                null
            }
            sol?.let {
                srvSolicitudes = it.servidor
                enviados += it.enviados
            }
            val error = mov.error ?: sol?.error
            if (error != null) flujo.update { it.copy(personal = EstadoServicio.SIN_CONEXION, error = mensaje(error)) }
        }
        return enviados
    }

    /** Registros locales que difieren de lo que tiene el servidor. */
    fun pendientes(e: EstadoTienda): Int =
        diferencias(e.incidencias, srvIncidencias, contarBorrados = true) +
            diferencias(e.objetos, srvObjetos, contarBorrados = true) +
            diferencias(e.movimientos, srvMovimientos, contarBorrados = false) +
            diferencias(e.solicitudes, srvSolicitudes, contarBorrados = false)

    companion object {

        /** Qué hay que aplicar en la app a partir de lo que devolvió el servidor. */
        data class Comparacion<T>(val nuevos: List<T>, val cambiados: List<T>, val borrados: List<String>) {
            val hayCambios: Boolean get() = nuevos.isNotEmpty() || cambiados.isNotEmpty() || borrados.isNotEmpty()
            val total: Int get() = nuevos.size + cambiados.size + borrados.size
        }

        /**
         * Compara la versión del servidor con la última conocida ([conocidos]):
         * - nuevo: está en el servidor y la app nunca lo tuvo.
         * - cambiado: el servidor tiene una versión distinta a la última conocida (se cambió allá).
         * - borrado: estaba en el servidor, ya no está, y en la app no se modificó desde entonces.
         * Si un registro cambió en la app y no en el servidor, gana la app y se envía después.
         */
        fun <T> compararConServidor(
            locales: Map<String, T>,
            conocidos: Map<String, T>,
            servidor: Map<String, T>,
            borrarLocales: Boolean,
        ): Comparacion<T> {
            val nuevos = mutableListOf<T>()
            val cambiados = mutableListOf<T>()
            for ((id, srv) in servidor) {
                val local = locales[id]
                val conocido = conocidos[id]
                when {
                    local == null && conocido == null -> nuevos += srv
                    local != null && conocido != null && srv != conocido && srv != local -> cambiados += srv
                }
            }
            val borrados = if (!borrarLocales) {
                emptyList()
            } else {
                conocidos.keys.filter { id -> id !in servidor && locales[id] != null && locales[id] == conocidos[id] }
            }
            return Comparacion(nuevos, cambiados, borrados)
        }

        /**
         * Envía con POST lo que el servidor no tiene, con PUT lo que cambió y con DELETE lo que se
         * borró en la app. Se detiene en el primer error (por ejemplo, el servidor se apagó).
         */
        suspend fun <T> enviarColeccion(
            locales: Map<String, T>,
            servidor: Map<String, T>,
            crear: suspend (T) -> Result<Unit>,
            actualizar: suspend (T) -> Result<Unit>,
            eliminar: (suspend (String) -> Result<Unit>)?,
        ): Envio<T> {
            var actual = servidor
            var enviados = 0
            for ((id, local) in locales) {
                val srv = actual[id]
                if (srv == local) continue
                val r = if (srv == null) crear(local) else actualizar(local)
                val error = r.exceptionOrNull()
                if (error != null) return Envio(actual, enviados, error)
                actual = actual + (id to local)
                enviados++
            }
            if (eliminar != null) {
                for (id in actual.keys - locales.keys) {
                    val error = eliminar(id).exceptionOrNull()
                    if (error != null) return Envio(actual, enviados, error)
                    actual = actual - id
                    enviados++
                }
            }
            return Envio(actual, enviados, null)
        }

        fun <T> diferencias(locales: Map<String, T>, servidor: Map<String, T>, contarBorrados: Boolean): Int {
            val cambios = locales.count { (id, v) -> servidor[id] != v }
            val borrados = if (contarBorrados) servidor.keys.count { it !in locales } else 0
            return cambios + borrados
        }

        fun mensaje(error: Throwable?): String = when (error) {
            null -> "Error desconocido"
            is HttpException -> "El servidor respondió con el código ${error.code()}"
            is IOException -> "No se pudo conectar con el servidor"
            else -> error.message ?: error.javaClass.simpleName
        }
    }
}
