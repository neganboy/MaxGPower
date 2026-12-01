#!/system/bin/sh
# MaxG Power v1.14 — NADA automático.
# Este archivo ya no aplica nada: ni perfil al arrancar, ni supervisor
# cada 45 s, ni guardián de calor, ni vigilante de topes, ni GPU, ni
# modo mando, ni modo inteligente. Todo lo aplica Alejandro a mano
# desde la app, tocando. Se conserva solo para que el instalador
# reemplace la versión vieja en /data/adb/maxg_power/bin y nada
# de lo anterior pueda volver a arrancar desde ahí.
MODDIR=${0%/*}
. "$MODDIR/lib.sh" 2>/dev/null || exit 0
log "v1.14: supervisor eliminado, no se aplica nada automático"
exit 0
