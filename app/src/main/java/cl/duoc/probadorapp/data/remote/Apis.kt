package cl.duoc.probadorapp.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/** Endpoints del microservicio ms-incidencias (puerto 8081). */
interface ApiIncidencias {

    @GET("api/incidencias")
    suspend fun listarIncidencias(): List<IncidenciaDto>

    @POST("api/incidencias")
    suspend fun crearIncidencia(@Body incidencia: IncidenciaDto): IncidenciaDto

    @PUT("api/incidencias/{id}")
    suspend fun guardarIncidencia(@Path("id") id: String, @Body incidencia: IncidenciaDto): IncidenciaDto

    @DELETE("api/incidencias/{id}")
    suspend fun eliminarIncidencia(@Path("id") id: String): Response<Unit>

    @GET("api/objetos")
    suspend fun listarObjetos(): List<ObjetoDto>

    @POST("api/objetos")
    suspend fun crearObjeto(@Body objeto: ObjetoDto): ObjetoDto

    @PUT("api/objetos/{id}")
    suspend fun guardarObjeto(@Path("id") id: String, @Body objeto: ObjetoDto): ObjetoDto

    @DELETE("api/objetos/{id}")
    suspend fun eliminarObjeto(@Path("id") id: String): Response<Unit>
}

/** Endpoints del microservicio ms-personal (puerto 8082). */
interface ApiPersonal {

    @GET("api/movimientos")
    suspend fun listarMovimientos(): List<MovimientoDto>

    @POST("api/movimientos")
    suspend fun crearMovimiento(@Body movimiento: MovimientoDto): MovimientoDto

    @PUT("api/movimientos/{id}")
    suspend fun guardarMovimiento(@Path("id") id: String, @Body movimiento: MovimientoDto): MovimientoDto

    @GET("api/solicitudes")
    suspend fun listarSolicitudes(): List<SolicitudDto>

    @POST("api/solicitudes")
    suspend fun crearSolicitud(@Body solicitud: SolicitudDto): SolicitudDto

    @PUT("api/solicitudes/{id}")
    suspend fun guardarSolicitud(@Path("id") id: String, @Body solicitud: SolicitudDto): SolicitudDto
}

/** API externa de feriados públicos (https://date.nager.at), sin clave de acceso. */
interface ApiFeriados {

    @GET("api/v3/PublicHolidays/{anio}/{pais}")
    suspend fun feriados(@Path("anio") anio: Int, @Path("pais") pais: String): List<FeriadoDto>
}
