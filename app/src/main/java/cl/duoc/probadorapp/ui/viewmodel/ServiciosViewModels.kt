package cl.duoc.probadorapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.probadorapp.data.remote.EstadoServicio
import cl.duoc.probadorapp.data.remote.EstadoSincronizacion
import cl.duoc.probadorapp.data.remote.RepositorioFeriados
import cl.duoc.probadorapp.data.remote.SincronizacionRemota
import cl.duoc.probadorapp.domain.Reloj
import cl.duoc.probadorapp.domain.model.CalendarioFeriados
import cl.duoc.probadorapp.domain.model.Feriado
import cl.duoc.probadorapp.ui.hora
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------- Feriados (API externa)

data class FeriadoUi(
    val fecha: String,
    val nombre: String,
    val fechaTexto: String,
    val cuando: String,
    val dias: Int,
    val finDeSemanaLargo: Boolean,
    val nacional: Boolean,
)

data class FeriadosUi(
    val cargando: Boolean = true,
    val error: String? = null,
    val proximo: FeriadoUi? = null,
    val lista: List<FeriadoUi> = emptyList(),
    val recomendacion: String? = null,
)

/**
 * Próximos feriados de Chile desde la API externa (Nager.Date). Sirven a las jefaturas
 * para anticipar los días de más público y planificar el personal mínimo (RF-37).
 */
class FeriadosViewModel(
    private val feriados: RepositorioFeriados,
    private val reloj: Reloj,
) : ViewModel() {

    private val flujo = MutableStateFlow(FeriadosUi())
    val estado: StateFlow<FeriadosUi> = flujo.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        flujo.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            val hoy = reloj.hoy()
            flujo.value = construir(feriados.proximos(hoy), hoy)
        }
    }

    fun reintentar() {
        feriados.limpiar()
        cargar()
    }

    companion object {
        const val DIAS_AVISO = 7

        fun aUi(f: Feriado, hoy: String): FeriadoUi {
            val dias = CalendarioFeriados.diasEntre(hoy, f.fecha) ?: 0
            return FeriadoUi(
                fecha = f.fecha,
                nombre = f.nombre,
                fechaTexto = CalendarioFeriados.fechaLarga(f.fecha).replaceFirstChar { it.uppercase() },
                cuando = CalendarioFeriados.textoDias(dias),
                dias = dias,
                finDeSemanaLargo = CalendarioFeriados.esFinDeSemanaLargo(f.fecha),
                nacional = f.nacional,
            )
        }

        fun recomendacion(p: FeriadoUi?): String? {
            if (p == null || p.dias > DIAS_AVISO) return null
            val largo = if (p.finDeSemanaLargo) " Es fin de semana largo: se espera más público." else ""
            return "${p.cuando} es ${p.nombre}. Revise el mínimo de personal y las solicitudes de refuerzo.$largo"
        }

        fun construir(resultado: Result<List<Feriado>>, hoy: String): FeriadosUi {
            val lista = resultado.getOrElse {
                return FeriadosUi(cargando = false, error = "No se pudieron cargar los feriados. ${SincronizacionRemota.mensaje(it)}.")
            }.map { aUi(it, hoy) }
            val proximo = lista.firstOrNull()
            return FeriadosUi(
                cargando = false,
                proximo = proximo,
                lista = lista,
                recomendacion = recomendacion(proximo),
            )
        }
    }
}

// ---------------------------------------------------------------------- Conexión con los microservicios

data class ServicioUi(
    val nombre: String,
    val url: String,
    val estado: EstadoServicio,
    val endpoints: List<String>,
)

data class SincronizacionUi(
    val servicios: List<ServicioUi> = emptyList(),
    val sincronizando: Boolean = false,
    val ultima: String = "Todavía no",
    val registros: List<Pair<String, String>> = emptyList(),
    val pendientes: Int = 0,
    val enviados: Int = 0,
    val recibidos: Int = 0,
    val error: String? = null,
)

/** Estado de la conexión con ms-incidencias y ms-personal, y sincronización manual. */
class SincronizacionViewModel(
    private val sincronizacion: SincronizacionRemota,
    private val urlIncidencias: String,
    private val urlPersonal: String,
) : ViewModel() {

    val estado: StateFlow<SincronizacionUi> = sincronizacion.estado
        .map { construir(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), construir(sincronizacion.estado.value))

    fun sincronizarAhora() {
        viewModelScope.launch { sincronizacion.sincronizar() }
    }

    fun construir(e: EstadoSincronizacion): SincronizacionUi = SincronizacionUi(
        servicios = listOf(
            ServicioUi(
                "ms-incidencias", urlIncidencias, e.incidencias,
                listOf("GET/POST /api/incidencias", "PUT/DELETE /api/incidencias/{id}", "GET/POST /api/objetos", "PUT/DELETE /api/objetos/{id}"),
            ),
            ServicioUi(
                "ms-personal", urlPersonal, e.personal,
                listOf("GET/POST /api/movimientos", "PUT /api/movimientos/{id}", "GET/POST /api/solicitudes", "PUT /api/solicitudes/{id}"),
            ),
        ),
        sincronizando = e.sincronizando,
        ultima = e.ultima?.let { "Hoy a las ${hora(it)}" } ?: "Todavía no",
        registros = listOf("Incidencias", "Objetos encontrados", "Movimientos", "Solicitudes").map { it to (e.enServidor[it]?.toString() ?: "-") },
        pendientes = e.pendientes,
        enviados = e.enviados,
        recibidos = e.recibidos,
        error = e.error.takeIf { e.incidencias == EstadoServicio.SIN_CONEXION || e.personal == EstadoServicio.SIN_CONEXION },
    )
}
