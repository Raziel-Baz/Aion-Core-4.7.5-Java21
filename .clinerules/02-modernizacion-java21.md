# Reglas de Modernización (Java 7/8 → Java 21)

## Entorno y Compilación
- **Target:** Java 21 (LTS) con Maven 3.6.3.
- **Validación obligatoria:** Tras cada bloque de cambios, verifica la compilación ejecutando `mvn test-compile` (o `mvn package -DskipTests`) sobre el módulo afectado antes de dar la tarea por terminada.
- **No tocar `pom.xml` ni versiones de dependencias** (especialmente JAXB/Jakarta, Netty o HikariCP) salvo que se solicite explícitamente.

## Qué SÍ modernizar (Prioridad Alta)
1. **Eliminar Javolution:** Reemplazar `javolution.util.FastList`, `FastMap` y `FastSet` por `ArrayList`, `HashMap`, `HashSet` o `ConcurrentHashMap` / `CopyOnWriteArrayList` según el contexto de concurrencia.
2. **Gestión de recursos JDBC/IO:** Convertir bloques `try-finally` manuales en `Connection`, `PreparedStatement`, `ResultSet` y streams a `try-with-resources`.
3. **Sintaxis y APIs modernas:**
   - Reemplazar `StringBuffer` por `StringBuilder` donde no haya acceso multihilo.
   - Usar `switch` expressions, *pattern matching* para `instanceof`, lambdas y `Objects.requireNonNull`.
   - Usar `java.time` (`Instant`, `LocalDateTime`, `Duration`) en código nuevo en lugar de `java.util.Date` o `Calendar`.

## Prohibiciones Estrictas (No romper runtime)
- **No borrar métodos públicos/protegidos "aparentemente sin uso"** en `AC-Commons` o `AC-Game`: pueden ser invocados dinámicamente desde `data/scripts/` en tiempo de ejecución.
- **No alterar lógica ni tipos de datos en paquetes de red** (`*Packet.java`, `read*`, `write*`).
- **No usar Streams pesados en *hot paths*:** Evitar `.stream().filter().collect()` dentro de bucles de combate, ticks de `AI2Engine` o difusión de `World` para no disparar la presión del Garbage Collector; preferir bucles `for` tradicionales en rutas críticas.
- **No migrar pools a Virtual Threads** (`newVirtualThreadPerTaskExecutor`) sin auditar antes los bloques `synchronized` y `ThreadLocal`.
- **Refactorización incremental:** Modificar máximo 1 paquete o subsistema por iteración para facilitar pruebas en vivo del servidor.
- **Nunca crear archivos `.java` de respaldo o copias** (`*_old.java`, `*_corrected.java`, `*_bak.java`) dentro de `src/` ni `data/scripts/`: el compilador en tiempo de ejecución de `AC-Game` intenta compilar todos los `.java` de `data/scripts/` y abortará el arranque del servidor si encuentra clases duplicadas o con nombres que no coincidan con el archivo.