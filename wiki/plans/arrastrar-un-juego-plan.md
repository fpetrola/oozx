# Arrastrar un juego del Game Browser a un emulador abierto

Aprobado por Fernando el 2026-12-26. Empieza cuando terminen los tres arreglos en curso (búsqueda lenta, ventanas guardadas, ventana del mapa): toca los mismos archivos.

## Cómo se ve
- Al pasar una tarjeta sobre un emulador, su pantalla se cubre con una zona por forma de arrancar que el juego tenga: Snapshot, Cassette, Replay. Si hay una sola, ocupa todo.
- Cada zona dice qué archivo carga (el mejor de ese tipo); la del doble clic, resaltada.
- Franja "Elegir otra versión…" solo si hay más archivos: abre el menú ahí mismo.
- Los 256 colores no son una zona: son una marca en las zonas donde sirven. Conectado Spec256, se ponen solos; si no, la marca avisa y no lo conecta. Varios juegos de colores: se elige en la ventana de Spec256.
- Se lee qué sigue conectado: "Siguen conectados: Mapa, Spec256".
- Soltar en el escritorio vacío abre un emulador nuevo. Un archivo arrastrado desde el explorador hasta un emulador hace lo mismo que una tarjeta.

## Cómo funciona
- Sigue habiendo un solo camino a una máquina (`ZXSpectrumDesktopApp.load`): se arma una nueva, ocupa el lugar y el tamaño de la anterior y las ventanas enganchadas pasan a ella del mismo lado (`AttachedFrame.attachTo`).
- La anterior se cierra recién cuando la nueva cargó bien; si falla, queda la que estaba. La partida anterior se pierde.
- Arrastrar tarjetas es de `Shelves` (plugdesk 0.1.9, junto con el zoom guardado). El tipo de archivo lo dice quien ya lo sabe, sin listas de extensiones nuevas.

## A comprobar antes de programar
1. En qué casos sirven los colores de Spec256: otro snapshot del mismo juego, carga desde cinta, grabación. La marca sale solo donde funcionan.
2. Qué ajustes de la máquina anterior pasan solos (pantalla, turbo, equipos enchufados) y cuáles hay que pasar.
3. Qué hace cada ventana enganchada al cambiar de máquina (Mapa, casetera, RZX, depurador).

## Después de leer el código (fase 1, 2026-12-26; detalle en `arrastrar-un-juego-fase-1.md`)

Correcciones al diseño:
- Spec256 no se conecta por máquina: está en todas cuando el plugin está instalado, y lo que decide es su interruptor de colores, que ya es global.
- Los colores no se ponen nunca al cargar desde cinta: la zona Cassette no lleva marca.
- De un archivo de internet no se sabe si trae colores sin bajarlo.
- Un equipo enchufado después de cargar puede reiniciar la máquina: se enchufan antes de cargar el juego.
- La lista de colores de la tarjeta (`inColour`) es por juego y no por archivo: la marca se pregunta por archivo.

Elegido por Dodo mientras Fernando no está; todo se puede cambiar, a confirmar con él:
1. Marca 256 solo en el caso seguro: archivo de este disco, snapshot o grabación, que un plugin instalado reconoce. Con los colores apagados, en gris.
2. El modelo de máquina lo decide el juego nuevo, como hoy.
3. Un equipo con un disco o cartucho puesto: se pregunta antes de reemplazar.
4. La casetera con la cinta anterior se cierra con su máquina; si el juego nuevo viene en cinta, abre la suya en el mismo lugar.
5. Una grabación RZX en curso se corta y se guarda, y se avisa.
6. Una cinta que falla después de cerrar la máquina anterior: se acepta.
7. Lo que se arrastra es un objeto con los juegos de la tarjeta (un tipo público nuevo en el kit), no una lista de rutas.
8. "Elegir otra versión…" es un menú del emulador: el de la tarjeta siempre abre una máquina nueva.

Pasos: 2 tarjetas arrastrables · 3a ocupar el lugar (snapshots) · 3b ajustes y equipos antes de cargar · 4a la tarjeta entrega sus formas de arrancar · 4b zonas · 4c Cassette · 4d Replay · 5 revisión y pantalla.

A reproducir antes de 4d: abrir un .rzx con una máquina delante parece cerrar esa máquina (`RzxFrame.openRecording`), leído y no probado.
