package com.neganboy.maxgpower

import android.content.Context

/**
 * Acceso privilegiado de MaxG: root (su) o Shizuku. Todo MaxG pasa
 * por aquí desde la v1.12; RootShell y ShizukuShell son solo los dos
 * motores. Antes todo era RootShell directo.
 *
 * Modos (ajuste "priv_mode" en prefs "maxg"):
 * - AUTO: root primero (lo de siempre); si no hay root, Shizuku.
 * - ROOT: solo root, como la v1.11.
 * - SHIZUKU: solo Shizuku.
 *
 * Rutas: con acceso total (uid 0, root o Shizuku por root) todo vive
 * en /data/adb/maxg_power como siempre. Con Shizuku por ADB (uid 2000)
 * los scripts viven en /data/local/tmp/maxg_power y lib.sh lo sabe por
 * la variable MG_CONF (ya la respetaba: CONF=${MG_CONF:-/data/adb/...}).
 * En ese modo limitado solo lectura y sonda: los nodos de CPU/GPU son
 * de root y el perfil no se puede aplicar.
 */
object PrivShell {

    enum class Backend { ROOT, SHIZUKU }
    enum class Mode { AUTO, ROOT, SHIZUKU }

    /** Configuración de siempre (acceso total). */
    const val ROOT_CONF = "/data/adb/maxg_power"

    /** Configuración cuando Shizuku corre como shell (uid 2000). */
    const val SHELL_CONF = "/data/local/tmp/maxg_power"

    private const val PREFS = "maxg"
    private const val KEY_MODE = "priv_mode"

    data class Status(val backend: Backend?, val uid: Int) {
        /** ¿Hay algún acceso privilegiado? */
        val granted get() = backend != null

        /** ¿Acceso total (uid 0)? Con uid 2000 solo lectura y sonda. */
        val fullAccess get() = backend != null && uid == 0

        /** ¿Modo limitado (Shizuku por ADB)? */
        val limited get() = backend == Backend.SHIZUKU && uid != 0
    }

    fun mode(context: Context): Mode {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_MODE, Mode.AUTO.name) ?: Mode.AUTO.name
        return try {
            Mode.valueOf(raw)
        } catch (_: Exception) {
            Mode.AUTO
        }
    }

    fun setMode(context: Context, mode: Mode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_MODE, mode.name).apply()
    }

    /** Detecta el acceso disponible según el modo. No cambia nada, solo mira. */
    fun detect(context: Context): Status {
        val m = mode(context)
        if (m != Mode.SHIZUKU) {
            if (RootShell.hasRoot()) return Status(Backend.ROOT, 0)
            if (m == Mode.ROOT) return Status(null, -1)
        }
        if (ShizukuShell.isGranted()) {
            val uid = ShizukuShell.serverUid()
            return Status(Backend.SHIZUKU, uid)
        }
        return Status(null, -1)
    }

    /** Backend activo de esta ejecución (lo fija MainActivity tras detectar). */
    @Volatile
    private var active: Status? = null

    fun setActive(status: Status) {
        active = status
    }

    fun active(): Status? = active

    fun hasPrivileges(): Boolean = active()?.granted == true

    /** Directorio de configuración según el backend activo. */
    val confDir: String
        get() {
            val st = active
            return if (st != null && st.backend == Backend.SHIZUKU && st.uid != 0) SHELL_CONF else ROOT_CONF
        }

    val binDir: String get() = "$confDir/bin"

    /**
     * Prefijo para los comandos: con Shizuku por ADB hay que decirle a
     * lib.sh que la configuración vive en /data/local/tmp. Con acceso
     * total no hace falta (usa /data/adb como siempre).
     */
    fun envPrefix(): String {
        val st = active
        return if (st != null && st.backend == Backend.SHIZUKU && st.uid != 0) {
            "MG_CONF='$SHELL_CONF' "
        } else {
            ""
        }
    }

    /** Ejecuta un comando con tiempo límite por el backend activo. */
    fun exec(cmd: String, timeoutMs: Long = 45_000): RootShell.Result {
        val st = active ?: return RootShell.Result(-1, "", "sin acceso privilegiado")
        val full = envPrefix() + cmd
        return when (st.backend) {
            Backend.ROOT -> RootShell.exec(full, timeoutMs)
            Backend.SHIZUKU -> ShizukuShell.exec(full, timeoutMs)
            null -> RootShell.Result(-1, "", "sin acceso privilegiado")
        }
    }

    /** Inicia un comando sin tiempo límite (para service.sh, que vive siempre). */
    fun startLong(cmd: String): Process? {
        val st = active ?: return null
        val full = envPrefix() + cmd
        return when (st.backend) {
            Backend.ROOT -> RootShell.startLong(full)
            Backend.SHIZUKU -> ShizukuShell.startLong(full)
            null -> null
        }
    }

    /** Texto corto para la interfaz: "Root", "Shizuku · root", "Shizuku · shell (limitado)"... */
    fun describe(status: Status?): String {
        val backend = status?.backend ?: return "Sin acceso"
        return when (backend) {
            Backend.ROOT -> "Root"
            Backend.SHIZUKU -> if (status.uid == 0) "Shizuku · root" else "Shizuku · shell (limitado)"
        }
    }
}
