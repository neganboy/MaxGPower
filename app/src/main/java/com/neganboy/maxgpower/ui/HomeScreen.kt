package com.neganboy.maxgpower.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neganboy.maxgpower.Conflict
import com.neganboy.maxgpower.CtlClient
import com.neganboy.maxgpower.MaxGState
import com.neganboy.maxgpower.MaxGViewModel

/**
 * Pestaña Perfiles, copiada de la WebUI (s-perf): anillo principal,
 * quién manda, lista de perfiles por grupos, mis perfiles, calor,
 * gobernador e incluido siempre.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(vm: MaxGViewModel, state: MaxGState) {
    var scanResults by remember { mutableStateOf<List<Conflict>?>(null) }
    var govOpen by remember { mutableStateOf(false) }
    var includedOpen by remember { mutableStateOf(false) }
    var bgPkg by remember { mutableStateOf("") }
    var cpuPerf by remember(state.cpuManPerf) { mutableStateOf(state.cpuManPerf) }
    var cpuPrime by remember(state.cpuManPrime) { mutableStateOf(state.cpuManPrime) }
    // CPU en modo manual por tope (lo manda el botón «Aplicar tope CPU», no un perfil)
    val cpuManual = state.cpuMode == "manual" && !state.manual.on

    val maxPlan = state.plans["maximo"]
    val maxPrime = maxPlan?.prime ?: 4320000
    val maxGpu = maxPlan?.gpu ?: 1100000000
    val curPlan = state.plans[state.profile]
    val curInfo = MaxGState.PROFILES.firstOrNull { it.first == state.profile }

    LazyColumn(Modifier.padding(horizontal = 18.dp)) {
        if (state.safe) {
            item {
                NeuCard(Modifier.padding(top = 18.dp)) {
                    Text("Modo seguro activo", fontWeight = FontWeight.Bold, color = NeuColors.Bad, fontSize = 16.sp)
                    SectionSub("El teléfono se reinició 3 veces seguidas sin estabilizarse, así que no se aplica nada al arrancar.")
                    Spacer(Modifier.height(12.dp))
                    NeuButton("Desactivar modo seguro", primary = true) {
                        vm.runCommand("Modo seguro") { CtlClient.safeClear() }
                    }
                }
            }
        }

        // El módulo no reconoce el dispositivo (DEV|0): se muestra el motivo.
        if (!state.device.ok && state.device.why.isNotEmpty()) {
            item {
                NeuCard(Modifier.padding(top = 18.dp)) {
                    Text("Revisar dispositivo", fontWeight = FontWeight.Bold, color = NeuColors.Warn, fontSize = 16.sp)
                    SectionSub(state.device.why)
                }
            }
        }

        // Anillo principal del perfil activo (compacto: anillo arriba, no centrado,
        // para que la tarjeta no se estire con un hueco vacío en medio).
        item {
            NeuCard(Modifier.padding(top = 18.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    if (cpuManual) {
                        RingGauge(
                            pctA = state.cpuManPrime.toFloat(),
                            pctB = (curPlan?.gpu ?: 100).toFloat(),
                            centerText = "${state.cpuManPrime}%",
                            centerSub = "potencia"
                        )
                    } else if (curPlan != null) {
                        RingGauge(
                            pctA = curPlan.prime * 100f / maxPrime,
                            pctB = curPlan.gpu * 100f / maxGpu,
                            centerText = "${(curPlan.prime * 100 / maxPrime)}%",
                            centerSub = "potencia"
                        )
                    } else {
                        RingGauge(100f, 100f, "100%", "sin cambios")
                    }
                    Column(Modifier.weight(1f).padding(start = 18.dp)) {
                        Text(
                            if (cpuManual) "CPU manual" else curInfo?.second ?: if (state.profile == "stock") "Original" else state.profile,
                            fontSize = 19.sp, fontWeight = FontWeight.Bold, color = NeuColors.Text
                        )
                        Text(
                            if (cpuManual) "Tus topes: núcleos 0-5 ${state.cpuManPerf}% · prime ${state.cpuManPrime}%. Elige un perfil para volver a uno."
                            else curInfo?.third ?: "Tu ROM tal cual: sin topes ni ajustes de MaxG Power.",
                            fontSize = 12.5.sp, color = NeuColors.Muted, modifier = Modifier.padding(top = 4.dp)
                        )
                        // Los chips se envuelven (FlowRow): en una Row no cabían los 3
                        // en la columna angosta. Los valores son PORCENTAJES del perfil,
                        // no frecuencias (antes se mostraba "21 MHz" por error).
                        FlowRow(
                            Modifier.padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (cpuManual) {
                                InfoChip("Núcleos 0-5 · ${state.cpuManPerf}%")
                                InfoChip("Prime · ${state.cpuManPrime}%")
                            } else if (curPlan != null) {
                                InfoChip("Núcleos 0-5 · ${curPlan.perf}%")
                                InfoChip("Prime · ${curPlan.prime}%")
                                if (curPlan.gpu > 0) InfoChip("GPU · ${curPlan.gpu}%", gray = true)
                            } else {
                                InfoChip("Original", gray = true)
                            }
                        }
                        state.autoNow?.let { now ->
                            if (now.prof.isNotEmpty()) {
                                Row(Modifier.padding(top = 6.dp)) {
                                    InfoChip("Auto: ${profileShort(now.prof)}")
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "CPU: gobernador ${state.govCur.ifEmpty { "—" }} · calor ${MaxGState.HEAT_MODE_NAMES[state.heat.mode] ?: state.heat.mode}",
                    fontSize = 12.5.sp, color = NeuColors.Muted
                )
                Text(
                    "GPU: ${if (state.gpu.clk > 0) "${state.gpu.clk} MHz" else "—"} · piso ${if (state.gpu.floor > 0) "${state.gpu.floor} MHz" else "apagado"} · modo ${state.gpuMode}",
                    fontSize = 12.5.sp, color = NeuColors.Muted
                )
            }
        }

        // Quién manda ahora
        item {
            NeuCard(Modifier.padding(top = 20.dp)) {
                SectionTitle("Quién manda ahora")
                SectionSub("Qué tiene el control de la CPU y la GPU en este momento. Si dos chocan, lo ves aquí.")
                Spacer(Modifier.height(10.dp))
                WhoRow("CPU", if (state.manual.on) "Control manual" else if (cpuManual) "Manual ${state.cpuManPerf}% / ${state.cpuManPrime}%" else profileShort(state.profile))
                WhoRow("GPU", when (state.gpuMode) { "max" -> "Máximo"; "manual" -> "Manual ${state.gpuMaxPct}%"; else -> "Según perfil" })
                if (state.conflicts.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    for ((key, value) in state.conflicts) {
                        Text("⚠ ${key.uppercase()}: ${value.second}", fontSize = 12.5.sp, color = NeuColors.Warn)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    NeuButton("Revisar choques") {
                        vm.runRaw("Conflictos") {
                            val items = CtlClient.conflictsScan()
                            scanResults = items
                            if (items.isEmpty()) "Sin conflictos" else "${items.size} conflicto(s)"
                        }
                    }
                }
                scanResults?.let { items ->
                    Spacer(Modifier.height(10.dp))
                    for (c in items) {
                        Text("• [${c.level}] ${c.msg}", fontSize = 12.sp, color = NeuColors.Muted, modifier = Modifier.padding(vertical = 2.dp))
                    }
                }
            }
        }

        // Lista de perfiles por grupos, igual que la WebUI
        val groups = listOf(
            "Sin cambios" to listOf("stock"),
            "Ahorrar batería" to listOf("minimo", "ultra", "profundo", "ahorro", "bateria", "eco"),
            "Equilibrio" to listOf("juego", "medio", "diario"),
            "Rendimiento" to listOf("rendfresco", "alto", "maximo")
        )
        for ((title, ids) in groups) {
            item { GroupHeader(title) }
            item {
                NeuCard {
                    var first = true
                    for (id in ids) {
                        if (id == "stock") {
                            ProfileRow(
                                selected = state.profile == "stock" && !cpuManual,
                                title = "Original",
                                desc = "Tu ROM tal cual: sin topes ni ajustes de MaxG Power.",
                                divider = !first
                            ) { vm.runCommand("Perfil Original") { CtlClient.applyProfile("stock") } }
                        } else {
                            val info = MaxGState.PROFILES.first { it.first == id }
                            val plan = state.plans[id]
                            ProfileRow(
                                selected = state.profile == id && !cpuManual,
                                title = info.second,
                                desc = info.third,
                                right = plan?.let { "hasta ${it.prime}%" },
                                divider = !first
                            ) { vm.runCommand("Perfil ${info.second}") { CtlClient.applyProfile(id) } }
                        }
                        first = false
                    }
                }
            }
        }

        // CPU manual (como el «Manual %» de la GPU) y restablecer de fábrica
        item { GroupHeader("CPU manual") }
        item {
            NeuCard {
                SectionTitle("Velocidad máxima de CPU")
                SectionSub("Pon tú el tope exacto de cada grupo de núcleos y pulsa Aplicar. Manda sobre el perfil elegido hasta que toques otro perfil. Nunca baja del 40 %. No toca la GPU.")
                Spacer(Modifier.height(8.dp))
                SliderRow("Rendimiento (núcleos 0-5)", cpuPerf, 40..100, { cpuPerf = it }, { "$it%" })
                SliderRow("Núcleos prime", cpuPrime, 40..100, { cpuPrime = it }, { "$it%" })
                Spacer(Modifier.height(8.dp))
                NeuButton("Aplicar tope CPU $cpuPerf% / $cpuPrime%", primary = true) {
                    vm.runCommand("CPU manual") { CtlClient.cpuManual(cpuPerf, cpuPrime) }
                }
                if (cpuManual) {
                    Text("Activo: núcleos 0-5 ${state.cpuManPerf}% · prime ${state.cpuManPrime}%", fontSize = 12.5.sp, color = NeuColors.Muted, modifier = Modifier.padding(top = 10.dp))
                }
            }
        }
        item {
            NeuCard(Modifier.padding(top = 20.dp)) {
                SectionTitle("Restablecer CPU de fábrica")
                SectionSub("Devuelve el gobernador y los topes de la CPU a como los trae la ROM y quita el perfil o el tope manual. No toca la GPU (usa «Restablecer GPU de fábrica» en la pestaña GPU); «Original» lo deshace todo. Si el control manual estaba encendido, se apaga.")
                Spacer(Modifier.height(12.dp))
                NeuButton("Restablecer CPU de fábrica") {
                    vm.runCommand("CPU de fábrica") { CtlClient.cpuReset() }
                }
            }
        }

        // Mis perfiles (propios)
        item { GroupHeader("Mis perfiles") }
        item {
            NeuCard {
                SectionSub("Los que guardes desde la pestaña Manual aparecen aquí. Toca uno para activarlo. Se guardan, pero al reiniciar no se aplica nada hasta que toques uno.")
                Spacer(Modifier.height(8.dp))
                if (state.customProfiles.isEmpty() && !state.manual.has) {
                    Text("Todavía no guardaste ningún perfil propio.", fontSize = 13.sp, color = NeuColors.Muted)
                }
                if (state.manual.has) {
                    ProfileRow(
                        selected = state.profile == "u_manual",
                        title = "Manual (sin guardar)",
                        desc = "Tus ajustes manuales actuales.",
                        divider = false
                    ) { vm.runCommand("Manual") { CtlClient.manualOn() } }
                }
                var first = !state.manual.has
                for ((id, name) in state.customProfiles) {
                    ProfileRow(
                        selected = state.profile == id && !cpuManual,
                        title = name,
                        desc = "Perfil propio",
                        divider = !first
                    ) { vm.runCommand("Perfil $name") { CtlClient.applyProfile(id) } }
                    first = false
                }
            }
        }

        // Gobernador (plegable, como <details> de la WebUI)
        item {
            NeuCard(Modifier.padding(top = 20.dp)) {
                Row(
                    Modifier.fillMaxWidth().clickable { govOpen = !govOpen }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        SectionTitle("Gobernador de CPU")
                        SectionSub("Cómo decide el procesador cuándo subir y bajar de frecuencia. El de tu ROM ya viene ajustado; cámbialo solo si sabes lo que buscas.")
                    }
                    Text(if (govOpen) "▲" else "▼", color = NeuColors.Muted, fontSize = 14.sp,
                        modifier = Modifier.padding(start = 8.dp))
                }
                if (govOpen) {
                    Spacer(Modifier.height(12.dp))
                    val options = state.govList.map { it to it } + listOf("stock" to "Original (ROM)")
                    ChipFlow(options, state.govCur.ifEmpty { "stock" }) { id ->
                        vm.runCommand("Gobernador") { CtlClient.setGov(id) }
                    }
                    if (state.govCfg != "none") {
                        Text("Guardado: ${state.govCfg}", fontSize = 12.sp, color = NeuColors.Muted, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
        }
        item {
            NeuCard(Modifier.padding(top = 20.dp)) {
                Row(
                    Modifier.fillMaxWidth().clickable { includedOpen = !includedOpen }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        SectionTitle("Incluido siempre")
                    }
                    Text(if (includedOpen) "▲" else "▼", color = NeuColors.Muted, fontSize = 14.sp,
                        modifier = Modifier.padding(start = 8.dp))
                }
                if (includedOpen) {
                    SectionSub("Memoria con menos trabajo de zram y protección de las apps recientes. Además, estas apps no se ejecutan en segundo plano como antes: toca ✕ para quitar una, o añade otra. «Original» lo deja todo como estaba.")
                    Spacer(Modifier.height(10.dp))
                    if (state.bgapps.isEmpty()) {
                        Text("Ninguna app restringida.", fontSize = 13.sp, color = NeuColors.Muted)
                    }
                    for (app in state.bgapps) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(app.pkg, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = NeuColors.Text)
                                Text(
                                    buildString {
                                        if (app.ops) append("sin ejecución en segundo plano")
                                        if (app.bucket) {
                                            if (isNotEmpty()) append(" · ")
                                            append("en espera «rare»")
                                        }
                                        if (app.doze) {
                                            if (isNotEmpty()) append(" · ")
                                            append("fuera de la lista blanca de Doze")
                                        }
                                        if (isEmpty()) append("sin restricciones")
                                        if (!app.installed) append(" · no instalada")
                                    },
                                    fontSize = 12.sp, color = NeuColors.Muted
                                )
                            }
                            Text(
                                "✕", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = NeuColors.Bad,
                                modifier = Modifier.clickable {
                                    vm.runCommand("Segundo plano") { CtlClient.bgappsDel(app.pkg) }
                                }.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = bgPkg,
                        onValueChange = { bgPkg = it },
                        label = { Text("Añadir app (nombre del paquete)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = NeuColors.CardTop,
                            unfocusedContainerColor = NeuColors.CardTop
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NeuButton("Añadir en espera «rare»", primary = true, enabled = bgPkg.isNotBlank()) {
                            val pkg = bgPkg.trim()
                            vm.runCommand("Segundo plano") { CtlClient.bgappsAdd(pkg) }
                            bgPkg = ""
                        }
                    }
                    if (state.autoRecent.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text("Apps recientes", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeuColors.Text)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (rec in state.autoRecent.take(8)) {
                                val already = state.bgapps.any { it.pkg == rec.pkg }
                                NeuChip(rec.pkg.substringAfterLast('.'), already) {
                                    if (!already) vm.runCommand("Segundo plano") { CtlClient.bgappsAdd(rec.pkg) }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(32.dp)) }
    }
}

@Composable
private fun WhoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NeuColors.Text, modifier = Modifier.weight(1f))
        Text(value, fontSize = 13.sp, color = NeuColors.Muted)
    }
}

fun profileShort(id: String): String =
    MaxGState.PROFILES.firstOrNull { it.first == id }?.second
        ?: if (id == "stock") "Original" else id.replaceFirstChar { it.uppercase() }
