# Sacar de oozx lo que viene de JSpeccy: estado

Plan: `wiki/plans/sin-jspeccy-plan.md`

- **Current Phase**: Implementation
- **Plan Phases**: 6 of 6
- **Last Action**: sin módulo `spectrum` ni `z80core`; crédito a UCL en `NOTICE` y `Legal.md`
- **Next Action**: Fernando corre `install-hooks` 0.40.1; firmar, unir a `main`, instalar plugins con oozx cerrado y probar en pantalla

## Tabla de estado

| Fase | Objetivo | Estado |
|---|---|---|
| 1 | Comprobar que los formatos nuevos no sean copia de JSpeccy ni de Fuse | ✅ Hecha: lo nuevo es propio, salvo `Nrv2e`, que sigue a UCL (GPL) paso por paso |
| 2 | Pasar a los formatos nuevos a quienes usan lo viejo | ✅ Aprobada; en las ramas `sin-jspeccy-2` y `plugins-sin-jspeccy` |
| 3 | Modelo de máquinas propio en lugar de `MachineTypes` | ✅ Aprobada; en su rama, falta firmar y unir |
| 4 | La base de los juegos traducidos, fuera de oozx | ✅ Hecho en su rama: unas 2.600 líneas menos |
| 5 | Mudar los tests y borrar lo viejo | ✅ Hecho en su rama: unas 2.600 líneas menos |
| 6 | Avisos legales, revisión y prueba en pantalla | 🔄 En `main` y firmado (0032); instalando los plugins |

## Copias de trabajo

- `oozx-sin-jspeccy` (rama `sin-jspeccy`) y `oozx-plugins-sin-jspeccy` (rama `plugins-sin-jspeccy`). Cada una empieza con un commit "base provisoria" que lleva los arreglos sin commitear de la copia principal.
- Para unir: commitear antes los arreglos en la copia principal, y después `git rebase --onto <principal> <base provisoria>`, que descarta esa base.
- Repositorio de maven propio: `~/.cache/sin-jspeccy/repo`.
- Pendiente aparte, ya estaba: "Load State..." no hace nada (`SpeccyEmulatorCore` no tiene `loadState`).
- Para probar en la fase 6: abrir un `.z80` sin el plugin de snapshots; guardar sin él; una sesión 128K vieja sin `tool-mappings` vuelve sin el chip de sonido.
- La firma por cola trabaja en la copia principal: las propuestas de estas ramas se firman todas juntas al pasar el trabajo a `main`.
- Rama actual de oozx: `sin-jspeccy-3`, sobre `main` 2bc5602b0. Las anteriores (`sin-jspeccy`, `sin-jspeccy-2`) quedan hasta unir; su `.cerco` no se usa.
- Unir a `main` va de una vez con reinstalar los plugins en `~/.oozx`: el oozx nuevo no anda con los plugins de hoy. Hasta entonces `main` no se toca.
- Pendiente: `WhatTheDeskIsGivenTest` falla en la rama; se cree que por los plugins viejos incluidos en la app, sin comprobar.
- cerco 0.40.0 marca como nuevo un ciclo entre paquetes que en realidad se achicó: `Reconciler` busca la entrada vieja solo entre los archivos que siguen existiendo (`vacated` sale de `inScope`, no de `departed`), y `AY8912State.java` se borró. Arreglo en cerco, a decidir por Fernando (sería la 0.40.1).
- Al instalar hay que volver a mirar `WhatTheDeskIsGivenTest` y `TheDeskKeepsTheChosenGameTest`: fallan en la rama, sin causa probada.
- **Prueba en pantalla (2026-12-26): bien.** Vuelve una sesión de 128K; Save State en `.z80`, `.szx` y `.sna`; se reabren `.z80` y `.szx`; sin el plugin de snapshots, abrir un `.z80` avisa y las máquinas guardadas se conservan (4 de 4).
- Pendiente chico, ya estaba en `main`: sin ese plugin salen dos carteles por cada máquina guardada, y uno dice que quedó una máquina en BASIC cuando no quedó ninguna (`OOSpectrumLauncher.nothingHereOpensThat` + `Desk.tellItDidNotComeBack`). Tiene que ser uno solo para todas. Se hace después del rediseño del arrastre, que toca el mismo archivo.
