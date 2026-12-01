# ProbadorApp

## 1. Nombre del proyecto

**ProbadorApp**: aplicación Android para gestionar los probadores de la Tienda Departamental Rincón Sur (caso CITT). Detecta la ocupación de cada probador con sensores, entrega números de atención y los llama en orden, alerta al personal y lleva el control del personal de cada departamento.

## 2. Integrantes

- Eduardo Romero
- Reinel Hernández

**Asignatura:** DSY1105 Desarrollo de Aplicaciones Móviles, sección 009V, Grupo 6
**Docente:** Sergio Fuentes
**Repositorio:** https://github.com/edromero-droid/ProbadorApp
**Trello:** https://trello.com/b/AKXJX9Qq/probadorappgrupo6-ep4

La especificación completa está en *ProbadorApp_Especificacion_y_Diseno_v3.0.pdf*.

## Estructura del repositorio

| Carpeta | Contenido |
|---|---|
| `app/`, `gradle/`, `build.gradle.kts` | App Android (Kotlin, Jetpack Compose, MVVM, Room, Retrofit) |
| `keystore/` | Llave de firma `probadorapp.jks` y `keystore.properties` |
| `microservicios/ms-incidencias/` | Microservicio Spring Boot de incidencias y objetos encontrados (puerto 8081) |
| `microservicios/ms-personal/` | Microservicio Spring Boot de movimientos y solicitudes de refuerzo (puerto 8082) |
| `microservicios/ProbadorApp.postman_collection.json` | Ejemplos de todos los endpoints para Postman |
| `apk/` | APK firmado (`app-release.apk`) |
| `docs/capturas/` | Capturas del APK, la llave, las pruebas, la cobertura y Trello |

## 3. Funcionalidades

| Módulo | Pantallas | Formularios |
|---|---|---|
| Acceso | Iniciar sesión, Marcar turno, bloqueo por inactividad | F-01, F-02 |
| Operación | Panel de probadores, Detalle, Número sin celular, Cola del día, Alertas | |
| Incidencias | Incidencias (cerrar y eliminar), Reportar incidencia (con foto), Resumen | F-04 |
| Objetos encontrados | Objetos (búsqueda, entregar, derivar), Registrar objeto (con foto) | F-05 |
| Personal | Personal y cobertura, Mover persona, Solicitudes de refuerzo, Responder solicitud, Cambio de jefatura, Historial | F-06, F-07, F-08, F-09, F-10 |
| Configuración | Ajustes, Probadores y dispositivos, Configurar probador, Configuración del equipo | F-03, F-11, F-12 |
| Equipo del departamento | Pantalla de turnos con anuncio por voz | |
| Simulador | Señales manuales y modo automático | F-13 |
| Servicios en línea | Servidor (estado de los microservicios y sincronización manual), Feriados (API externa) | |

### Formularios y validación

Cada campo tiene ícono, muestra el error bajo el campo con un ícono de error y una animación, y el botón de envío queda deshabilitado mientras haya errores. La validación está en `domain/validation/Validaciones.kt` y en los ViewModel, separada de las pantallas.

### Persistencia local: un DAO por formulario

| Formulario | DAO | Tablas |
|---|---|---|
| F-01 Iniciar sesión | `UsuarioDao` | `usuarios` (hash y sal de la contraseña, nunca la contraseña) |
| F-02 Marcar turno | `TurnoDao` | `turnos` |
| F-03 Configuración del equipo | `EquipoDao` | `equipo` |
| F-04 Reportar incidencia | `IncidenciaDao` | `incidencias` |
| F-05 Registrar objeto encontrado | `ObjetoDao` | `objetos` |
| F-06 Mover persona | `MovimientoDao` | `movimientos` |
| F-07 y F-08 Solicitudes de refuerzo | `SolicitudDao` | `solicitudes` |
| F-09 Cambio de jefatura | `JefaturaDao` | `jefaturas`, `jefes_actuales` |
| F-10 Filtro del historial | Lee `TurnoDao`, `MovimientoDao`, `SolicitudDao` y `JefaturaDao` | |
| F-11 Configurar probador | `ProbadorDao` | `probadores` |
| F-12 Ajustes | `AjustesDao` | `parametros`, `minimos_personal` |
| F-13 Simulador | `SenalDao` | `senales` |

También se guardan la cola (`NumeroDao`), las ocupaciones (`OcupacionDao`) y el catálogo de prendas (`PrendaDao`). `PersistenciaOperacion` guarda cada cambio y recupera los datos al abrir la aplicación. DataStore guarda la sesión abierta, el modo automático y si ya se pidió el permiso de notificaciones.

### Recursos nativos

| Recurso | Dónde | Permiso |
|---|---|---|
| Cámara | Foto de evidencia en Reportar incidencia y Registrar objeto (`TakePicture` + `FileProvider`, vista previa con Coil y bordes redondeados) | `CAMERA`, con explicación previa y opción "Abrir configuración" |
| Notificaciones | Aviso de cada alerta nueva a las personas que corresponde | `POST_NOTIFICATIONS` (Android 13+), pedido al iniciar sesión |
| Ubicación | Identificar la tienda más cercana en la configuración del equipo | `ACCESS_COARSE_LOCATION`, con explicación previa; si se deniega, se elige de la lista |
| Texto a voz | Anuncio de cada llamado en la pantalla de turnos | No requiere permiso |

El estado de los permisos se ve en **Ajustes**.

### Animaciones

Errores de los formularios (`AnimatedVisibility`), color de las tarjetas de probador (`animateColorAsState`), barra de tiempo (`animateFloatAsState`), número entregado y llamado del televisor (`AnimatedContent`), foto (`Crossfade`), listas (`animateItem`), alertas del panel en el celular y mensaje de ajustes guardados.

### Diseño adaptable

`MainActivity` calcula la clase de tamaño de la ventana. En tablet horizontal el menú es fijo, en tablet vertical es una barra de íconos y en celular se abre con el botón de la barra superior. Las pantallas pasan de dos columnas a una según el ancho.

## 4. Endpoints utilizados

### Microservicios propios (Retrofit, `data/remote/Apis.kt`)

| Microservicio | Método y ruta | Uso en la app |
|---|---|---|
| ms-incidencias | `GET /api/incidencias` | Recibir incidencias registradas desde otras tablets o desde Postman |
| ms-incidencias | `POST /api/incidencias` | Enviar una incidencia nueva (F-04 Reportar incidencia) |
| ms-incidencias | `PUT /api/incidencias/{id}` | Enviar el cierre de una incidencia |
| ms-incidencias | `DELETE /api/incidencias/{id}` | Eliminar una incidencia registrada por error |
| ms-incidencias | `GET`, `POST /api/objetos`, `PUT`, `DELETE /api/objetos/{id}` | Objetos encontrados (F-05), entregar y derivar |
| ms-personal | `GET`, `POST /api/movimientos`, `PUT /api/movimientos/{id}` | Movimientos de personal (F-06) y cambios por refuerzo o jefatura |
| ms-personal | `GET`, `POST /api/solicitudes`, `PUT /api/solicitudes/{id}` | Solicitudes de refuerzo (F-07) y su respuesta (F-08) |

El microservicio también expone `GET /{id}`, `PATCH /api/incidencias/{id}/cerrar` y filtros (ver `microservicios/README.md`).

**Cómo se sincroniza** (`data/remote/SincronizacionRemota.kt`): cada cambio en incidencias, objetos, movimientos o solicitudes se envía apenas ocurre (POST si el servidor no lo tiene, PUT si cambió, DELETE si se eliminó). Cada 15 segundos la app pide los datos al servidor (GET) y aplica lo que cambió allá; por ejemplo, una incidencia cerrada o eliminada desde Postman se cierra o elimina en la app y el probador vuelve a quedar Libre.

### API externa: feriados de Chile (Nager.Date)

| Método y ruta | Uso en la app |
|---|---|
| `GET https://date.nager.at/api/v3/PublicHolidays/{año}/CL` | Pantalla **Feriados** y tarjeta "Próximo feriado" en **Personal y cobertura** |

Se consume con Retrofit (`ApiFeriados`, `RepositorioFeriados`). Si el próximo feriado está a 7 días o menos, la app recomienda revisar el mínimo de personal y las solicitudes de refuerzo, y avisa si es fin de semana largo. Estos datos se guardan solo en memoria: no tocan Room ni los microservicios propios.

## 5. Pasos para ejecutar

### a) Microservicios

1. Abrir **XAMPP** e iniciar **MySQL** (usuario `root` sin contraseña). Las bases `probador_incidencias` y `probador_personal` se crean solas.
2. En **IntelliJ IDEA** abrir `microservicios/ms-incidencias/pom.xml` como proyecto y ejecutar `MsIncidenciasApplication` (puerto 8081).
3. Abrir `microservicios/ms-personal/pom.xml` y ejecutar `MsPersonalApplication` (puerto 8082).
4. Comprobar en el navegador: http://localhost:8081/api/incidencias y http://localhost:8082/api/movimientos.

Detalle en [`microservicios/README.md`](microservicios/README.md).

### b) App Android

1. Abrir Android Studio y elegir **Open**, luego la carpeta del repositorio (la que contiene `app/` y `settings.gradle.kts`).
2. Esperar la sincronización de Gradle (Gradle Wrapper 8.13 y el JDK de Android Studio).
3. Ejecutar la configuración **app** en un emulador o dispositivo con Android 7.0 (API 24) o superior. Se recomienda un emulador de tablet en horizontal (Pixel Tablet) y también probar en un teléfono (Pixel 8) para ver el diseño compacto.
4. Iniciar sesión con un usuario de prueba. En el menú, **Servidor** muestra si los dos microservicios están **En línea**.

En el emulador, la app llega al computador por `10.0.2.2`. Para un **celular físico**, cambiar `probador.host` en `gradle.properties` por la IP del computador en la misma red wifi (por ejemplo `192.168.1.20`), sincronizar Gradle y permitir los puertos 8081 y 8082 en el firewall de Windows.

Si los microservicios están apagados, la app sigue funcionando con Room y envía lo pendiente cuando vuelven.

### Usuarios de prueba

La contraseña de todos es `Rincon2026`.

| Correo | Rol |
|---|---|
| ana.perez@rinconsur.test | Jefa de tienda: ve los tres departamentos, mueve personal, cambia jefaturas, configura probadores y equipo, usa el simulador |
| valentina.rojas@rinconsur.test | Jefa del departamento Mujer |
| matias.gonzalez@rinconsur.test | Jefe del departamento Hombre |
| camila.munoz@rinconsur.test | Vendedora de Mujer |
| diego.torres@rinconsur.test | Vendedor de Hombre (parte fuera de turno) |

## Arquitectura

Patrón **MVVM** con repositorios y un motor de reglas:

| Capa | Paquete | Responsabilidad |
|---|---|---|
| Model | `domain/model` | Datos del dominio: probadores, números, alertas, incidencias, objetos, personal, solicitudes, jefaturas. |
| Reglas y validaciones | `domain/rules`, `domain/validation` | Funciones puras con las reglas de negocio (RN) y las validaciones de los formularios. No dependen de Android y tienen pruebas unitarias. |
| Motor | `engine` | `MotorReglas` (señales, asignación de números, tiempos, incidencias, probadores), `GestionPersonal` (movimientos, solicitudes, jefaturas, cobertura) y `GestionObjetos`. |
| Repository | `data/repository`, `data/session`, `data/local` | Estado de la tienda con transacciones, sesión, y persistencia en Room y DataStore. |
| Red | `data/remote` | Retrofit: interfaces de los microservicios y de la API externa, DTO, repositorios remotos y sincronización. |
| ViewModel | `ui/viewmodel` | Estado de cada pantalla con `StateFlow`; recibe los eventos de la interfaz y valida cada campo. |
| Screens y Composables | `ui/screen`, `ui/components`, `navigation` | Pantallas en Jetpack Compose con Material Design 3, componentes reutilizables y el grafo de navegación. |
| Recursos nativos | `nativo`, `ui/components/Camara.kt` | Notificaciones, texto a voz, ubicación y cámara. |

Las dependencias se crean una vez en `Contenedor.kt` (inyección manual).

## Cómo probar la demostración

1. Entrar como **Ana** (jefa de tienda), abrir **Simulador** y activar el **Modo automático**.
2. En **Panel** se ven los probadores, la cola y las alertas cambiando en tiempo real.
3. Tocar un probador: **Reportar incidencia** con foto (abre el resumen) o **Registrar objeto encontrado**.
4. En **Personal**, mover a Diego o a Tomás de departamento. Hombre parte bajo su mínimo y genera una alerta de cobertura baja.
5. Entrar como **Matías** y en **Solicitudes** pedir un vendedor a Mujer; entrar como **Valentina** y aceptarla eligiendo a la vendedora.
6. Como Ana, **Cambio de jefatura**: elegir Mujer y a Matías; la app pide quién queda a cargo de Hombre.
7. **Historial** muestra marcas de turno, movimientos, solicitudes y jefaturas del día, con filtro por fecha y persona.
8. **Ajustes**: bajar el tiempo máximo a 1 minuto para ver alertas de tiempo excedido, o el bloqueo a 1 minuto para ver el bloqueo de la tablet.
9. **Equipo**: elegir "Equipo de departamento" para ver la pantalla de turnos con voz. Para volver, el ícono de engranaje pide las credenciales de Ana.
10. Cerrar y abrir la app: la sesión se recupera bloqueada y los datos siguen ahí.
11. **Servidor**: con los microservicios corriendo, ambos aparecen **En línea** y se ven los registros guardados en MySQL. Reportar una incidencia y comprobar en Postman (`GET /api/incidencias`) que llegó. Luego cerrarla desde Postman (`PATCH /api/incidencias/{id}/cerrar`): en 15 segundos la app la muestra cerrada y el probador vuelve a Libre.
12. **Feriados**: muestra los próximos feriados de Chile desde la API externa; el próximo también aparece en **Personal y cobertura**.

## Pruebas unitarias

Clic derecho sobre `app/src/test/java` y **Run 'Tests in ...'**, o en la terminal:

```
./gradlew testDebugUnitTest
```

Son 116 pruebas con **JUnit 4**, **MockK**, **kotlinx-coroutines-test** y **MockWebServer**:

| Módulo | Pruebas |
|---|---|
| ViewModel | Todas las pantallas con lógica: sesión, panel, detalle, cola, turnos, incidencias, objetos, alertas, personal, solicitudes, jefatura, ajustes, configuración, feriados y servidor (`ui/*Test.kt`) |
| Repository remoto | Endpoints de Retrofit contra un servidor falso (MockWebServer), API de feriados con MockK, sincronización con un servidor en memoria |
| Motor y reglas | Validaciones, reglas de negocio, motor, personal, objetos, sesión y recuperación de datos |

### Cobertura (Kover)

```
./gradlew koverHtmlReportDebug
```

El informe queda en `app/build/reports/kover/htmlDebug/index.html`. Se mide la lógica de la app (modelo, reglas, motor, repositorios, red y ViewModel). Se excluyen las pantallas de Compose, la navegación, los recursos nativos y Room, porque necesitan un dispositivo (pruebas instrumentadas).

## 6. APK firmado

La firma está configurada en `app/build.gradle.kts` (`signingConfigs.release`) y lee los datos de `keystore/keystore.properties`:

| Dato | Valor |
|---|---|
| Archivo | `keystore/probadorapp.jks` |
| Alias | `probadorapp` |
| Validez | 10.000 días |

Para generar el APK firmado:

- Android Studio: **Build > Generate Signed App Bundle or APK > APK**, elegir `keystore/probadorapp.jks` con los datos de `keystore.properties`, variante **release**. O bien:
- Terminal: `./gradlew assembleRelease`. El APK queda en `app/build/outputs/apk/release/app-release.apk`.

Copiar el APK a la carpeta `apk/` del repositorio. Para comprobar la firma: `apksigner verify --print-certs apk/app-release.apk` (en `Android/Sdk/build-tools/<versión>/`).

> En una app real, el `.jks` y sus contraseñas no se suben a un repositorio público. Aquí se incluyen porque la evaluación lo pide.

**Capturas:** `docs/capturas/apk-firmado.png` (APK generado) y `docs/capturas/jks.png` (llave en el repositorio).

## Si Gradle no sincroniza

- **Error en el complemento de cobertura (Kover):** comentar `alias(libs.plugins.kover)` en `app/build.gradle.kts` y en `build.gradle.kts`, y el bloque `kover { }`. La app y las pruebas funcionan igual; solo se pierde el informe de cobertura.
- **La app dice "Sin conexión" en Servidor:** revisar que MySQL de XAMPP y los dos microservicios estén corriendo, y en un celular físico que `probador.host` tenga la IP del computador.
- **Versión de Kotlin incompatible en alguna biblioteca:** subir `kotlin` en `gradle/libs.versions.toml` a la que indique el mensaje y usar la versión de `ksp` que corresponda.
- **Falta el SDK 36:** instalarlo desde *Tools > SDK Manager*.
- **Al instalar sobre una versión anterior:** la base de datos cambió de versión y se recrea sola; los datos de prueba anteriores se borran.
