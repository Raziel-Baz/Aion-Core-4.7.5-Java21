# Reglas de Modernización (Java 7/8 → Java 21)

## Entorno y Compilación
- **Target:** Java 21 (LTS) con Maven 3.9.16.
- **Comandos en Windows PowerShell 5.1:** Nunca uses `&&`, `;` ni `cd` antes de Maven, ni comandos de redirección (`> archivo.java`). Ejecuta siempre Maven directamente desde `E:\ProyectoAion`:
  - Para `AC-Commons` (obligatorio `install` para actualizar el `.jar` local): `mvn -f AC-Commons/pom.xml clean install -DskipTests`
  - Para `AC-Login`, `AC-Chat` o `AC-Game`: `mvn -f <Modulo>/pom.xml clean package -DskipTests`
- **No tocar `pom.xml` ni versiones de dependencias** (especialmente JAXB/Jakarta, Netty o HikariCP) salvo que se solicite explícitamente.

## Qué SÍ modernizar y Equivalencias Seguras (Prioridad Alta)
1. **Eliminar Javolution sin alterar comportamiento en runtime:**
   - `FastList` → `ArrayList` (o `CopyOnWriteArrayList` si hay lectura concurrente frecuente).
   - `FastMap` → `LinkedHashMap` (preserva orden de inserción y acepta `null`) o `ConcurrentHashMap` **solo** cuando el mapa sea `.shared()` / multihilo y se garantice que nunca recibe claves ni valores `null`.
   - `FastSet` → `LinkedHashSet` (preserva orden de inserción) o `ConcurrentHashMap.newKeySet()` si es `.shared()`.
   - **No tocar `AEFastCollection.java` ni `AEFastSet.java`** en `AC-Commons` hasta que `AC-Game` deje de referenciarlos por completo.
2. **Gestión de recursos JDBC/IO:** Convertir bloques `try-finally` manuales en `Connection`, `PreparedStatement`, `ResultSet` y streams a `try-with-resources`.
3. **Sintaxis y APIs modernas:**
   - Reemplazar `StringBuffer` por `StringBuilder` donde no haya acceso multihilo.
   - Usar `switch` expressions, *pattern matching* para `instanceof`, lambdas y `Objects.requireNonNull`.
   - Usar `java.time` (`Instant`, `LocalDateTime`, `Duration`) en código nuevo en lugar de `java.util.Date` o `Calendar`.

## Prohibiciones Estrictas (No romper runtime)
- **No cambiar firmas de métodos públicos o protegidos usados por `data/scripts/`:** Nunca cambies el tipo de retorno ni los parámetros de métodos abstractos o sobrescritos (especialmente en `*DAO.java`, handlers de misiones, IA o servicios) de `FastList`/`FastMap` a `List`/`Map` si `data/scripts/` los implementa con `@Override`. Cambia únicamente la instanciación interna (`new ArrayList<>()`, `new LinkedHashMap<>()`) o actualiza también la clase en `data/scripts/`.
- **No borrar métodos públicos/protegidos "aparentemente sin uso"** en `AC-Commons` o `AC-Game`: pueden ser invocados dinámicamente desde `data/scripts/`.
- **No alterar lógica ni tipos de datos en paquetes de red** (`*Packet.java`, `read*`, `write*`).
- **No usar Streams pesados en *hot paths*:** Evitar `.stream().filter().collect()` dentro de bucles de combate, ticks de `AI2Engine` o difusión de `World` para no disparar la presión del Garbage Collector; preferir bucles `for` tradicionales en rutas críticas.
- **No migrar pools a Virtual Threads** (`newVirtualThreadPerTaskExecutor`) sin auditar antes los bloques `synchronized` y `ThreadLocal`.
- **Nunca crear archivos `.java` de respaldo o copias** (`*_old.java`, `*_corrected.java`, `*_bak.java`, `.backup`) dentro de `src/` ni `data/scripts/`: el compilador en tiempo de ejecución abortará el arranque del servidor si encuentra clases duplicadas o nombres desajustados.

## Protocolo de Edición para el Agente (Cline)
- **Límite de tamaño por sesión:** Modifica máximo 3 archivos `.java` por cada mensaje.
- **Método de escritura:** Usa `write_to_file` (escritura completa del archivo) en lugar de ediciones parciales cuando los archivos tengan tabulaciones antiguas, y verifica siempre con `git diff --stat` que los cambios se hayan escrito realmente en disco antes de declarar la tarea completada.