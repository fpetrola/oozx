# Fase 6: oozx sin emulador (plan)

**Estado: pedido por Fernando el 2026-12-28 para otro día. No empezar sin que él lo diga.** Va antes de publicar la 0.2.0.

## Parte A: oozx arranca y sirve sin ningún emulador

- Sin el plugin `oozx-emulator`: abre, busca juegos y muestra la configuración. Al querer jugar dice que falta un emulador y ofrece instalarlo.
- Las máquinas guardadas esperan: no se pierden al salir sin el plugin, y vuelven al ponerlo.
- Instalarlo o quitarlo con oozx abierto. Lo que hoy lo impide:
  - el escritorio busca el rol `Emulator` una sola vez, al arrancar (`OOSpectrumLauncher`);
  - `Configuration.named` (plugdesk) no olvida la sección `roms` y choca al reinstalar;
  - el `Timer` y el `TransferHandler` de `MachinesOnTheDesk` quedan vivos.
- File/Open sin emulador hoy no hace nada ni avisa.
- La descarga armada sin el emulador adentro no avisa: que falle al compilar.

## Parte B: el código del emulador sale de este repositorio

Los módulos pasan a `oozx-plugins`, donde ya viven los dispositivos. En `oozx` quedan `app`, `ui` y `games`.

| Se muda | Archivos (código / tests) |
|---|---|
| `emulator` | 228 / 57 |
| `machine/core` | 103 / 34 |
| `machine/generated` | 11 / 10 |
| `machine/machines` (con `ula`) | 7 / 19 |
| `machine/media/snapshot`, `host/input`, `host/sound` | 25 / 6 |
| `machine/devices/kit` | 17 / 3 |
| `machine/spectrum`, `machine/emulator-plugin` | 17 / 3 |
| `machine/bridge` (compara contra Fuse) | 31 / 37 |

Lo que hay que resolver:

1. **Dependencia en círculo.** El emulador usa `ui` y `games`, así que `oozx` se compila primero y `app` ya no puede nombrar `spectrum-machine`, ni siquiera para correr.
   Los tests de `app` que usan una máquina (9 de 14 clases nombran alguna) se mudan con ella o pasan a usar un emulador de mentira.
2. **IntelliJ.** Hoy se corre `app`, que tiene la máquina entre sus clases. Después se corre desde un módulo de `oozx-plugins` que tenga `app` y la máquina. Los dos
   proyectos abiertos juntos.
3. **Quién más los usa como bibliotecas.** `oozx-translator` (`emulator`, `device-ula`, `host-sound`) y `oozx-lift`. En JitPack el nombre incluye el repositorio:
   hay que ver qué coordenadas usan y cambiarlas.
4. **cerco.** `oozx-plugins` no lo tiene. Hay que decidir si el emulador sigue vigilado ahí, con su historial, o si deja de estarlo.
5. **Historia de git.** Mudar con historia (`git subtree` o `filter-repo`), para no perder quién cambió qué.
6. **Las otras sesiones.** La del mapa y la de Spec256 tocan `machine/generated` y `core`: hacerlo cuando no tengan ramas abiertas ahí, y avisarles antes.
7. **Publicación.** `release.yml` compila `oozx`, después los plugins y arma la descarga al final. El orden sigue sirviendo.

Pasos: (1) sacar la máquina de los tests de `app`, todavía en este repositorio; (2) ensayo de la mudanza en copias, con compilación desde cero e IntelliJ;
(3) unir ramas abiertas; (4) mudar y avisar.

## A decidir por Fernando cuando se empiece

- **¿`oozx-plugins` o un repositorio propio?** Propuesto: `oozx-plugins`.
- **¿cerco sigue vigilando el emulador?** Propuesto: sí.
