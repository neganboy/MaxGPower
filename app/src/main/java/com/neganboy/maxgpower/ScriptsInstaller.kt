package com.neganboy.maxgpower

import android.content.Context
import java.io.File

/**
 * Instala los scripts de MaxG en el directorio del backend activo
 * (con root o Shizuku por root: /data/adb/maxg_power/bin; con Shizuku
 * por ADB: /data/local/tmp/maxg_power/bin). Es el mismo directorio de
 * configuración en cada caso, así la app hereda lo que ya había.
 */
object ScriptsInstaller {

    /** Directorio de configuración según el backend (ver PrivShell). */
    val CONF_DIR: String get() = PrivShell.confDir
    val BIN_DIR: String get() = PrivShell.binDir

    // v6: la v1.12 mete Shizuku (PrivShell) — sin este cambio la app
    // seguiría usando los scripts viejos de la v1.11.
    private const val MARKER = ".maxg-app-v10"

    /** Copia los scripts si falta el marcador de esta versión. Devuelve true si están listos. */
    fun ensureInstalled(context: Context): Boolean {
        val st = PrivShell.active() ?: return false
        val check = PrivShell.exec("[ -f $BIN_DIR/$MARKER ] && echo ok || echo no")
        if (check.out.trim() == "ok") return true
        return if (st.backend == PrivShell.Backend.SHIZUKU && st.uid != 0) {
            installShell(context)
        } else {
            installRoot(context)
        }
    }

    /**
     * Acceso total (root o Shizuku por root): assets -> directorio
     * privado de la app (sin privilegios) -> /data/adb/.../bin.
     * Los archivos se guardan como maxg_<nombre> y SE LES QUITA el
     * prefijo al copiar, para que queden lib.sh, ctl.sh, etc.
     */
    private fun installRoot(context: Context): Boolean {
        val filesDir = context.filesDir.absolutePath
        if (!stageAssets(context, File(filesDir))) return false
        val r = PrivShell.exec(
            "mkdir -p $BIN_DIR && " +
            "rm -f $BIN_DIR/maxg_*.sh && " +
            "for f in $filesDir/maxg_*.sh; do n=\${f##*/}; cp \"\$f\" \"$BIN_DIR/\${n#maxg_}\"; done && " +
            "chmod 0755 $BIN_DIR/*.sh && " +
            "touch $BIN_DIR/$MARKER && ls $BIN_DIR/ctl.sh $BIN_DIR/lib.sh $BIN_DIR/service.sh >/dev/null && echo ok"
        )
        return r.code == 0 && r.out.contains("ok")
    }

    /**
     * Shizuku por ADB (uid 2000): el shell no puede leer el directorio
     * privado de la app, así que los scripts se dejan en el directorio
     * externo propio (lo lee cualquiera) y el shell los copia a
     * /data/local/tmp, que sí puede escribir.
     */
    private fun installShell(context: Context): Boolean {
        val extDir = context.getExternalFilesDir(null) ?: return false
        if (!stageAssets(context, extDir)) return false
        val stage = extDir.absolutePath
        val r = PrivShell.exec(
            "mkdir -p $BIN_DIR && " +
            "rm -f $BIN_DIR/maxg_*.sh && " +
            "for f in $stage/maxg_*.sh; do n=\${f##*/}; cp \"\$f\" \"$BIN_DIR/\${n#maxg_}\"; done && " +
            "chmod 0755 $BIN_DIR/*.sh && " +
            "touch $BIN_DIR/$MARKER && ls $BIN_DIR/ctl.sh $BIN_DIR/lib.sh $BIN_DIR/service.sh >/dev/null && echo ok"
        )
        return r.code == 0 && r.out.contains("ok")
    }

    /** Copia los scripts .sh de maxg al directorio dado, como maxg_<nombre>. */
    private fun stageAssets(context: Context, targetDir: File): Boolean {
        val assetList = context.assets.list("maxg") ?: emptyArray()
        if (assetList.isEmpty()) return false
        for (name in assetList) {
            if (!name.endsWith(".sh") && name != "index.html") continue
            context.assets.open("maxg/$name").use { input ->
                File(targetDir, "maxg_$name").outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }
        return true
    }

    /** ¿Está instalado el módulo de KernelSU? (la app y el módulo no deben convivir) */
    fun moduleInstalled(): Boolean {
        if (PrivShell.active()?.fullAccess != true) return false
        val r = PrivShell.exec("[ -d /data/adb/modules/maxg_power ] && echo si || echo no")
        return r.out.trim() == "si"
    }

    /** Desactiva el módulo (reversible) para que la app tome el control. */
    fun disableModule(): Boolean {
        if (PrivShell.active()?.fullAccess != true) return false
        val r = PrivShell.exec("touch /data/adb/modules/maxg_power/disable && echo ok")
        return r.code == 0 && r.out.contains("ok")
    }

    /** ¿Ya está corriendo el supervisor (service.sh)? */
    fun supervisorRunning(): Boolean {
        val r = PrivShell.exec("pgrep -f 'maxg_power/bin/service.sh' >/dev/null && echo si || echo no")
        return r.out.trim() == "si"
    }
}
