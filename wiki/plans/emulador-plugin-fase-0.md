# Ensayo: el emulador como plugin (fase 0)

Descartable. Todo en ~/.cache/emulador-plugin. No se tocó ningún repositorio real, ni ~/.m2, ni ~/.oozx.

## Veredicto: va, con cambios

Con el emulador dentro del plugin `oozx-emulator` (la máquina no está en el classpath de la aplicación), RENEGADE.TAP
carga y la pantalla es idéntica a la del classpath plano (mismo SHA en todas las corridas). La casetera recibe la
dependencia `oozx-emulator` sola, sin tocar su pom. No apareció ningún acceso entre paquetes partidos que falle.

Ojo con lo que el ensayo es: un arnés sin ventanas, con un dispositivo (casetera + formatos), 48K, un juego.

## Velocidad (CPU del hilo, sin el marcapasos)

El ~10000 fps clavado del núcleo generado era la velocidad de fábrica (`speed.emulation` = 20000 %, o sea 200 x 50 fps):
el `Timer` frenaba. El arnés ahora cancela el `Timer` antes de medir.

5 rondas alternadas, la primera descartada; en cada corrida, mediana de 4 tandas (se descarta la primera).

| Núcleo | plano (fps) | plugin (fps) | plugin/plano, por pares |
|---|---|---|---|
| OOP | 1034 (974-1126) | 1000 (960-1028) | 0,91 0,91 1,01 1,00 -> mediana 0,96 |
| Generado, tanda 1 | 9368 (8465-11327) | 8674 (7139-10116) | 1,02 0,84 0,84 0,89 |
| Generado, tanda 2 (6 rondas más) | 8836 (7222-11565) | 8219 (6974-9948) | 1,16 1,12 0,95 0,77 0,78 0,92 |

Generado, las 10 juntas: mediana 0,91, de 0,77 a 1,16, 7 de 10 por debajo de 1. **No queda resuelto**: la máquina tenía
carga 3 a 9 (otros Java) y la dispersión es mayor que la diferencia. No se puede decir que sea igual ni que sea 9 % más
lento. Hay que repetirlo con la máquina quieta antes de dar por buena la fase 5.
Mismos dispositivos enchufados en los dos modos (Input, Snapshots, Tape, las dos ULA).

## Arranque y memoria, segundo arranque (carpeta ya armada; 5 pares, un cuadro emulado)

| | plano | plugin |
|---|---|---|
| Plugins encontrados a los | 718 ms (441-790) | 906 ms (730-1171) |
| Proceso completo, reloj | 1,28 s | 1,39 s |
| CPU del proceso | 2,73 s | 3,39 s |
| VmRSS | 87 MB | 91 MB |
| Metaspace | 16 MB | 17 MB |

Cargando el juego entero en segundo arranque (una corrida de cada uno): 112 MB contra 120 MB, 4028 clases contra 4173.

## Por qué antes daba 191 contra 108 MB

Era el **primer** arranque contra algo que no lo hace. `run.sh` borra la carpeta cada vez, y con la carpeta vacía y
plugins presentes plugdesk consulta las publicaciones (`dev.plugdesk.app.Releases`): se cargan `java.net.http` y TLS
(unas 1700 clases más, 5873 contra 4029, metaspace 26 contra 17). El modo plano no lee plugins y no lo hace.
En el segundo arranque esa parte no está. (Se deduce de las clases cargadas; no capturé el tráfico. Las corridas de
primer arranque del ensayo hicieron entonces pedidos por red.)
Ninguna clase se carga dos veces (0 en los dos modos): las bibliotecas que la aplicación ya tiene se saltean.

## Lo que sí cuesta: las bibliotecas dentro del plugin

El jar `oozx-emulator` pesa 31 MB y lleva 34 bibliotecas en `lib/` (guice, guava, jackson, plugdesk-app, fastutil con
18,8 MB...). `LibrariesPluginLoader` **copia y calcula el SHA de cada una en cada arranque**, y recién después ve que la
aplicación ya la tiene (mira solo la primera clase). Además quedan 31 MB en `plugin-cache/libs`.
Los ~200 ms y ~0,6 s de CPU de más probablemente sean en parte eso; no lo aislé.

## Paquetes partidos y accesos (split.py, bytecode)

72 jars de ~/.oozx/plugins (con sus lib/), módulos de la máquina y la app: 1842 clases.
13 paquetes partidos, 6 tocan al emulador o al kit:
`oozx/speccy/machine` (emulador + 12 plugins), `speccy/media` (+ tool-catalogue), `speccy/peripherals` (+ app, kit),
`speccy/devices` (kit + disk, ide), `z80/minizx` y `z80/minizx/emulation` (emulador + spec256, games, map, rzx).

**Accesos sin `public` o protected indebidos a través de cargadores: 0. Redefiniciones que dejarían de redefinir: 0.**

Control de que el análisis detecta: poniendo cada clase en su propio cargador encuentra 623; poniendo cada jar de la
máquina en uno propio resuelve 327 usos protected legales desde subclases. A mano: con javap, en los cuatro paquetes
compartidos de core y kit no hay ninguna clase de primer nivel sin `public`, y los miembros de paquete son de clases
internas y constructores del mismo jar.

Para la fase 2: dentro de core hay accesos de paquete entre clases que tienen que quedar del mismo lado:
`games/Shelf`, `ShelfHere`, `AGame`; `speccy/media/Download`, `DownloadAndUnzip`. Los demás (scheduler, ports, z80,
blip, desktop) son de un solo lado.

231 clases ya están repetidas entre plugins (formats, z80/method, etc. llevadas por dos): es así hoy, no lo causa el plan.
Ninguna clase de la máquina está además dentro de un plugin.

## Cambios en crystal (6 archivos; los 124 tests de crystal pasan, sin tests nuevos)

1. `PluginPackager`: lleva en `lib/` los módulos que se declaran como del propio plugin. Necesario. Bien así.
2. `PluginsModule.of` + `PluginService.definedRoles`: liga también los roles definidos por plugins. Necesario.
   Más limpio: usar solo `definedRoles()`, que ya incluye la aplicación. Se calcula al crear el injector: uno ya creado
   no ve roles de un plugin instalado después.
3. `CrystalPluginManager.extensionsInIt`: lee en el arranque las extensiones de las bibliotecas llevadas. Necesario,
   pero **no es la forma**: `needs`, `@Replaces`, `lifecycle`, `onlyWith` y `@Offers` se leen del metadata del plugin, y
   los de las llevadas se ignoran. Mejor que el packager funda los `plugin-metadata.json` e `extensions.idx` de las
   llevadas en los del plugin al construir.
4. `PluginScopes.enclosing` + `InjectionPlanner`: un plugin comparte con todo lo que requiere, no solo cuando requiere
   uno. Necesario. Limpiar el `delegated.put(..) == null || true`. Límite que ya existía: solo delega bindings que el
   padre ya tiene creados.

Diffs:

```diff
--- crystal-orig/framework-build-plugin/framework-build-core/src/main/java/dev/crystal/plugins/build/core/PluginPackager.java	2026-12-27 02:36:06.424706077 -0300
+++ crystal/framework-build-plugin/framework-build-core/src/main/java/dev/crystal/plugins/build/core/PluginPackager.java	2026-12-27 02:36:06.445013697 -0300
@@ -97,7 +97,8 @@
 
             Map<String, Path> libraries = new LinkedHashMap<>();
             for (ClasspathEntry entry : request.classpath()) {
-                if (entry.library() && Files.isRegularFile(entry.path()) && classpath.plugin(entry).isEmpty()) {
+                if (entry.library() && Files.isRegularFile(entry.path())
+                        && classpath.plugin(entry).map(p -> p.id().equals(request.pluginId())).orElse(true)) {
                     libraries.put("lib/" + entry.artifactId() + "-" + entry.version() + ".jar", entry.path());
                 }
             }
--- crystal-orig/framework-guice/src/main/java/dev/crystal/plugins/guice/PluginsModule.java	2026-12-27 02:36:06.427199238 -0300
+++ crystal/framework-guice/src/main/java/dev/crystal/plugins/guice/PluginsModule.java	2026-12-27 02:41:48.051500363 -0300
@@ -67,7 +67,9 @@
      */
     public static PluginsModule of(PluginService plugins) {
         ClassLoader loader = Thread.currentThread().getContextClassLoader();
-        return new PluginsModule(plugins, discover(loader != null ? loader : PluginsModule.class.getClassLoader()));
+        Set<Class<?>> roles = new LinkedHashSet<>(discover(loader != null ? loader : PluginsModule.class.getClassLoader()));
+        roles.addAll(plugins.definedRoles());
+        return new PluginsModule(plugins, roles);
     }
 
     /** Binds exactly {@code roles}: for role interfaces whose jars were not built with the build plugin. */
--- crystal-orig/framework-runtime/src/main/java/dev/crystal/plugins/runtime/internal/CrystalPluginManager.java	2026-12-27 02:36:06.427974541 -0300
+++ crystal/framework-runtime/src/main/java/dev/crystal/plugins/runtime/internal/CrystalPluginManager.java	2026-12-27 02:42:53.140816974 -0300
@@ -112,6 +112,7 @@
         Set<String> names = new java.util.TreeSet<>(super.getExtensionClassNames(pluginId));
         PluginWrapper plugin = getPlugin(pluginId);
         if (plugin != null) {
+            names.addAll(extensionsInIt(plugin.getPluginClassLoader()));
             onlyWith(plugin).forEach((extension, needed) -> {
                 List<String> absent = needed.stream().filter(id -> getPlugin(id) == null).toList();
                 if (!absent.isEmpty() && names.remove(extension)) {
@@ -122,6 +123,27 @@
         return names;
     }
 
+    /** What the plugin's own jar and every library it carries say their extensions are. */
+    private static Set<String> extensionsInIt(ClassLoader loader) {
+        Set<String> found = new java.util.TreeSet<>();
+        if (!(loader instanceof java.net.URLClassLoader own)) {
+            return found;
+        }
+        try {
+            for (java.net.URL metadata : Collections.list(own.findResources("META-INF/plugin-metadata.json"))) {
+                try (java.io.InputStream in = metadata.openStream()) {
+                    Object parsed = Json.parse(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
+                    if (parsed instanceof Map<?, ?> root && root.get("extensions") instanceof List<?> extensions) {
+                        extensions.forEach(one -> found.add(String.valueOf(((Map<?, ?>) one).get("class"))));
+                    }
+                }
+            }
+        } catch (java.io.IOException | IllegalArgumentException unreadable) {
+            log.warn("The metadata of a plugin cannot be read", unreadable);
+        }
+        return found;
+    }
+
     /** Each extension of the plugin that is {@code @OnlyWith} other plugins, and which, from its metadata. */
     private static Map<String, List<String>> onlyWith(PluginWrapper plugin) {
         Map<String, List<String>> onlyWith = new LinkedHashMap<>();
--- crystal-orig/framework-runtime/src/main/java/dev/crystal/plugins/runtime/internal/InjectionPlanner.java	2026-12-27 02:36:06.428008028 -0300
+++ crystal/framework-runtime/src/main/java/dev/crystal/plugins/runtime/internal/InjectionPlanner.java	2026-12-27 02:41:48.051287624 -0300
@@ -9,6 +9,7 @@
 import java.util.HashSet;
 import java.util.LinkedHashMap;
 import java.util.LinkedHashSet;
+import java.util.List;
 import java.util.Map;
 import java.util.Set;
 import java.util.function.Predicate;
@@ -56,12 +57,13 @@
      * @param parent     the enclosing plugin's injector, or {@code null}
      */
     Module plan(Collection<Class<?>> singletons, Collection<Class<?>> others, String requester,
-                Predicate<Key<?>> host, Injector parent) {
+                Predicate<Key<?>> host, List<Injector> parents) {
         Set<Class<?>> concrete = new LinkedHashSet<>();
         Map<Key<?>, Class<?>> roleSets = new LinkedHashMap<>();
         Map<Key<?>, Class<?>> roleSingles = new LinkedHashMap<>();
-        Set<Key<?>> delegated = new LinkedHashSet<>();
-        Predicate<Key<?>> inParent = parent == null ? key -> false : key -> parent.getExistingBinding(key) != null;
+        Map<Key<?>, Injector> delegated = new LinkedHashMap<>();
+        Predicate<Key<?>> inParent = key -> parents.stream().filter(parent -> parent.getExistingBinding(key) != null).findFirst()
+                .map(parent -> delegated.put(key, parent) == null || true).orElse(false);
 
         Deque<Class<?>> work = new ArrayDeque<>(singletons);
         work.addAll(others);
@@ -90,13 +92,13 @@
                 }
                 roleSets.forEach((key, role) -> bind((Key) key).toProvider(() -> registry.view(role)));
                 roleSingles.forEach((key, role) -> bind((Key) key).toProvider(() -> registry.single(role, requester)));
-                delegated.forEach(key -> bind((Key) key).toProvider(() -> parent.getInstance(key)));
+                delegated.forEach((key, parent) -> bind((Key) key).toProvider(() -> parent.getInstance(key)));
             }
         };
     }
 
     private void classify(Key<?> key, Predicate<Key<?>> host, Predicate<Key<?>> inParent, Deque<Class<?>> work,
-                          Map<Key<?>, Class<?>> roleSets, Map<Key<?>, Class<?>> roleSingles, Set<Key<?>> delegated) {
+                          Map<Key<?>, Class<?>> roleSets, Map<Key<?>, Class<?>> roleSingles, Map<Key<?>, Injector> delegated) {
         if (host.test(key) || key.getAnnotationType() != null) {
             // Host services, or qualified keys we cannot guess: Guice resolves or reports them.
             return;
@@ -119,7 +121,6 @@
             return;
         }
         if (inParent.test(key)) {
-            delegated.add(key);
             return;
         }
         if (isBindableClass(raw)) {
--- crystal-orig/framework-runtime/src/main/java/dev/crystal/plugins/runtime/internal/PluginScopes.java	2026-12-27 02:36:06.428198241 -0300
+++ crystal/framework-runtime/src/main/java/dev/crystal/plugins/runtime/internal/PluginScopes.java	2026-12-27 02:41:48.051061183 -0300
@@ -120,7 +120,7 @@
             }
         }
         if (!implementations.isEmpty()) {
-            activate(id, version, List.copyOf(implementations), null);
+            activate(id, version, List.copyOf(implementations), List.of());
         }
     }
 
@@ -129,7 +129,7 @@
         deactivate(id, null);
     }
 
-    private void activate(String id, String version, List<Class<?>> implementations, Injector parent) {
+    private void activate(String id, String version, List<Class<?>> implementations, List<Injector> parents) {
         if (scopes.containsKey(id)) {
             throw new PluginRuntimeException("'{}' is already active (the application's own implementations use"
                     + " the id 'application')", id);
@@ -137,7 +137,7 @@
         RoleRegistry.Built<Injector> built = registry.build(() -> {
             // Singletons are eager (production stage): they are all built, and their fixed references recorded, here.
             Injector own = Guice.createInjector(Stage.PRODUCTION, host,
-                    planner.plan(implementations, List.of(), id, hostKeys::contains, parent));
+                    planner.plan(implementations, List.of(), id, hostKeys::contains, parents));
             implementations.forEach(own::getInstance);
             return own;
         });
@@ -192,17 +192,21 @@
         stopAll(id, lifecycles);
     }
 
-    /** The injector a plugin's scope nests in: its only required plugin dependency's, or none. */
-    private Injector enclosing(PluginWrapper plugin) {
-        List<String> required = plugin.getDescriptor().getDependencies().stream()
-                .filter(d -> !d.isOptional()).map(PluginDependency::getPluginId).toList();
-        if (required.size() == 1) {
-            Scope parent = scopes.get(required.get(0));
-            if (parent != null) {
-                return parent.injector();
+    /** The scopes a plugin's own nests in: those of everything it requires, nearest first. */
+    private List<Injector> enclosing(PluginWrapper plugin) {
+        List<Injector> injectors = new ArrayList<>();
+        java.util.Deque<PluginWrapper> work = new java.util.ArrayDeque<>(List.of(plugin));
+        java.util.Set<String> seen = new java.util.HashSet<>();
+        while (!work.isEmpty()) {
+            for (PluginDependency dependency : work.pop().getDescriptor().getDependencies()) {
+                Scope parent = dependency.isOptional() ? null : scopes.get(dependency.getPluginId());
+                if (parent != null && seen.add(dependency.getPluginId())) {
+                    injectors.add(parent.injector());
+                    work.add(plugin.getPluginManager().getPlugin(dependency.getPluginId()));
+                }
             }
         }
-        return null;
+        return injectors;
     }
 
     /**
@@ -211,7 +215,7 @@
      */
     public <T> T create(Class<T> type) {
         return building(() -> Guice.createInjector(Stage.PRODUCTION, host,
-                planner.plan(List.of(), List.of(type), null, hostKeys::contains, null)).getInstance(type));
+                planner.plan(List.of(), List.of(type), null, hostKeys::contains, List.of())).getInstance(type));
     }
 
     /** See {@code PluginService.preferred}. */
--- crystal-orig/framework-runtime/src/main/java/dev/crystal/plugins/runtime/PluginService.java	2026-12-27 02:36:06.428404754 -0300
+++ crystal/framework-runtime/src/main/java/dev/crystal/plugins/runtime/PluginService.java	2026-12-27 02:41:48.051450201 -0300
@@ -608,6 +608,17 @@
         return manager.withDependents(pluginId);
     }
 
+    /** Every role defined by the application or by a plugin that is running. */
+    public synchronized Set<Class<?>> definedRoles() {
+        Set<Class<?>> roles = new java.util.LinkedHashSet<>();
+        if (applicationLoader != null) {
+            roles.addAll(dev.crystal.plugins.runtime.internal.Roles.indexed(applicationLoader));
+        }
+        manager.getStartedPlugins().forEach(plugin ->
+                roles.addAll(dev.crystal.plugins.runtime.internal.Roles.indexed(plugin.getPluginClassLoader())));
+        return roles;
+    }
+
     /**
      * Live, read-only view of the active implementations of {@code role} that the {@link ConflictResolver}
      * lets through, most preferred first (by default: minus the ones replaced with {@code @Replaces}, highest
```

## Obstáculos que no son de crystal

- **Sello en los jars de la máquina.** La dependencia se deduce porque cada módulo llevado (emulator, core,
  generated-core, machines, device-ula, media-snapshot, host-input) lleva en SU manifest `Plugin-Id: oozx-emulator` y
  `Plugin-Version`. Sin eso crystal los toma por parte de la aplicación y no hay dependencia. Hay que ponerlo en esos 7 poms
  (o enseñarle a crystal a leerlo del plugin que los lleva). El plan no lo dice.
- **Roles en el kit y en core:** core define 9 roles y el kit 7.
- `-Doozx.plugins=off` (tests, herramientas) sigue andando mientras los jars estén en el classpath (no probado acá).

## Qué cambiar en el plan

- Fase 2: mover juntos `Shelf/ShelfHere/AGame` y `Download/DownloadAndUnzip`; `META-INF/plugdesk/application.properties`
  y `config.json` están hoy en los recursos de core y tienen que quedar del lado del escritorio; las ROM, con la máquina
  (`RomFiles.class.getResourceAsStream` las busca en su propio cargador).
- Fase 4: a los tres puntos sumar: fundir el metadata de las llevadas; no re-extraer bibliotecas en cada arranque (ni las
  que la aplicación ya tiene); tests de cada cambio.
- Fase 5: sellar los 7 jars; decidir qué bibliotecas lleva el plugin y cuáles quedan en la aplicación (si no, la descarga
  trae dos veces 31 MB); repetir velocidad con la máquina quieta.
- Fase 6: comprobar instalar el emulador con el escritorio abierto (el injector de `WhatIsPluggedIn` se arma una sola vez).

## No probado

La ventana y cualquier cosa de Swing; 128K y los demás dispositivos cargados (solo analizados en bytecode); el kit
dentro o fuera del plugin (el ensayo no lo ejercita); instalar o quitar en caliente; el emulador incluido en la descarga
(`crystal.bundleGroupId` quedó vacío); compilar los plugins fuera del mismo reactor, contra ~/.m2; actualizar una carpeta
con plugins viejos; accesos por reflexión. La copia de oozx-plugins es un poco más vieja que la real (crystal.carry,
versión de plugdesk).

Arnés: agg/harness. Guiones: bench2.sh, bench3.sh, warm2.sh, mem.sh, split.py, tmp/split_control.py. Registros: logs/.
