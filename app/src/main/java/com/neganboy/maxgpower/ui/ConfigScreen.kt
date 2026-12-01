package com.neganboy.maxgpower.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neganboy.maxgpower.CtlClient
import com.neganboy.maxgpower.MaxGState
import com.neganboy.maxgpower.MaxGViewModel
import com.neganboy.maxgpower.ThemeMode

/**
 * Pestaña Configuración de MaxG Power (antes "Auto", v1.14):
 * solo quedan modo noche, red y carga, y buscar mejoras (sonda).
 * Nada automático: ningún ajuste se aplica solo, todo se aplica
 * cuando Alejandro lo toca. El modo inteligente se eliminó en v1.13
 * y en v1.14 se eliminó todo lo demás que se aplicaba solo (perfil
 * al arrancar, supervisor, guardián de calor, vigilante de topes,
 * GPU y modo mando). El botón "Revertir todo" queda como red de
 * seguridad.
 */
@Composable
fun ConfigScreen(vm: MaxGViewModel, state: MaxGState, onRevertAll: () -> Unit) {
    var sondaText by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    LazyColumn(Modifier.padding(horizontal = 18.dp)) {
        // Modo noche
        item {
            NeuCard(Modifier.padding(top = 18.dp)) {
                SectionTitle("Modo noche")
                SectionSub("Automático sigue el modo oscuro de tu teléfono. También puedes fijar claro u oscuro a mano.")
                Spacer(Modifier.height(12.dp))
                val themeMode by vm.themeMode.collectAsState()
                val systemDark = isSystemInDarkTheme()
                ChipFlow(
                    listOf("system" to "Automático", "light" to "Claro", "dark" to "Oscuro"),
                    when (themeMode) {
                        ThemeMode.LIGHT -> "light"
                        ThemeMode.DARK -> "dark"
                        else -> "system"
                    }
                ) { id ->
                    vm.setThemeMode(context, when (id) {
                        "light" -> ThemeMode.LIGHT
                        "dark" -> ThemeMode.DARK
                        else -> ThemeMode.SYSTEM
                    })
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    when (themeMode) {
                        ThemeMode.LIGHT -> "Ahora: claro (manual)."
                        ThemeMode.DARK -> "Ahora: oscuro (manual)."
                        else -> if (systemDark) "Ahora: oscuro (tu teléfono está en modo oscuro)." else "Ahora: claro (tu teléfono está en modo claro)."
                    },
                    fontSize = 12.5.sp, color = NeuColors.Muted
                )
            }
        }

        // Red y carga
        item { GroupHeader("Red y carga") }
        item {
            NeuCard {
                RuleRow("Red optimizada", null) {
                    NeuSwitch(state.tune.net) {
                        vm.runCommand("Ajustes") { CtlClient.tuneSet("net", if (!state.tune.net) "1" else "0") }
                    }
                }
                Spacer(Modifier.height(14.dp))
                RuleRow("Lectura anticipada (I/O)", null) {
                    NeuSwitch(state.tune.io) {
                        vm.runCommand("Ajustes") { CtlClient.tuneSet("io", if (!state.tune.io) "1" else "0") }
                    }
                }
                Spacer(Modifier.height(14.dp))
                RuleRow("Animaciones reducidas", null) {
                    NeuSwitch(state.tune.anim) {
                        vm.runCommand("Ajustes") { CtlClient.tuneSet("anim", if (!state.tune.anim) "1" else "0") }
                    }
                }
                Spacer(Modifier.height(14.dp))
                RuleRow("BBR (TCP)", null) {
                    NeuSwitch(state.tune.ccOn) {
                        vm.runCommand("Ajustes") { CtlClient.tuneSet("cc", if (!state.tune.ccOn) "1" else "0") }
                    }
                }
                if (state.tune.cc.isNotEmpty()) Text("Algoritmo actual: ${state.tune.cc}", fontSize = 12.5.sp, color = NeuColors.Muted, modifier = Modifier.padding(top = 10.dp))
                if (state.tune.ra.isNotEmpty()) Text("Read-ahead: ${state.tune.ra}", fontSize = 12.5.sp, color = NeuColors.Muted, modifier = Modifier.padding(top = 10.dp))
            }
        }
        item {
            NeuCard(Modifier.padding(top = 20.dp)) {
                SectionTitle("DNS privado")
                SectionSub("Un DNS rápido acelera el primer contacto con cada sitio (mapas, tiles, páginas). Opcional: quien lo ofrece ve los nombres de los sitios que visitas.")
                Spacer(Modifier.height(8.dp))
                Text(if (state.tune.dns.isNotEmpty()) "DNS actual: ${state.tune.dns}" else "DNS: el de tu red.", fontSize = 12.5.sp, color = NeuColors.Muted)
            }
        }

        // Buscar mejoras (sonda)
        item { GroupHeader("Buscar mejoras") }
        item {
            NeuCard {
                SectionSub("Sonda de diagnóstico: mide y guarda un informe de tu teléfono para encontrar qué mejorar.")
                Spacer(Modifier.height(12.dp))
                NeuButton("Sonda rápida (rendimiento)", primary = true) {
                    vm.runCommand("Sonda") { CtlClient.sondaPerf() }
                }
                Spacer(Modifier.height(12.dp))
                NeuButton("Sonda de hardware") {
                    vm.runCommand("Sonda") { CtlClient.sondaHw() }
                }
                Spacer(Modifier.height(12.dp))
                NeuButton("Sonda profunda") {
                    vm.runCommand("Sonda") { CtlClient.sondaDeep() }
                }
                Spacer(Modifier.height(12.dp))
                NeuButton("Ver hallazgos de la última sonda") {
                    sondaText = CtlClient.sondaFindings()
                }
                sondaText?.let { Text(it.take(2000), fontSize = 11.sp, color = NeuColors.Muted, modifier = Modifier.padding(top = 10.dp)) }
            }
        }

        // Red de seguridad: revertir todo (antes estaba en la tarjeta Módulo)
        item {
            NeuCard(Modifier.padding(top = 20.dp)) {
                NeuButton("Revertir todo y detener MaxG") {
                    onRevertAll()
                }
            }
        }

        item { Spacer(Modifier.height(32.dp)) }
    }
}
