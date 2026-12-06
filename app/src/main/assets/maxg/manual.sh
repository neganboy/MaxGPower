#!/system/bin/sh
# MaxG Power - Control manual ON/OFF.
# ON : mandan los valores de la pestaña Manual (perfil propio u_manual) y se IGNORAN los demás controles de CPU y GPU:
#      perfiles, perfiles automáticos (modo inteligente), modos/piso/«quitar freno» de la GPU y gobernador.
#      (El control de calor sigue protegiendo: puede bajar los topes si el teléfono se calienta. «Original» siempre deshace todo.)
# OFF: el ajuste manual se ignora y vuelven a mandar los demás controles, con lo que tenían antes de encenderlo.
MANSAVED=$CONF/manual.saved
manual_on_p() { cfg_v manual_on 0; [ "$CV" = 1 ]; }
manual_has() { [ -f "$CUS/u_manual" ] && custom_load u_manual; }
manual_block() {   # 0 si este control debe ignorarse porque el manual está ON (deja el motivo en K_ERR)
  manual_on_p || return 1
  K_ERR="El control manual está ON: este control se ignora hasta que lo apagues (pestaña Manual)"
  return 0
}
manual_apply() {   # pone u_manual como lo que manda
  pol_warm; prof_def u_manual || { K_ERR="el ajuste manual guardado no es válido"; return 1; }
  prof_set u_manual || { [ -n "$K_ERR" ] || K_ERR="algunos ajustes no se aceptaron (mira el registro)"; return 1; }
  extras_apply; return 0
}
manual_enable() {
  K_ERR=""; _w=$(is_target) || { K_ERR=$_w; return 1; }
  manual_has || { K_ERR="Primero ajusta los controles y pulsa «Aplicar ahora»"; return 1; }
  if ! manual_on_p; then
    # lo que usan los otros controles de la GPU se guarda para devolverlo al apagar (el perfil propio los pisa)
    { echo "gpu_mode=$(cfg_get gpu_mode auto)"; echo "gm_max=$(cfg_get gm_max 100)"; echo "gpu_floor=$(cfg_get gpu_floor 0)"; echo "gpu_free=$(cfg_get gpu_free 0)"; } > "$MANSAVED"
    cfg_set manual_on 1
  fi
  lock_take; manual_apply; _mr=$?; lock_free
  if [ "$_mr" -eq 0 ]; then log "control manual: ON"; else log "control manual: ON con fallos ($K_ERR)"; fi
  return "$_mr"
}
manual_disable() {
  K_ERR=""
  manual_on_p || return 0
  cfg_set manual_on 0
  if [ -r "$MANSAVED" ]; then
    while IFS='=' read -r md_k md_v; do case "$md_k" in gpu_mode|gm_max|gpu_floor|gpu_free) cfg_set "$md_k" "$md_v" ;; esac; done < "$MANSAVED"
    rm -f "$MANSAVED"
  fi
  lock_take
  md_p=$(cfg_get profile stock)
  if [ "$md_p" = stock ] || ! prof_def "$md_p" >/dev/null 2>&1; then knobs_restore; hz_restore
  else pol_warm; prof_set "$md_p" >/dev/null 2>&1; extras_apply; fi
  heat_reapply >/dev/null 2>&1
  gpu_mode_apply
  if [ "$(cfg_get gpu_floor 0)" != 0 ] || [ "$(cfg_get gpu_free 0)" != 0 ]; then gpud_start >/dev/null 2>&1; else gpud_alive && gpud_stop; fi
  lock_free
  log "control manual: OFF (vuelve el perfil $md_p)"
  return 0
}
manual_set() {   # perf prime gpu hl cpl swap [gfloor gfree] -> guarda el ajuste (y lo aplica si el manual está ON)
  K_ERR=""
  custom_save u_manual Manual "$@" || return 1
  if manual_on_p; then lock_take; manual_apply; _mr=$?; lock_free; return "$_mr"; fi
  return 0
}
manual_try() {   # guarda, enciende y aplica (lo que hacía «Aplicar ahora»)
  K_ERR=""
  custom_save u_manual Manual "$@" || return 1
  manual_enable
}
manual_status() {   # MANUAL|activo|existe|perf|prime|gpu|hl|cpl|swap|gfloor|gfree
  if manual_on_p; then ms_o=1; else ms_o=0; fi
  if [ -f "$CUS/u_manual" ]; then
    echo "MANUAL|$ms_o|1|$(custom_get u_manual perf)|$(custom_get u_manual prime)|$(custom_get u_manual gpu)|$(custom_get u_manual hl)|$(custom_get u_manual cpl)|$(custom_get u_manual swap)|$(custom_get u_manual gfloor)|$(custom_get u_manual gfree)"
  else echo "MANUAL|$ms_o|0|||||||"; fi
}

# ---- CPU manual por tope (como el «Manual %» de la GPU) y restablecer de fábrica ----
# cpu_manual solo mueve los topes de la CPU (núcleos 0-5 y prime); no toca la GPU ni el resto del perfil.
cpu_manual() {   # perf prime (% del máximo, 40-100)
  K_ERR=""; manual_block && return 1
  isnum "$1" && [ "$1" -ge 40 ] && [ "$1" -le 100 ] || { K_ERR="núcleos 0-5: entre 40 y 100 %"; return 1; }
  isnum "$2" && [ "$2" -ge 40 ] && [ "$2" -le 100 ] || { K_ERR="prime: entre 40 y 100 %"; return 1; }
  _w=$(is_target) || { K_ERR=$_w; return 1; }
  cm_a=$1; cm_b=$2; cm_fail=0; cm_first=""
  lock_take; pol_warm
  for cm_p in $POLC; do
    [ -n "$cm_first" ] || cm_first=$cm_p
    fq_get "$cm_p"; [ -n "$FLIST" ] || continue
    if [ "$cm_p" = "$cm_first" ]; then cm_t=$cm_a; else cm_t=$cm_b; fi
    fitl "$FLIST" "$cm_t" 40; set_knob "cpu_max_$cm_p" "$FR" || cm_fail=$((cm_fail+1))
  done
  if [ "$cm_fail" -eq 0 ]; then cfg_set cpu_mode manual; cfg_set cm_perf "$cm_a"; cfg_set cm_prime "$cm_b"; log "CPU manual: núcleos 0-5 $cm_a %, prime $cm_b %"; fi
  lock_free
  [ "$cm_fail" -eq 0 ] || { [ -n "$K_ERR" ] || K_ERR="algunos topes no se aceptaron (mira el registro)"; return 1; }
  return 0
}
grp_restore() {   # cpu|gpu -> devuelve a su valor original los ajustes de ese grupo y los olvida
  gr_g=$1
  gr_in() { case "$gr_g:$1" in cpu:gov_*|cpu:cpu_max_*|cpu:cpu_min_*|cpu:walt_*|cpu:sched_*|gpu:gpu_max|gpu:gpu_min) return 0 ;; esac; return 1; }
  if [ -s "$ORIG" ]; then
    for gr_pass in gv mx mn ot mx; do   # gobernador -> máximos (suben) -> mínimos -> resto -> máximos otra vez por si se cruzaron
      while IFS="$TAB" read -r gr_n gr_v; do
        gr_in "$gr_n" || continue
        case "$gr_pass:$gr_n" in gv:gov_*|mx:cpu_max_*|mx:gpu_max|mn:cpu_min_*|mn:gpu_min|ot:walt_*|ot:sched_*) ;; *) continue ;; esac
        knob_path_v "$gr_n"; [ -n "$KP" ] && [ -e "$KP" ] && knob_put "$gr_n" "$gr_v"
      done < "$ORIG"
    done
  fi
  for gr_f in "$ORIG" "$DES"; do   # se olvidan lo guardado y lo deseado de ese grupo
    [ -r "$gr_f" ] || continue
    : > "$gr_f.t"
    while IFS="$TAB" read -r gr_n gr_v; do
      [ -n "$gr_n" ] || continue
      gr_in "$gr_n" && continue
      printf '%s\t%s\n' "$gr_n" "$gr_v" >> "$gr_f.t"
    done < "$gr_f"
    mv -f "$gr_f.t" "$gr_f"
  done
  return 0
}
cpu_factory() {   # CPU de fábrica: gobernador, topes y ajustes de CPU como los dejó la ROM (no toca la GPU)
  K_ERR=""; manual_on_p && manual_disable   # el control manual manda sobre la CPU y la GPU: se apaga primero (sin candado, él mismo lo toma)
  lock_take
  grp_restore cpu
  cfg_set cpu_mode auto; cfg_set gov none; cfg_set profile stock
  lock_free
  log "CPU: restablecida de fábrica"
  return 0
}
gpu_factory() {   # GPU de fábrica: modo, tope, piso, quitar freno y ámbito como los dejó la ROM (no toca la CPU)
  K_ERR=""; manual_on_p && manual_disable
  lock_take
  gpu_off
  cfg_set gpu_mode auto; cfg_set gm_max 100; cfg_set gpu_scope always
  grp_restore gpu
  lock_free
  log "GPU: restablecida de fábrica"
  return 0
}
