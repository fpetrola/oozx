# Arrastrar un juego a un emulador: estado

Plan: `wiki/plans/arrastrar-un-juego-plan.md`

- **Current Phase**: Implementation
- **Plan Phases**: 4 of 5
- **Last Action**: 4c y 4d; ramas `juntos`, `plugins-juntos` y plugdesk `arrastrar` reúnen este plan y el de JSpeccy
- **Next Action**: 4c casetera, 4d grabaciones

## Tabla de estado

| Fase | Objetivo | Estado |
|---|---|---|
| 1 | Comprobar cuándo sirven los colores, qué ajustes pasan solos y qué hace cada ventana enganchada | ✅ En main (2026-12-26) |
| 2 | Tarjetas de la galería que se pueden arrastrar (plugdesk 0.1.9) | ✅ En main (2026-12-26) |
| 3 | El juego nuevo ocupa el lugar del anterior y recibe las ventanas enganchadas | ✅ En main (2026-12-26) |
| 4 | Zonas Snapshot, Cassette y Replay, marca de 256 colores y "Elegir otra versión…" | ✅ En main (2026-12-26) |
| 5 | Revisión y prueba en pantalla | ✅ En main (2026-12-26) |
| 6 | Aviso de cambios sin guardar en disco, microdrive o IDE: al cerrar o reemplazar un emulador, al salir de oozx y al sacar o cambiar un disco (aprobado 2026-12-26) | ✅ En main (2026-12-27) |
- Orden: iba después de `sin-jspeccy`; Fernando pidió avanzar en paralelo (2026-12-26). Se une después de `sin-jspeccy`.
- A mirar en pantalla (fase 5): la figura bajo el puntero, que al soltar no quede elegida la tarjeta, y que arrastrar desde la descripción no resalte el texto.
- 3a, a firmar al pasar a `main`: `EmulatorWindow.replaceWith`, `ResetsOnPlugging`, `EmulatorCore.handOverTo` y `wear`. El `.cerco/sealed` de esa rama no se lleva.
- 3a, a mejorar después: `SzxSession` guarda zoom, aspecto y turbo por su cuenta; debería usar lo mismo que `handOverTo`/`wear`. La ventana de Ajustes se cierra con la máquina vieja.
- Ramas al 2026-12-26: oozx `arrastrar-2` (sobre `sin-jspeccy-3`, copia `oozx-arrastrar`), plugins `plugins-arrastrar` (copia `oozx-plugins-arrastrar`), plugdesk `arrastrar`.
- 3b no pasa: tarjetas y discos puestos, procesador, ROMs elegidas a mano para esa máquina, y un equipo que solo entra en el modelo que el snapshot pide al cargarse.
- **Prueba en pantalla (2026-12-26):** anda enganchar, arrastrar y conservar mapa y Spec256. Errores: el punto de soltar quedaba corrido (Snapshot abría la cinta) y un emulador tapado por otra ventana recibía lo soltado.
- Aparte, ya pasaba en la versión instalada: el mapa sobre `Manic Miner - James Bond.sna` (128K) dice "colours: failed… the tags were not taken: is Spec256 on this machine?".
- El armado de prueba va en `~/.cache/arrastrar/copia` (el módulo `devices` existe en los dos repositorios); no sacarle al jar los plugins `desk-*`.
- Revisión del rediseño (2026-12-26): dos cargas a la vez sobre el mismo emulador dejaban uno de más; un archivo soltado en la barra se ignoraba; falta decidir qué pasa si hay un disco puesto; unas 130 líneas que sobran. En corrección.
- **Segunda prueba en pantalla (2026-12-26):** bien Snapshot, Cassette, Replay, otra versión, emulador tapado, soltar sobre el buscador, dos seguidos y cerrar mientras carga. Dos cosas en corrección: una cinta de 128K que reemplaza a otro emulador carga a velocidad normal (la velocidad copiada le gana a la carga rápida), y el menú de versiones repite nombres iguales. Falta volver a mirar el mapa y Spec256 enganchados.
- Discos: lo grabado en disco o microdrive vive en memoria hasta Guardar; cerrar con la X ya lo pierde hoy, y reemplazar también. Aviso propuesto a Fernando, sin respuesta.

- **En `main` (2026-12-26):** firma 0033, 3.908 tests sin fallas, visto en pantalla (cinta de 128K rápida, mapa y Spec256 enganchados, la sesión vuelve). `CostRegressionTest` es inestable desde antes: 12 bytes en una de diez tandas sin el arrastre.
- **Aviso de discos en `main` (2026-12-27):** firma 0034, 3.916 tests. Visto en pantalla con microdrive en los cuatro casos; IDE, MMC y disquetes solo con tests. Queda abierto: avisar antes de actualizar o sacar un plugin (pregunta hecha a Fernando); que DISCiPLE y Didaktik viajen en la sesión.
