# Cargando un juego: que se vea lindo

- **Current Phase**: Complete
- **Plan Phases**: 3 de 3
- **Last Action**: commiteada en `main` (2026-12-28)
- **Next Action**: ninguna

## Tabla de estado

| Fase | Objetivo | Estado |
|---|---|---|
| 1 | La tarjeta: imagen del juego, título, qué está haciendo y franjas que se mueven | ✅ Hecha; muestras enviadas a Fernando |
| 2 | Ponerla donde va a aparecer la máquina, en lugar de la ventanita | ✅ Commiteada en `main` |
| 3 | Probarla en pantalla | ✅ Vista en pantalla: doble clic y arrastre sobre un emulador |

## Diseño

- No es una ventana aparte: se ve dentro del escritorio, en el lugar donde va a quedar el emulador, o encima del que se reemplaza.
- Imagen del juego tomada del catálogo, sin demorar la carga: si llega tarde entra después, y si no hay se ven franjas como las del borde al cargar un casete.
- Avance real cuando se sabe el tamaño; si no, las franjas se mueven y el texto dice la etapa.
- Una carga muy corta no muestra nada, para que no parpadee.
