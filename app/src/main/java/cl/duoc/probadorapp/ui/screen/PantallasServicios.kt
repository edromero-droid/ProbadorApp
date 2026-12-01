@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.probadorapp.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.probadorapp.data.remote.EstadoServicio
import cl.duoc.probadorapp.ui.components.BotonMenu
import cl.duoc.probadorapp.ui.components.FilaDato
import cl.duoc.probadorapp.ui.viewmodel.FeriadoUi
import cl.duoc.probadorapp.ui.viewmodel.FeriadosViewModel
import cl.duoc.probadorapp.ui.viewmodel.ServicioUi
import cl.duoc.probadorapp.ui.viewmodel.SincronizacionViewModel

// ---------------------------------------------------------------------- Feriados (API externa)

/** Próximos feriados de Chile, obtenidos con Retrofit desde la API Nager.Date. */
@Composable
fun PantallaFeriados(vm: FeriadosViewModel) {
    val ui by vm.estado.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Feriados", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = { BotonMenu() },
                actions = { IconButton(onClick = vm::reintentar) { Icon(Icons.Filled.Refresh, contentDescription = "Actualizar") } },
            )
        },
    ) { relleno ->
        Box(Modifier.fillMaxSize().padding(relleno), contentAlignment = Alignment.TopCenter) {
            when {
                ui.cargando -> CircularProgressIndicator(Modifier.padding(32.dp))
                ui.error != null -> MensajeError(ui.error.orEmpty(), vm::reintentar)
                else -> LazyColumn(
                    Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item { Spacer(Modifier.height(4.dp)) }
                    ui.proximo?.let { p -> item { TarjetaProximoFeriado(p, ui.recomendacion) } }
                    item {
                        Text("Próximos feriados en Chile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(ui.lista.drop(1), key = { it.fecha + it.nombre }) { f -> FilaFeriado(f, Modifier.animateItem()) }
                    item {
                        Text(
                            "Fuente: API pública Nager.Date (date.nager.at). Estos datos no se guardan en Room ni en los microservicios.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaProximoFeriado(p: FeriadoUi, recomendacion: String?) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(10.dp))
                Text("Próximo feriado · ${p.cuando}", fontWeight = FontWeight.Bold)
            }
            Text(p.nombre, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            Text(p.fechaTexto)
            AnimatedVisibility(visible = recomendacion != null) {
                Surface(color = Color(0xFFFFF3E0), shape = MaterialTheme.shapes.medium) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = Color(0xFFE65100))
                        Spacer(Modifier.width(8.dp))
                        Text(recomendacion.orEmpty(), color = Color(0xFF5D4037))
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaFeriado(f: FeriadoUi, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(f.nombre, fontWeight = FontWeight.Bold)
                Text(f.fechaTexto + if (f.finDeSemanaLargo) " · Fin de semana largo" else "", style = MaterialTheme.typography.bodySmall)
            }
            Text(f.cuando, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun MensajeError(texto: String, alReintentar: () -> Unit) {
    Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Icons.Filled.CloudOff, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.outline)
        Text(texto)
        OutlinedButton(onClick = alReintentar) { Text("Reintentar") }
    }
}

// ---------------------------------------------------------------------- Servidor (microservicios propios)

/** Estado de la conexión con los microservicios y sincronización manual. */
@Composable
fun PantallaSincronizacion(vm: SincronizacionViewModel) {
    val ui by vm.estado.collectAsStateWithLifecycle()
    Scaffold(
        topBar = { TopAppBar(title = { Text("Servidor", fontWeight = FontWeight.ExtraBold) }, navigationIcon = { BotonMenu() }) },
    ) { relleno ->
        Box(Modifier.fillMaxSize().padding(relleno), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 720.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ui.servicios.forEach { TarjetaServicio(it) }
                AnimatedVisibility(visible = ui.error != null) {
                    Surface(color = Color(0xFFFFEBEE), shape = MaterialTheme.shapes.medium) {
                        Text(
                            "${ui.error.orEmpty()}. Revise que el microservicio esté corriendo y que MySQL de XAMPP esté iniciado. " +
                                "La app sigue funcionando con los datos locales y enviará lo pendiente al reconectar.",
                            modifier = Modifier.padding(12.dp),
                            color = Color(0xFFB71C1C),
                        )
                    }
                }
                Card {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text("Registros en el servidor", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 6.dp))
                        ui.registros.forEach { (k, v) -> FilaDato(k, v) }
                        HorizontalDivider(Modifier.padding(vertical = 6.dp))
                        FilaDato("Pendientes de enviar", ui.pendientes.toString())
                        FilaDato("Enviados en esta sesión", ui.enviados.toString())
                        FilaDato("Recibidos del servidor", ui.recibidos.toString())
                        FilaDato("Última sincronización", ui.ultima)
                    }
                }
                Button(
                    onClick = vm::sincronizarAhora,
                    enabled = !ui.sincronizando,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    if (ui.sincronizando) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Sync, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Sincronizar ahora", fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    "Cada incidencia, objeto, movimiento y solicitud se envía apenas cambia, y cada 15 segundos se reciben los cambios hechos en el servidor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

@Composable
private fun TarjetaServicio(s: ServicioUi) {
    val (icono, color) = when (s.estado) {
        EstadoServicio.EN_LINEA -> Icons.Filled.CloudDone to Color(0xFF2E7D32)
        EstadoServicio.SIN_CONEXION -> Icons.Filled.CloudOff to Color(0xFFC62828)
        EstadoServicio.SIN_PROBAR -> Icons.Filled.CloudSync to Color(0xFF546E7A)
    }
    Card {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icono, contentDescription = null, tint = color)
                Spacer(Modifier.width(10.dp))
                Text(s.nombre, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(s.estado.texto, color = color, fontWeight = FontWeight.Bold)
            }
            Text(s.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            s.endpoints.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}
