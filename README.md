# Aion-Core 4.7.5.x — Modernización a Java 21 LTS

Emulador open-source de **Aion Online (v4.7.5.18)** basado en **Aion-Core / Aion-Lightning**, modernizado para compilar y ejecutarse de forma nativa en **Java 21 LTS** con **ZGC Generacional**, **HikariCP**, **MariaDB** y **Apache Maven**.

---

## English Summary

This repository is a modernized fork of **Aion-Core v4.7.5.x** (Aion Online 4.7.5.18 emulator) upgraded from legacy Java 7/8 + Apache Ant to **Java 21 LTS** and **Apache Maven**.

**Highlights:**
- **Java 21 LTS ready:** zero `Class.newInstance()`, zero deprecated primitive constructors, zero `System.runFinalization()`, zero `java.util.Timer`, zero `lambdaj` / `Javolution` collections across all 4 modules (`AC-Commons`, `AC-Login`, `AC-Chat`, `AC-Game`) and `data/scripts/`.
- **Modern database stack:** **HikariCP 5.1.0** + **MariaDB Connector/J 3.5.1**, fixed JDBC resource closing order, null/leak guards in `DB`/`DatabaseFactory`, and batch-optimized cooldown DAOs.
- **Concurrency & stability fixes:** resolved race conditions and `ConcurrentModificationException` in `SerialKillerService`, `ExchangeService`, `FatigueService`, `PvpService`/`KillList`, `SurveyService`, `PlayerSecurityTokenService`, `PlayerTransferService`, `AnnouncementService`, `RiftService`, `SiegeService`, battleground services, and `OneVsOneService`.
- **Geodata enabled:** `GEO_MESHES` active out of the box across **186 world maps**.
- **Clean build & launchers:** retired Apache Ant (`build.xml`) and ~127 obsolete JARs (`bonecp`, `lambdaj`, `commons-net`, `commons-codec`, `cglib`, `objenesis`, etc.); updated Windows launchers (`Start*.bat` / `Panel*.bat`) with **Generational ZGC** (`-XX:+UseZGC -XX:+ZGenerational`) for `AC-Game` and `Build-All.bat` for Maven.
- **Requirements:** Eclipse Temurin / OpenJDK **21 LTS**, **Apache Maven 3.8+**, **MariaDB 10.6+ / 11+**.

---

## Arquitectura de Módulos

Cada servidor se ejecuta en su propia JVM independiente y se coordina mediante `AC-Game` sobre TCP:

| Módulo | Rol | Puertos por defecto | Pila de red |
| :--- | :--- | :--- | :--- |
| **`AC-Commons`** | Librería compartida (HikariCP/MariaDB, red NIO, configuración, scripts dinámicos, cron, callbacks). | Librería `.jar` (`mvn install`) | NIO / Utilidades |
| **`AC-Login`** | Autenticación de cuentas, RSA, control de acceso y sesiones. | Clientes: `2106` / GameServer: `9014` | `NioServer` |
| **`AC-Chat`** | Canales y mensajería en tiempo real (`LFG`, `TRADE`, `REGION`, `LANG`, `JOB`). | GameServer: `9021` | Netty |
| **`AC-Game`** | Mundo, combate, IA (`AI2`), misiones, instancias, eventos y geodata (`GEO_MESHES`). | Clientes: `7777` | `NioServer` |

---

## Principales Mejoras de la Modernización (Java 21 LTS)

### Migración y Limpieza de Código
- Compilación limpia con **Java 21** (`-source 21 -target 21`) en `src/` y en más de **2,400 scripts dinámicos** de `data/scripts/`.
- Eliminación completa de `Class.newInstance()`, constructores primitivos deprecados, `System.runFinalization()`, `lambdaj-2.4` y `java.util.Timer` (migrado a `ThreadPoolManager` / `ScheduledExecutorService` daemon).
- Reemplazo de `StringBuffer` locales por `StringBuilder` y de `e.printStackTrace()` por logging estructurado **SLF4J + Logback**, restaurando banderas de interrupción (`Thread.currentThread().interrupt()`).
- Retiro completo del antiguo sistema **Apache Ant** y limpieza de librerías y herramientas obsoletas (`bonecp`, `lambdaj`, `hamcrest-all`, `commons-net`, `commons-codec`, `cglib`, `objenesis`, `AC-Tools/Ant`, etc.).

### Base de Datos y Concurrencia
- **HikariCP 5.1.0 + MariaDB Connector/J 3.5.1**.
- Corrección de orden de cierre JDBC (`ResultSet` → `Statement` → `Connection`) y protección contra fugas en `AC-Commons` (`DB`, `DatabaseFactory`, `Transaction`).
- Corrección de cierres y fugas potenciales en DAOs (`MySQL5LegionDAO`, `MySQL5LegionMemberDAO`, `MySQL5PlayerDAO`, `MySQL5PlayerWorldBanDAO`, `MySQL5AccountDAO`), corrección de doble `DELETE` en `MySQL5ItemStoneListDAO` y optimización de `N+1` conexiones a **1 conexión + batch** en los DAOs de cooldowns (`Craft`, `HouseObject`, `Portal`).
- Corrección de duplicado de skill GM `3232` al desconectar (`PlayerEnterWorldService` + `MySQL5PlayerSkillListDAO`).
- Corrección de condiciones de carrera y `ConcurrentModificationException` en múltiples servicios singleton (`FatigueService`, `PlayerSecurityTokenService`, `PvpService`, `KillList`, `SerialKillerService`, `ExchangeService`, `SurveyService`, `PlayerTransferService`, `AnnouncementService`, `RiftService`, `SiegeService`, `WeddingService`, `FastTrackService`, campos de batalla y `OneVsOneService`).

### Rendimiento y Operación en Windows 11
- **Geodata (`GEO_MESHES`)** activada con 186 mapas cargados.
- Lanzadores `.bat` modernizados para Java 21 (`StartLS`/`PanelLS`, `StartCS`/`PanelCS`, `StartGS`/`PanelGS`) sin recursión de menú, soporte UTF-8, `HeapDumpOnOutOfMemoryError` hacia `./log/` y **ZGC Generacional** (`-XX:+UseZGC -XX:+ZGenerational`) en `AC-Game`.
- `gameserver.gc.enable = false` por defecto para dejar que ZGC Generacional gestione el heap sin pausas manuales.

---

## Requisitos

- **JDK 21 LTS** (probado con Eclipse Adoptium Temurin 21 LTS).
- **Apache Maven 3.8+** en el `PATH`.
- **MariaDB** (o MySQL compatible) con las bases de datos `ac47_server_ls` y `ac47_server_gs` importadas.
- **Memoria recomendada:** mínimo 8 GB de RAM (4 GB para `AC-Game` en Development; 6 GB recomendados en Production).

---

## Compilación

### Opción rápida (Windows)
Ejecuta [Build-All.bat](Build-All.bat) (menú interactivo Maven) o [build_maven_commons.bat](build_maven_commons.bat) (compila e instala los 4 módulos en orden).

### Comandos manuales (Windows PowerShell)
`AC-Commons` es el único módulo que requiere `install` para actualizar `~/.m2` antes de empaquetar los demás:

```powershell
mvn -f ".\AC-Commons\pom.xml" clean install -DskipTests
mvn -f ".\AC-Login\pom.xml" clean package -DskipTests
mvn -f ".\AC-Chat\pom.xml" clean package -DskipTests
mvn -f ".\AC-Game\pom.xml" clean package -DskipTests
```

Las distribuciones listas para ejecutar se generan en:
- `AC-Login/target/ac-login-dist/`
- `AC-Chat/target/ac-chat-dist/`
- `AC-Game/target/ac-game-dist/`

---

## Arranque

Inicia los servidores en este orden desde sus carpetas de distribución:

1. **LoginServer:** `StartLS.bat` (o `PanelLS.bat`)
2. **ChatServer:** `StartCS.bat` (o `PanelCS.bat`)
3. **GameServer:** `StartGS.bat` (o `PanelGS.bat`)

---

## Nota de Seguridad antes de Producción

Los archivos `config/` conservan los valores de desarrollo por defecto del proyecto original (`127.0.0.1` y contraseña `GiGatRoon`) para facilitar pruebas locales inmediatas. Antes de exponer el servidor fuera de `localhost`:

1. Cambia `database.user` y `database.password` en `AC-Login/config/network/database.properties` y `AC-Game/config/network/database.properties`.
2. Cambia las contraseñas internas entre servidores en `AC-Chat/config/chatserver.properties`, `AC-Game/config/network/network.properties` y la tabla `gameservers` de `ac47_server_ls`.
3. Restringe los puertos internos (`9014` y `9021`) a `127.0.0.1` o mediante firewall.
4. Ejecuta siempre en modo **Production** (sin puerto de depuración JDWP `8998` ni `-ea`).

---

## Historial y Documentación Adicional

- Notas históricas originales del core v4.7.5.x: [CHANGELOG-AC-4.7.5.txt](CHANGELOG-AC-4.7.5.txt)
- Lista de tareas heredada del core original: [TODO.txt](TODO.txt)
- Reglas de arquitectura y mantenimiento del repositorio: [.agents/rules/](.agents/rules/)

---

## Créditos y Licencia

### Créditos de la Modernización a Java 21 LTS (2026)
- **Raziel Baz** — Dirección del proyecto, mantenimiento, configuración, pruebas en vivo con cliente y validación integral.
- **Antigravity (Google DeepMind)** — Asistencia de ingeniería IA en auditoría de código, migración a Java 21 LTS, correcciones de concurrencia/JDBC y optimización de build y lanzadores.

### Créditos del Emulador Base (Open Source)
Este proyecto respeta y conserva íntegramente el trabajo de los equipos originales de la comunidad open-source de Aion:
- **Aion-Unique**
- **Aion-Lightning**
- **Aion-Engine**
- **Aion-Extreme**
- **Aion-NextGen**
- **Aion-Core Dev. (`@GiGatR00n`)**

### Licencia
Distribuido bajo licencia **GNU General Public License** (ver archivo [LICENSE](LICENSE) y encabezados de licencia en el código fuente).
