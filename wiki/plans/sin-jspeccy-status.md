# Sacar de oozx lo que viene de JSpeccy: estado

Plan: `wiki/plans/sin-jspeccy-plan.md`

- **Current Phase**: Implementation
- **Plan Phases**: 1 y 2 of 6
- **Last Action**: `SnapshotModel` y `FormatFailure` reemplazan a `MachineTypes` y `SnapshotException`
- **Next Action**: fase 3 (modelo de máquina propio), después 4 y 5

## Tabla de estado

| Fase | Objetivo | Estado |
|---|---|---|
| 1 | Comprobar que los formatos nuevos no sean copia de JSpeccy ni de Fuse | ✅ Hecha: lo nuevo es propio, salvo `Nrv2e`, que sigue a UCL (GPL) paso por paso |
| 2 | Pasar a los formatos nuevos a quienes usan lo viejo | ✅ Aprobada; en las ramas `sin-jspeccy-2` y `plugins-sin-jspeccy` |
| 3 | Modelo de máquinas propio en lugar de `MachineTypes` | ⚠️ Tests en verde; corrigiendo 12 avisos de cerco (un ciclo entre paquetes y miembros públicos de más) |
| 4 | La base de los juegos traducidos, fuera de oozx | ⬜ Pendiente |
| 5 | Mudar los tests y borrar lo viejo | ⬜ Pendiente |
| 6 | Avisos legales, revisión y prueba en pantalla | ⬜ Pendiente |

## Copias de trabajo

- `oozx-sin-jspeccy` (rama `sin-jspeccy`) y `oozx-plugins-sin-jspeccy` (rama `plugins-sin-jspeccy`). Cada una empieza con un commit "base provisoria" que lleva los arreglos sin commitear de la copia principal.
- Para unir: commitear antes los arreglos en la copia principal, y después `git rebase --onto <principal> <base provisoria>`, que descarta esa base.
- Repositorio de maven propio: `~/.cache/sin-jspeccy/repo`.
- Pendiente aparte, ya estaba: "Load State..." no hace nada (`SpeccyEmulatorCore` no tiene `loadState`).
- Para probar en la fase 6: abrir un `.z80` sin el plugin de snapshots; guardar sin él; una sesión 128K vieja sin `tool-mappings` vuelve sin el chip de sonido.
- La firma por cola trabaja en la copia principal: las propuestas de estas ramas se firman todas juntas al pasar el trabajo a `main`.
