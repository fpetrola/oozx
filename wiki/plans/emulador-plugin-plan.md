# El emulador como plugin

**Estado: aprobado por Fernando (2026-12-27), con las tres propuestas.**

Idea de Fernando: el núcleo no trae ningún emulador; todo se arma con plugins, y el emulador es uno más.

## Qué tiene que quedar

- **oozx solo** es el escritorio: ventanas, buscador, catálogo, juegos, descargas, configuración y plugins. Abre y anda sin
  ningún emulador; al querer jugar dice que falta uno y ofrece instalarlo.
- **El emulador** es un plugin que viene incluido en la descarga: quien baja oozx juega igual que hoy.
- **Los dispositivos y máquinas** (128K, casetera, Spec256...) dependen de ese plugin, no de oozx.

## Lo medido

| Módulo | Líneas | Qué es |
|---|---|---|
| `emulator` | 16.869 | El Z80. Ya está aparte |
| `machine/core` | 10.926 | Unas 7.700 son la máquina; el resto, juegos, descargas y configuración |
| `machine/generated` | 30.361 | El procesador rápido generado |
| `machines`, `ula`, `media/snapshot`, `host/*` | 2.773 | Máquina |
| `machine/devices/kit` | 2.063 | Mezcla: 10 de 23 archivos usan la máquina |
| `machine/app` | 3.292 | 8 de 14 clases usan la máquina |
| `machine/ui` | 3.701 | Nada de la máquina |

- Los juegos (`games`), las descargas y la configuración no necesitan la máquina. El corte dentro de `core` es limpio.
- Los contratos del escritorio nombran la máquina en cuatro métodos: `Desk.show(Speccy)`, `EmulatorWindow.machine()`,
  `Session.loses(Speccy)`, `Equipment.usedBy(Speccy)`. Es el nudo del plan, y es chico.
- Por la ventana llegan a la máquina una docena de clases de plugins; varias solo buscan `.control` (pausa, archivo, opciones).
- 48 de los 49 dispositivos dependen de la máquina. No la necesitan `curvature`, `help`, `looks`, `controls`, `games`,
  `remote-data`, `coloured-boxes`, `zxinfo` ni `view` (salvo `.control`).
- Hoy, para saber qué modelos existen, el escritorio construye una máquina entera. Sin emulador, falla al arrancar.

## Lo que el sistema de plugins ya da, y lo que le falta

- Ya da: un plugin ve las clases de otro del que depende, y esa dependencia se deduce sola al compilar. Los que vienen
  incluidos se instalan sin internet en el primer arranque. Si falta la dependencia, se rechaza solo lo que depende de ella.
- Le falta (en crystal):
  1. Los roles, es decir, las interfaces que un plugin puede cumplir, se buscan solo en la aplicación. `Extension` y
     otros pasarían a estar en el plugin del emulador, y no los vería.
  2. Un plugin comparte objetos con el que depende solo si depende de uno. Al sumar el emulador, `beta128` (que depende
     del disco) o `divide` (de IDE) pasarían a tener dos.
  3. Los módulos del mismo grupo se dan por incluidos en la aplicación: hay que decirle cuáles lleva el plugin.

## Fases

Las fases 1 a 4 no cambian nada a la vista, y dejan oozx mejor aunque se parara ahí.

| Fase | Qué se hace | Cómo se sabe que está |
|---|---|---|
| 0 | **Ensayo en una copia:** el emulador como plugin con un solo dispositivo (la casetera). Descartable | Se abre un juego de cinta; se mide el arranque y la velocidad, y se listan los accesos entre paquetes partidos que fallen |
| 1 | **Un contrato entre el escritorio y el emulador.** `EmulatorCore` se achica a lo que se usa (hoy unos 36 métodos, 14 sin quien los llame) y reemplaza a `Speccy` en los cuatro métodos. Un rol dice qué modelos y procesadores hay y arma uno nuevo; sin nadie que lo cumpla, la lista está vacía | Los contratos no importan nada de la máquina; pasan los tests |
| 2 | **Partir `core`:** juegos, descargas y configuración van a un módulo del escritorio. Los paquetes conservan el nombre, así que los `import` no cambian | El módulo nuevo compila sin `emulator` |
| 3 | **Partir `kit` y `app`:** los marcos de dispositivos, `SpeccyEmulatorCore`, el teclado y el bucle que hoy está en el lanzador van con el emulador | `app` compila sin la máquina |
| 4 | **Arreglar crystal** (los tres puntos), con sus tests, y publicarlo | Un plugin define un rol y otro lo cumple |
| 5 | **El emulador pasa a plugin,** incluido en la descarga. Se rearman los 72 | Se ve igual que hoy, con una copia de la carpeta de Fernando y con una instalación nueva |
| 6 | **oozx sin emulador:** arranca, busca juegos y muestra la configuración; al jugar ofrece instalarlo; las máquinas guardadas esperan | Probado en pantalla sin el plugin y volviéndolo a poner |

Orden: 0 decide si se sigue y qué hace falta en la 4. Después 1 → 2 → 3, y la 4 puede ir en paralelo. 5 y 6 al final.

## Riesgos

- **Velocidad.** Las clases cargadas por un plugin no deberían andar más lento, pero se mide en la fase 0 y otra vez en la 5.
- **Paquetes partidos.** Una clase que usa algo sin `public` de otra del mismo paquete falla si quedan en plugins distintos.
  Falla recién al usarla, así que se busca en el código compilado, no a mano.
- **Plugins ya instalados.** Los viejos no declaran que dependen del emulador y no van a cargar. Los incluidos se
  reemplazan solos solo si la versión sube: esta vez hay que subirla.
- **Consumidores de afuera.** `oozx-translator` y `zx-lift` usan estos módulos como librerías. Siguen publicándose con el
  mismo nombre; el plugin solo los empaqueta.
- **La rama del mapa** toca `generated` y `rzx`: conviene unirla antes de la fase 2.

## Fuera de este plan

- Un segundo emulador. `machine/bridge` ya habla con Fuse y sería el candidato natural para comprobar que el contrato sirve.
- Partir el emulador en más plugins (procesador, 48K, sonido).

## Decisiones de Fernando (aprobadas las tres propuestas, 2026-12-27)

1. **¿Un plugin o varios?** Propuesto: uno solo, con Z80, 48K, ULA y procesador rápido.
2. **¿Antes o después de publicar la 0.2.0?** Propuesto: publicar la 0.2.0 con lo que ya está y hacer esto para la 0.3.0. En contra:
   los plugins de otras personas se rompen dos veces.
3. **¿Unir la rama del mapa antes de la fase 2?** Propuesto: sí.
