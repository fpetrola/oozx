# Fase 5: el emulador pasa a ser un plugin (diseño)

**Estado: aprobado por Fernando (2026-12-28), con una sola 0.2.0 después de las fases 5 y 6.**

## Qué cambia

- La descarga (`app-…-all.jar`) deja de tener la máquina entre sus clases. La lleva como un plugin más, `oozx-emulator`,
  que se instala solo en el primer arranque, sin internet, igual que los otros 72.
- Los plugins de dispositivos pasan a depender de ese plugin. La dependencia se deduce al compilar: no se tocan sus `pom.xml`.
- A la vista no cambia nada.

## Qué va en cada lado

| Lado | Módulos |
|---|---|
| Aplicación | `app`, `ui`, `games`, plugdesk, crystal |
| Plugin | `emulator`, `core`, `generated-core`, `machines`, `device-ula`, `media-snapshot`, `host-input`, `host-sound`, `devices-kit`, `spectrum-machine` |

Medido sobre los jars instalados: la aplicación no nombra ninguna clase del plugin, y no hay accesos entre paquetes partidos que fallen.

## Cómo se hace

1. **Un módulo nuevo sin código, `machine/emulator-plugin`:** solo un `pom.xml` que junta los 10 módulos en un plugin. No puede ir
   en `spectrum-machine` porque ese es una biblioteca que usan los tests y otros proyectos.
2. **Marcar los 10 módulos** con el plugin al que pertenecen, para que se deduzca la dependencia. Con la marca de hoy (`Plugin-Id`)
   crystal toma a cada uno por un plugin entero y falla con "found twice" (`PluginBundler.java:84`). Propuesto: otra marca,
   `Plugin-Part-Of`, que solo lee la deducción (`Classpath.identify`). Son pocas líneas de crystal y sus tests: 0.1.9.
3. **La descarga excluye los 10 módulos;** `app` los sigue teniendo para correr. Es una lista de exclusiones en su `pom.xml`.
4. **Bibliotecas:** las que solo usa la máquina (fastutil, javaparser, commons) viajan en el plugin. guice, guava, jackson y plugdesk
   quedan en la aplicación, sin repetirse.
5. **Siete íconos** (disquete, cartucho, ROM y los de las ranuras) pasan de `devices-kit` a `ui`: se buscan del lado de la aplicación y, si no,
   los botones perderían el dibujo sin avisar. Con un test que lo note.
6. **Subir versiones en cadena:** crystal 0.1.9, plugdesk sobre ese crystal, oozx y los plugins. Se rearman los 72.

## Desde IntelliJ, igual que hoy

IntelliJ corre `app` con los 10 módulos entre sus clases, por el punto 3. El plugin instalado los lleva también, pero crystal usa la copia de la aplicación y
descarta la del plugin (`LibrariesPluginLoader`, `CrystalPluginManager.getExtensionClassNames`, 0.1.8). Un cambio en la máquina se ve sin
empaquetar. Leído en el código, sin probar: **es el paso 1 del trabajo**; si no anda, se para y se vuelve a diseñar.

## Pasos

| Paso | Qué | Se sigue si |
|---|---|---|
| 1 | En una copia: crystal con la marca, el módulo del plugin y las exclusiones | Los 72 declaran la dependencia, arranca sin ventana y anda también con el classpath de IntelliJ |
| 2 | Íconos, bibliotecas y tests | Tests en verde; ninguna biblioteca repetida |
| 3 | En pantalla: copia de la carpeta de Fernando y carpeta vacía | Vuelve la sesión; menús, arrastre, casetera, disco, salir y volver |
| 4 | Velocidad y arranque con el código de hoy | Diferencia menor que la dispersión, o se la muestro a Fernando |
| 5 | Mostrarle el resultado a Fernando antes de commitear y publicar | |

## Riesgos

- **Plugins de otras personas:** hay que recompilarlos. Las fases 1 a 3 ya los obligan.
- **Actualizar una carpeta existente:** los 72 y el emulador se reemplazan juntos. Se prueba en el paso 3.
- **Sin el plugin, oozx abre pero no tiene máquinas.** Avisar y ofrecer instalarlo es la fase 6. También quedan para la 6: reinstalar el emulador con oozx abierto
  choca con la configuración de las ROM (`Configuration.named`), un `Timer` sigue vivo (`MachinesOnTheDesk`) y el escritorio busca el emulador una sola vez.
- **Velocidad:** pendiente de la medición repetida.

## Aparte, encontrado de paso

fastutil pesa 16,4 MB de los 36 de la aplicación (sin contar los plugins) y se usa para una sola clase, en `Timetable`. Cambiarla por algo propio o de Java la achicaría
casi a la mitad; corre cada vez que se agenda o se cumple un evento de la máquina, así que hay que medirlo. No es parte de esta fase.

## A decidir por Fernando

**¿Publicar la 0.2.0 antes o después de esto?** Lo aprobado era antes. Las fases 1 a 3 ya entraron y ya rompen los plugins viejos; si la 5 va en otra versión, los rompe
dos veces. Propuesto: una sola 0.2.0 con las fases 5 y 6 incluidas.
