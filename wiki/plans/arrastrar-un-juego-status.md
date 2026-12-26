# Arrastrar un juego a un emulador: estado

Plan: `wiki/plans/arrastrar-un-juego-plan.md`

- **Current Phase**: Implementation
- **Plan Phases**: 3 of 5
- **Last Action**: tarjetas arrastrables (`Shelves.Of.carried`)
- **Next Action**: 3b, ajustes y equipos enchufados antes de cargar

## Tabla de estado

| Fase | Objetivo | Estado |
|---|---|---|
| 1 | Comprobar cuándo sirven los colores, qué ajustes pasan solos y qué hace cada ventana enganchada | ✅ Hecho leyendo el código; ocho elecciones a confirmar con Fernando |
| 2 | Tarjetas de la galería que se pueden arrastrar (plugdesk 0.1.9) | ✅ Aprobada, 88 tests; en la rama `arrastrar` de plugdesk; el arrastre real se ve en la fase 5 |
| 3 | El juego nuevo ocupa el lugar del anterior y recibe las ventanas enganchadas | 🔄 En curso (3a: lugar, tamaño y ventanas), en la copia `oozx-arrastrar` |
| 4 | Zonas Snapshot, Cassette y Replay, marca de 256 colores y "Elegir otra versión…" | ⬜ Pendiente |
| 5 | Revisión y prueba en pantalla | ⬜ Pendiente |
- Orden: iba después de `sin-jspeccy`; Fernando pidió avanzar en paralelo (2026-12-26). Se une después de `sin-jspeccy`.
- A mirar en pantalla (fase 5): la figura bajo el puntero, que al soltar no quede elegida la tarjeta, y que arrastrar desde la descripción no resalte el texto.
