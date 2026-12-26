## Plan Complete: El juego

Un solo objeto, `TheGame`, va desde donde se elige un juego (archivo, zip, buscador, favorito, historial, grabación) hasta la máquina y los plugins. El juego sabe de dónde vino y encuentra, baja y guarda sus datos; cada plugin le pide los suyos por tipo, sin buscar archivos. oozx no conoce formatos de los plugins.

**Fases completas:** 10 de 10
1. ✅ El juego como objeto, con sus datos
2. ✅ Spec256 le pide sus colores al juego
3. ✅ Abrir y cargar pasan por el juego
4. ✅ Los reproductores y los roles reciben el juego
5. ✅ Grabaciones y catálogo usan el juego
6. ✅ Buscador, recientes y favoritos entregan juegos; se aprende la huella de lo que se baja
7. ✅ Otras cintas del juego; grabar y continuar una partida
8. ✅ El mapa guarda sus colores con el juego (la X, la Y y las salas pasaron al plan del mapa)
9. ✅ Se retira lo viejo y el soporte de los plugins 0.1.x
10. ✅ Colores de Spec256 desde un repositorio, bajados al elegirlos

**Neto de líneas de producción:** oozx +440 (977 en archivos nuevos, que reemplazan 537), plugins +1047. Es funcionalidad nueva: grabar y continuar, repositorio de colores, varias cintas, aprender huellas. Tests: +7596.

**Clases principales:** `TheGame`, `GameData`, `Shelf`, `Carrier`, `GameDataSource`, `KeepsGames`, `Download` (oozx); `RemoteRepository`, `RecordingTool`, `CarriedInARecording`, `FromTheGame` (plugins).

**Tests:** oozx 3883, 0 fallas; plugins, batería corta sin fallas (ver fase 9). Sin correr: los largos de mapa, trazas y Spec256.

**Todo está sin commitear.** En oozx, las fases quedaron mezcladas en los mismos archivos: separarlas por fase no es práctico. Propuesta: tres commits.

oozx:
```
chore: núcleo generado al día con el modelo
```
```
feature!: el juego como objeto, de punta a punta

- TheGame lleva origen, parte, máquina y los datos de cada plugin
- Buscador, favoritos, historial y archivos abren por un camino
- El escritorio y los roles de los plugins hablan solo de juegos
- Un dueño de lo que se baja y descomprime
- Deja de soportar los plugins 0.1.x
```
plugins (rama `rzx-el-juego`):
```
feature!: los plugins trabajan sobre el juego

- Spec256 pide sus colores al juego y los baja de un repositorio
- Grabar una partida y continuarla desde el final
- La casetera ofrece las otras cintas del juego
- El buscador aprende a reconocer lo que baja
- El mapa guarda sus colores con el juego
```

**Lo que queda para Fernando:**
- Commitear; llevar `rzx-el-juego` a la rama principal de los plugins, donde la sesión del mapa tiene cambios propios en `LiveMap`.
- Publicar 0.2.0 de oozx y plugins juntos (ahí cambian los números de versión).
- Hablar con el autor de `mvvproject/Spec256-Games`, que no tiene licencia, antes de publicar `tool-remote-data`.
- Decidir si un plugin 0.1.x de afuera avisa que es viejo en vez de fallar al usarlo.
- Confirmar el número de catálogo de Game Over 2 (0001958).

**Cada documento de fase dice qué quedó sin cubrir.**
- **Probado en el escritorio real con la versión final (2026-12-25):** soltar un .sna muestra la ficha y arranca el juego; los pokes salen en la ficha; la estrella guarda "Atic Atac".
