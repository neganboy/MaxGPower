package com.neganboy.maxgpower

import android.content.Context
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

/**
 * Ejecuta comandos a través de Shizuku (moe.shizuku.privileged.api).
 * Es la alternativa a `su`: la app ya no depende solo de root.
 *
 * Cómo funciona: la app Shizuku corre un servidor con el que hablamos
 * por binder. Si ese servidor se arrancó con root, los comandos corren
 * como root (uid 0) y MaxG funciona igual que con `su`. Si se arrancó
 * por ADB, los comandos corren como shell (uid 2000): solo lectura y
 * sonda, porque los nodos de CPU/GPU son de root.
 *
 * La API 13.1.0 es la última con `newProcess` público: es justo el
 * camino que la propia Shizuku recomienda para migrar desde `su`
 * (en la 13.1.5 ya es privado y en la 14 se elimina; entonces tocará
 * migrar a `bindUserService`).
 */
object ShizukuShell {

    const val PACKAGE = "moe.shizuku.privileged.api"

    /** Código para pedir el permiso de Shizuku (llega por el listener). */
    const val REQUEST_CODE = 1001

    /** ¿Está instalada la app Shizuku? */
    fun isInstalled(context: Context): Boolean {
        return try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(PACKAGE, 0) != null
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    /** ¿Está vivo el servidor Shizuku? (false si no está instalado o no arrancó) */
    fun isBinderAlive(): Boolean {
        return try {
            Shizuku.pingBinder()
        } catch (_: Exception) {
            false
        }
    }

    /** ¿Nos dio permiso MaxG en la app Shizuku? */
    fun isGranted(): Boolean {
        return try {
            isBinderAlive() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Exception) {
            false
        }
    }

    /** Pide el permiso: la app Shizuku muestra su diálogo; el resultado llega por el listener. */
    fun requestPermission() {
        try {
            Shizuku.requestPermission(REQUEST_CODE)
        } catch (_: Exception) {
        }
    }

    /**
     * uid del servidor Shizuku: 0 = arrancado con root (acceso total),
     * 2000 = arrancado por ADB (limitado), -1 = sin conexión.
     */
    fun serverUid(): Int {
        return try {
            Shizuku.getUid()
        } catch (_: Exception) {
            -1
        }
    }

    /** Ejecuta un comando con tiempo límite. Misma forma que RootShell.exec. */
    @Suppress("DEPRECATION")
    fun exec(cmd: String, timeoutMs: Long = 45_000): RootShell.Result {
        return try {
            val proc = Shizuku.newProcess(arrayOf("sh", "-c", cmd), null, null)
            val outSb = StringBuilder()
            val errSb = StringBuilder()
            val outT = Thread { readInto(proc.inputStream, outSb) }.also { it.start() }
            val errT = Thread { readInto(proc.errorStream, errSb) }.also { it.start() }
            val finished = proc.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) {
                proc.destroy()
                outT.join(500); errT.join(500)
                return RootShell.Result(124, outSb.toString(), "tiempo de espera agotado")
            }
            outT.join(2000); errT.join(2000)
            RootShell.Result(proc.exitValue(), outSb.toString(), errSb.toString())
        } catch (e: Exception) {
            RootShell.Result(-1, "", e.message ?: "error al ejecutar por Shizuku")
        }
    }

    /** Inicia un comando sin tiempo límite (para service.sh, que vive siempre). */
    @Suppress("DEPRECATION")
    fun startLong(cmd: String): Process? {
        return try {
            Shizuku.newProcess(arrayOf("sh", "-c", cmd), null, null)
        } catch (_: Exception) {
            null
        }
    }

    private fun readInto(stream: java.io.InputStream, sb: StringBuilder) {
        try {
            BufferedReader(InputStreamReader(stream)).use { br ->
                val buf = CharArray(4096)
                var n: Int
                while (br.read(buf).also { n = it } >= 0) {
                    sb.append(buf, 0, n)
                }
            }
        } catch (_: Exception) {
        }
    }
}
