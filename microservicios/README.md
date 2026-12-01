# Microservicios de ProbadorApp

Dos microservicios en **Spring Boot 3.5 (Java 17)** con **MySQL**. La app Android los consume con Retrofit.

| Microservicio | Puerto | Base de datos | Recursos |
|---|---|---|---|
| `ms-incidencias` | 8081 | `probador_incidencias` | Incidencias (F-04) y objetos encontrados (F-05) |
| `ms-personal` | 8082 | `probador_personal` | Movimientos de personal (F-06) y solicitudes de refuerzo (F-07, F-08) |

Cada uno tiene capas `model` (entidad JPA con validaciones), `repository` (JpaRepository), `service`, `controller` (REST) y `exception` (errores 400 y 404 en JSON).

## Cómo ejecutar

1. Abrir **XAMPP** e iniciar **MySQL** (usuario `root` sin contraseña). Las bases de datos se crean solas.
2. En **IntelliJ IDEA**: *File > Open* y elegir `microservicios/ms-incidencias/pom.xml` (abrir como proyecto). Esperar a que Maven descargue las dependencias.
3. Ejecutar `MsIncidenciasApplication`. Debe decir `Tomcat started on port 8081`.
4. Repetir con `microservicios/ms-personal/pom.xml` y `MsPersonalApplication` (puerto 8082).
5. Probar en el navegador: http://localhost:8081/api/incidencias y http://localhost:8082/api/movimientos (responden `[]` la primera vez).

Si MySQL usa otra contraseña, cambiarla en `src/main/resources/application.properties`.

## Endpoints

### ms-incidencias (http://localhost:8081)

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/incidencias` | Lista todas. Filtros opcionales: `?probadorId=mujer-1`, `?abierta=true` |
| GET | `/api/incidencias/{id}` | Busca una (404 si no existe) |
| POST | `/api/incidencias` | Crea (201). Valida tipo y descripción de 10 a 200 caracteres (400 si no) |
| PUT | `/api/incidencias/{id}` | Reemplaza; si no existía, la crea con ese id |
| PATCH | `/api/incidencias/{id}/cerrar` | Cierra la incidencia con la hora actual |
| DELETE | `/api/incidencias/{id}` | Elimina (204, o 404 si no existe) |
| GET | `/api/objetos` | Lista objetos. Filtro opcional `?estado=GUARDADO` |
| GET, PUT, DELETE | `/api/objetos/{id}` | Busca, reemplaza o elimina un objeto |
| POST | `/api/objetos` | Registra un objeto encontrado |

### ms-personal (http://localhost:8082)

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/movimientos` | Lista. Filtro opcional `?usuarioUid=diego` |
| GET, PUT, DELETE | `/api/movimientos/{id}` | Busca, reemplaza o elimina un movimiento |
| POST | `/api/movimientos` | Registra un movimiento |
| GET | `/api/solicitudes` | Lista. Filtro opcional `?estado=PENDIENTE` |
| GET, PUT, DELETE | `/api/solicitudes/{id}` | Busca, reemplaza (aceptar, rechazar, cancelar) o elimina |
| POST | `/api/solicitudes` | Crea una solicitud de refuerzo |

La colección `ProbadorApp.postman_collection.json` tiene un ejemplo de cada endpoint (Postman: *Import*).

## Pruebas

En IntelliJ: clic derecho sobre `src/test/java` y *Run 'All Tests'*. Son pruebas del servicio con Mockito y del controlador con `@WebMvcTest` (no necesitan MySQL).
