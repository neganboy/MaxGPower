# MaxG Power

App con root o Shizuku para el **Poco F8 Pro (Snapdragon 8 Elite)** con los perfiles manuales de energía y rendimiento y el modo mando de baja latencia del módulo MaxG Power, ahora con interfaz nativa de Android.

> ⚠️ **Solo para el Poco F8 Pro (annibale). No es para ningún otro modelo**, aunque podría funcionar en otros teléfonos con el mismo chip, sin ninguna garantía.
>
> ⚠️ **Para ROMs AOSP.** Probado en AOSP con Android 16 (kernel 6.6.77). En otros modelos la app se instala, pero los perfiles **no se aplican**: la comprobación del dispositivo los bloquea.

- 12 perfiles: mínimo, ultra, profundo, ahorro, batería, eco, juego, medio, diario, rendfresco, alto y máximo
- Gobernador de CPU, control manual, GPU (modo, tope, piso), GameSir Ultra y pruebas del mando
- **Guardián térmico (v1.5–v1.13, ELIMINADO en v1.14):** 7 niveles finos con objetivo de temperatura editable por perfil (30-45 °C), sensores de batería, carcasa y chip, y piso de nivel con la pantalla apagada
- **Vigilante de topes (v1.5–v1.13, ELIMINADO en v1.14):** si la ROM u otra app sube un tope por encima del perfil, lo devuelve al instante
- **Apps en segundo plano (v1.5):** lista editable de apps restringidas (sin ejecución en segundo plano, en espera «rare» o fuera de Doze)
- **I/O, memoria y scheduler por perfil (v1.5):** lectura anticipada, peticiones y presión de caché según el perfil; se aplican al tocar el perfil, no al arrancar (v1.14)
- **Red TCP (v1.5):** mejor algoritmo disponible (bbr3/bbr2/bbrplus/bbr/…), sack y baja latencia, con interruptor propio
- Sonda de diagnóstico, detector de conflictos y modo seguro
- **Modo noche (v1.10):** sigue el modo oscuro del teléfono; en Configuración se puede fijar claro u oscuro a mano
- **Shizuku (v1.12):** funciona también con Shizuku además de root. Con Shizuku iniciado por root trabaja igual que con root; con Shizuku por ADB solo lectura y sonda. Modo de acceso Automático por defecto (root primero, si no Shizuku); el selector se quitó de Auto en v1.13 (la pestaña ahora se llama Configuración).
- **Auto recortada (v1.13):** en la pestaña Auto solo quedan modo noche, red y carga, y buscar mejoras (sonda). El modo inteligente se eliminó entero (perfiles por app, impulso de carga, mantenimiento nocturno y vigilante automático) porque calentaba el teléfono.
- **Nada automático (v1.14):** la app ya no aplica nada sola: ni perfil al arrancar, ni supervisor cada 45 s, ni guardián de calor, ni vigilante de topes, ni GPU, ni modo mando. La pestaña Auto pasó a llamarse Configuración. Todo se aplica solo cuando Alejandro lo toca. Al abrir la app por primera vez tras actualizar, se matan el supervisor y los vigilantes viejos que pudieran seguir vivos.
- **Latencia del mando fuera (v1.15):** se quitó la sección "Ajustes de latencia" (reposo de CPU QoS, pantalla al máximo y Wi-Fi de alto rendimiento) porque calentaba; Ultra ya no prende el modo mando ni el QoS 60 (quedan BT rápida, prioridad y sin escaneos); Deluxe eliminado (volvía a prender modo inteligente, modo mando y guardián); pad_status ya no revive el vigilante solo en cada lectura. La migración apaga todo lo que quedaba vivo (bloqueo QoS, Wi-Fi alto rendimiento, pantalla) y pone pad/auto en 0.
- **CPU manual y restablecer (v1.16):** en Perfiles, tarjeta «Velocidad máxima de CPU» con tope exacto para núcleos 0-5 y prime (40-100 %) y botón Aplicar, como el Manual % de la GPU; manda sobre el perfil hasta que se elige otro. Botones «Restablecer CPU de fábrica» (pestaña Perfiles) y «Restablecer GPU de fábrica» (pestaña GPU): cada uno devuelve solo lo suyo a como lo trae la ROM; «Original» sigue deshaciendo todo.
- Interfaz nativa (Jetpack Compose + Material 3). Nada de WebView.

## Requisitos

- **Poco F8 Pro (annibale)** con **ROM AOSP** (probado en Android 16)
- Root con **KernelSU Next** o **Shizuku** (arrancado con root para acceso total; por ADB solo lectura y sonda)
- Android 8 o superior

## Instalación

Descarga la APK desde [Releases](../../releases), instálala y otorga el permiso de root en KernelSU Next o el permiso en la app Shizuku. La app aplica tu perfil al encender el teléfono y mantiene un supervisor en segundo plano.

> La app reemplaza al módulo de KernelSU: no uses los dos a la vez, se pelean por los mismos ajustes. Al abrir la app por primera vez te ofrece desactivar el módulo.

## Compilar desde el código

Necesitas JDK 17, Android SDK 36 y Gradle 8.13:

```bash
bash ../build.sh debug     # APK de prueba
bash ../build.sh release   # APK firmada (necesita las claves en ~/.gradle/gradle.properties)
```

## Licencia

MIT — © 2026 neganboy
