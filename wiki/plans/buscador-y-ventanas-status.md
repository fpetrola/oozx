# Arreglos del buscador y las ventanas: estado

- **Current Phase**: Complete
- **Plan Phases**: 3 en paralelo, de 5
- **Last Action**: botón "Olvidarla" en `main`, jar rearmado
- **Next Action**: publicar plugdesk 0.1.9 y la 0.2.0 cuando Fernando lo diga

## Tabla de estado

| Fase | Objetivo | Estado |
|---|---|---|
| 1 | Búsqueda rápida: nuestro servicio primero y comprimido; los juegos del disco se ven enseguida | ✅ Corregida (85 tests de plugdesk y 61 del buscador); se ve en pantalla en la fila 4 |
| 2 | Buscador y dispositivos vuelven con su tamaño, zoom y divisiones, y no vuelven cerrados | ✅ Aprobada (cerco en verde, 125 tests); falta verla en el escritorio en la fila 4 |
| 3 | Ventana del mapa: a la derecha del emulador, más grande, datos alineados y con desplazamiento | ✅ Aprobada y unida a la copia principal; falta verla en el escritorio en la fila 4 |
| 4 | Revisión y prueba de los tres juntos | ✅ Probado con un escritorio, 72 plugins y copia de su configuración |
| 5 | Instalar en `~/.oozx`; publicar plugdesk 0.1.9 si Fernando lo aprueba | ✅ Instalado en `~/.oozx` y plugdesk 0.1.9 en `~/.m2`; copia en `~/.oozx-antes-de-los-arreglos` |
| 6 | Botón "Olvidarla" en el aviso de una máquina guardada que no puede volver (aprobado por Fernando, 2026-12-26) | ✅ Hecho, firmado (0031), cerco en verde y visto en pantalla; commiteado |

## Notas
- La búsqueda lenta viene de que zxinfo.dk retiró su `/v3` (contesta 404), no del plan "El juego".
- Copias de trabajo: `oozx-plugins-rzx` (1), `oozx-plugins-ventanas`, `plugdesk` y `oozx` (2), `oozx-plugins-mapa-ventana` (3).
- Después: pasar zxinfo.dk a su `/v5`.
- **Fernando (2026-12-26, se va a dormir): "seguí sola".** Alcanza a: revisar, corregir, firmar propuestas de superficie por la cola, instalar en su `~/.oozx` con copia previa y oozx cerrado, y empezar "arrastrar un juego". No alcanza a: commits, subir, publicar plugdesk 0.1.9, ni excepciones de cerco. Eso queda para cuando vuelva.
- Páginas de a 60 en vez de 150 (la galería dibuja 60): en curso en el buscador.
- Propuesto a Fernando (2026-12-26), sin respuesta: en el servicio de Cloudflare, ficha liviana en la búsqueda, índice por votos y título, y total real de resultados.
- cerco migrado a la 0.40.0 (2026-12-26; etiqueta publicada, JitPack la arma). Error de cerco a arreglar: `audit` con `-N` no lee ningún módulo y vacía el registro.
- Servicio en Cloudflare, aprobado por Fernando (2026-12-26): ficha liviana (`mode=compact` sin revistas ni enlaces) y total real, escritos en `oozx-plugins-rzx/tools/zxinfo-worker/src/index.js` y probados con la base local; el índice por votos ya existía. **Publicado el 2026-12-26** (versión `6d44f61c`; la anterior, `c1b265e7`); también ordena los empates por id.
- Commits locales (2026-12-26, sin subir): plugdesk `c6d397a`, oozx `d8e8cdde9`, plugins `5be5e728`.
- El jar ejecutable se arma con `-Dcrystal.bundleGroupId=`: sin eso mete adentro los plugins de `~/.m2`, que son viejos y le ganan a los de `~/.oozx`. Además los deja en `machine/app/target/classes/META-INF/crystal/bundled`, y ahí también los toma IntelliJ: borrar esa carpeta si aparece.
- **Caída del servicio de Cloudflare (2026-12-26, tarde):** al ordenar por votos, título e id ningún índice servía y cada "Everywhere" leía 88.000 filas; se agotó el tope diario gratuito de D1 y contesta 500 hasta las 21:00 (medianoche UTC). Corregido y publicado (versión 50d61273: orden por votos e id, total en la tabla `counted`), comprobado a las 21:03: responde bien y la primera página lee pocas filas. Sin commitear en `oozx-plugins-rzx/tools/zxinfo-worker`.
