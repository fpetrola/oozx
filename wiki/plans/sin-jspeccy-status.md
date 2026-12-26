# Sacar de oozx lo que viene de JSpeccy: estado

Plan: `wiki/plans/sin-jspeccy-plan.md`

- **Current Phase**: Implementation
- **Plan Phases**: 1 y 2 of 6
- **Last Action**: fase 2 escrita (Snapshots, escritorio, RZX, catálogo y AY usan los formatos nuevos)
- **Next Action**: revisión de la fase 2; después la 3 en la misma copia

## Tabla de estado

| Fase | Objetivo | Estado |
|---|---|---|
| 1 | Comprobar que los formatos nuevos no sean copia de JSpeccy ni de Fuse | ✅ Hecha: lo nuevo es propio, salvo `Nrv2e`, que sigue a UCL (GPL) paso por paso |
| 2 | Pasar a los formatos nuevos a quienes usan lo viejo | 🔄 En revisión: terminada en su copia, unas 300 líneas menos, tests en verde |
| 3 | Modelo de máquinas propio en lugar de `MachineTypes` | ⬜ Pendiente |
| 4 | La base de los juegos traducidos, fuera de oozx | ⬜ Pendiente |
| 5 | Mudar los tests y borrar lo viejo | ⬜ Pendiente |
| 6 | Avisos legales, revisión y prueba en pantalla | ⬜ Pendiente |

## Copias de trabajo

- `oozx-sin-jspeccy` (rama `sin-jspeccy`) y `oozx-plugins-sin-jspeccy` (rama `plugins-sin-jspeccy`). Cada una empieza con un commit "base provisoria" que lleva los arreglos sin commitear de la copia principal.
- Para unir: commitear antes los arreglos en la copia principal, y después `git rebase --onto <principal> <base provisoria>`, que descarta esa base.
- Repositorio de maven propio: `~/.cache/sin-jspeccy/repo`.
