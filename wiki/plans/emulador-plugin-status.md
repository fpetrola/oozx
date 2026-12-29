# El emulador como plugin: estado

Plan: `wiki/plans/emulador-plugin-plan.md`.

- **Current Phase**: Implementation
- **Plan Phases**: 6 de 7 hechas (0 a 5)
- **Last Action**: 0.2.0 de oozx publicada e instalada (2026-12-29)
- **Next Action**: publicar los plugins 0.2.0 (falta que JitPack recompile la etiqueta 0.2.0 de oozx); después, la fase 6 cuando Fernando lo diga

## Tabla de estado

| Fase | Objetivo | Estado |
|---|---|---|
| 0 | Ensayo en una copia: el emulador como plugin con un solo dispositivo | ✅ Hecho; velocidad repetida, sin diferencia (2026-12-28) |
| 1 | Un contrato entre el escritorio y el emulador, sin `Speccy` | ✅ Hecha, commiteada, vista en pantalla e instalada (2026-12-27) |
| 2 | Partir `core`: juegos, descargas y configuración van con el escritorio | ✅ Hecha, vista en pantalla y commiteada (2026-12-27); sin instalar |
| 3 | Partir `kit` y `app` | ✅ Hecha, firmada (0038), commiteada e instalada (2026-12-28) |
| 4 | Crystal: roles definidos en plugins y varias dependencias | ✅ Hecha, probada con oozx y publicada como crystal 0.1.8 (2026-12-27) |
| 5 | El emulador pasa a plugin, incluido en la descarga | ✅ Hecha, commiteada e instalada (2026-12-28), con los arreglos de lentitud, pausa y Load State |
| 6 | oozx arranca y sirve sin ningún emulador | ⬜ Planificada para otro día; incluye mudar el código del emulador a `oozx-plugins` |
