## Fase 9, primera parte: se fue lo que nadie usaba

117 líneas menos (127 menos en el código principal), sin nada nuevo. Comprobado sobre los jars de plugins de esta máquina (publicados y locales) que nadie los llama.

**Borrado (oozx):** `KeepsItsPlace`; de `WindowState`, `zOrder`, `snapshotName`, `searchQuery`, `turboMode`, `muted`, `paused`; `Desk.nameOf(JInternalFrame)`; `DownloadAndUnzip.fetch(String)`; `OOZxConfiguration.isFavorite`, `addToSnapshotHistory`, `saveSnapshot`; `EmulatorControl.packedState`.

**Tests:** los de favoritos e historial pasaron a los caminos vivos, y leen un `config.json` viejo con los campos borrados.

**Revisión:** aprobada.

**Falta:** entre 150 y 200 líneas que todavía llaman los plugins 0.1.x publicados (lista en `el-juego-plan.md`). Espera la decisión de Fernando sobre desde qué versión se dejan de soportar.

**Mensaje de commit:**
```
chore: retirar lo que ya no usa nadie

- KeepsItsPlace, campos muertos de WindowState y métodos sin llamadores
- Un config.json viejo se sigue leyendo igual
```
