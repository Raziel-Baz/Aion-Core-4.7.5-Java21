---
trigger: always_on
description: Reglas de trabajo, modernización a Java 21, compilación Maven en PowerShell y protocolo de cambios seguros.
---

# Reglas de Trabajo y Modernización (Java 7/8 → Java 21)

## 1. Entorno, Compilación y Consola (Windows 11)
- **JDK:** Eclipse Adoptium Java 21 LTS (`21.0.13.1`), Apache Maven, MariaDB (`mariadb-java-client`).
- **Consola:** Todos los comandos sugeridos al usuario deben estar en formato **Windows PowerShell 5.1** (sin `&&` ni sintaxis bash).
- **Orden y comandos Maven desde `E:\ProyectoAion`:**
  - `AC-Commons` (único módulo que requiere `install` para actualizar `~/.m2` antes de compilar los dependientes):
    `mvn -f "E:\ProyectoAion\AC-Commons\pom.xml" clean install -DskipTests`
  - Verificación rápida de compilación en `AC-Game`:
    `mvn -f "E:\ProyectoAion\AC-Game\pom.xml" compile -DskipTests`
  - Empaquetado de distribución (`target/<modulo>-dist`) para pruebas en vivo:
    `mvn -f "E:\ProyectoAion\<Modulo>\pom.xml" package -DskipTests` (o `clean package -DskipTests` al limpiar dependencias).
- **Mensajes de commit:** Redactar siempre las descripciones de commit en **español**.

## 2. Protocolo de Trabajo Seguro
- **Lotes pequeños:** Modernizar o corregir código en lotes pequeños por archivo o subsistema para no romper lógica legacy (paquetes `CM_*`/`SM_*`, scripts, motores de combate o geodata).
- **Confirmación previa:** Mostrar siempre el análisis y los cambios propuestos (o pedir confirmación) antes de aplicar ediciones en archivos del proyecto o modificar `pom.xml`.
- **Validación obligatoria:** Probar cada lote compilando con Maven antes de proponer el commit; si se modifican archivos en `data/scripts/`, compilarlos también directamente con `javac` (target 21) contra `target/classes` y el classpath del módulo.
- **No tocar `pom.xml` ni versiones de dependencias** (especialmente JAXB, Netty, HikariCP o MariaDB) salvo solicitud o aprobación explícita.

## 3. Equivalencias Seguras hacia Java 21
- **Colecciones legacy (Javolution / no sincronizadas):**
  - `FastList` → `ArrayList` (o `CopyOnWriteArrayList` si hay lectura concurrente frecuente).
  - `FastMap` → `LinkedHashMap` (preserva orden y admite `null`) o `ConcurrentHashMap` **solo** cuando sea concurrente y se verifique que nunca recibe claves ni valores `null`.
  - `FastSet` → `LinkedHashSet` o `ConcurrentHashMap.newKeySet()` si es concurrente.
  - No tocar `AEFastCollection.java` ni `AEFastSet.java` en `AC-Commons` mientras algún módulo los referencie.
- **Reflexión y APIs deprecadas:** Reemplazar `Class.newInstance()` por `getDeclaredConstructor().newInstance()`, constructores primitivos (`new Integer(...)`) por `valueOf(...)`, y evitar APIs marcadas *for removal* (como `System.runFinalization()`).
- **Recursos JDBC/IO:** Preferir `try-with-resources` en `Connection`, `PreparedStatement`, `ResultSet` y streams en lugar de `try-finally` manuales.
- **Sintaxis moderna:** Preferir `StringBuilder` sobre `StringBuffer` cuando no sea multihilo, lambdas/Streams donde aporten claridad (fuera de *hot paths*), y `java.time` en código nuevo.
- **Estado ya completado en `AC-Game`:** Ya se retiraron `Class.newInstance()`, constructores primitivos deprecados, `System.runFinalization()`, `lambdaj-2.4`, `hamcrest-all` y `--add-exports` innecesario de `AC-Game`.

## 4. Prohibiciones Estrictas (Protección de Runtime)
- **Firmas intactas:** No alterar firmas de métodos públicos o protegidos (especialmente en `AC-Commons`, `*DAO.java`, handlers, servicios y clases usadas por `data/scripts/`). Si un cambio en `AC-Commons` o en protocolos internos entre `AC-Game`, `AC-Login` y `AC-Chat` fuera imprescindible, revisar ambos extremos primero.
- **No eliminar métodos "sin uso aparente":** Pueden ser invocados por reflexión o desde `data/scripts/`.
- **No alterar lógica ni tipos en paquetes de red** (`*Packet.java`, `read*`, `write*`).
- **Sin Streams en *hot paths*:** Evitar `.stream().filter().collect()` dentro de bucles de combate, ticks de `AI2Engine` o difusión de `World` para no incrementar presión de GC; usar bucles `for` tradicionales ahí.
- **No migrar a Virtual Threads** (`newVirtualThreadPerTaskExecutor`) sin auditar antes bloques `synchronized` y `ThreadLocal`.
- **Nunca dejar copias `.java` de respaldo** (`*_old.java`, `*_bak.java`, etc.) dentro de `src/` ni `data/scripts/`: el compilador dinámico abortará el arranque del servidor.
