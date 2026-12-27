# Fase 6: aviso de cambios sin guardar en los discos

Aprobado por Fernando (2026-12-26): al cerrar un emulador y al reemplazarlo. Relevado leyendo el código, sin correrlo.

- **Un rol chico en `core/peripherals`** (`HoldsUnsaved`: qué medios cambiaron), que contestan solo tres dueños: `DiskInterface` (Beta, +D, DISCiPLE, Opus, Didaktik), `IdeInterface` (IDE y MMC) e `Interface1Peripheral` (microdrive). Los tres ya saben si algo cambió.
- **Una sola pregunta en el escritorio**, con los nombres: descartar o cancelar. Desde la X de la ventana y al principio de `replaceWith`.
- Un disco vacío nace "cambiado": no tiene que avisar si nadie escribió en él.
- Estimado: 70 a 90 líneas.

## Otras pérdidas encontradas, fuera de lo aprobado

- Al salir con Quit, disquetes y microdrive viajan en la sesión; **los sectores cambiados de IDE/MMC se pierden**, y DISCiPLE y Didaktik no parecen guardarse.
- Sacar un disco, o poner otro encima, pierde los cambios sin preguntar.
- IDE/MMC "guardar" en otro archivo: la máquina sigue leyendo el archivo viejo, sin los cambios (`IdeChannel.java:151`, `MmcCard.java:101`).

## Ampliado por Fernando (2026-12-26)

También avisa: (a) al salir de oozx con un IDE o MMC modificado, y (b) al sacar un disco o poner otro encima. Preguntar al salir necesita que la ventana principal (plugdesk) deje cancelar el cierre; no puede hacerse en el cierre forzado, que tiene 5 segundos. Junto con esto se corrige "guardar en otro archivo" de IDE/MMC.
