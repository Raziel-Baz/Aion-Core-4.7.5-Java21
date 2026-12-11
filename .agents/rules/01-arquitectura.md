---
trigger: always_on
description: Arquitectura multimódulo, puertos, protocolos y contexto base del emulador Aion Core (ProyectoAion).
---

# Arquitectura y Mapeo del Proyecto Aion Core (AC)

Contexto base del emulador **Aion Core (`org.aionlightning`, v1.3)** ubicado en `E:\ProyectoAion`, corriendo en Windows 11 con **Java 21 (Eclipse Adoptium 21.0.13.1)**, **Apache Maven** y **MariaDB**.

---

## 1. Visión General y Topología de Módulos

El proyecto Maven en `E:\ProyectoAion` se compone de **4 módulos independientes** bajo `com.aionemu.*` (grupo `org.aionlightning`):

| Módulo | Rol en el sistema | Tipo / Puertos | Paquete raíz principal |
| :--- | :--- | :--- | :--- |
| **AC-Commons** | Núcleo técnico compartido (BD HikariCP/MariaDB, red NIO, configuración, callbacks, scripts, utilidades). | Librería `.jar` (único módulo que requiere `mvn install`) | `com.aionemu.commons` |
| **AC-Login** | Autenticación de cuentas, RSA, control de acceso y sesiones. | Servidor independiente (clientes: `2106`, GameServer: `9014`) | `com.aionemu.loginserver` |
| **AC-Chat** | Gestión de canales y mensajería en tiempo real sobre **Netty**. | Servidor independiente (GameServer: `9021`) | `com.aionemu.chatserver` |
| **AC-Game** | Servidor principal del mundo, combate, IA, misiones, geodata (`GEO_MESHES`, 186 mapas) y eventos. | Servidor independiente (clientes: `7777`) | `com.aionemu.gameserver` |

> **Nota sobre `AL-EventEngine/`:** La carpeta `E:\ProyectoAion\AL-EventEngine\` es código externo de referencia no compilado por `AC-Game/pom.xml`. El motor de eventos activo en runtime vive dentro de `AC-Game/src/com/aionemu/gameserver/eventEngine/`.

### Diagrama de Dependencias y Conexiones

```text
                 ┌──────────────────────────────────┐
                 │   AC-Commons (Librería .jar)     │
                 └──────────────────────────────────┘
                    ▲             ▲              ▲
          (compila) │   (compila) │    (compila) │
            ┌───────┴───┐   ┌─────┴─────┐   ┌────┴──────┐
            │ AC-Login  │   │  AC-Chat  │   │  AC-Game  │
            └─────▲─────┘   └─────▲─────┘   └───────────┘
                  │               │               │
                  │  TCP (NIO)    │  TCP (Netty)  │
                  └───────┬───────┴───────────────┘
               (AC-Game se conecta como cliente a ambos)
```

---

## 2. Reglas Clave y Desambiguación

1. **Procesos JVM aislados (sin memoria compartida):** Aunque `AC-Login`, `AC-Game` y `AC-Chat` compilan contra `AC-Commons` y usan **MariaDB**, cada servidor corre en su propia JVM, instancia su propio pool (`DatabaseFactory` / **HikariCP**) y carga su propia carpeta `config/` vía `ConfigurableProcessor`.
2. **Clases homónimas (`LoginServer` y `ChatServer`):**
   - `com.aionemu.loginserver.LoginServer` y `com.aionemu.chatserver.ChatServer` son los `main` de sus servidores.
   - `com.aionemu.gameserver.network.loginserver.LoginServer` y `com.aionemu.gameserver.network.chatserver.ChatServer` son **singletons cliente dentro de `AC-Game`**.
3. **Dirección de red y prefijos (`CM_` vs `SM_`):**
   - `AC-Game` inicia la conexión TCP hacia `AC-Login` y `AC-Chat`.
   - `CM_` (*Client Message*) y `SM_` (*Server Message*) siempre son relativos al servidor receptor/emisor (`AC-Game` → `AC-Login`: `CM_GS_AUTH`, `CM_ACCOUNT_AUTH`; `AC-Login` → `AC-Game`: `SM_GS_AUTH_RESPONSE`, `SM_ACCOUNT_AUTH_RESPONSE`; igual con `AC-Chat`: `CM_CS_AUTH`, `CM_PLAYER_AUTH`, etc.).
4. **Pilas de red diferenciadas:** `AC-Game` y `AC-Login` usan `NioServer` de `AC-Commons`; `AC-Chat` usa **Netty**.
5. **Sin comunicación directa entre `AC-Login` y `AC-Chat`:** toda coordinación pasa por `AC-Game`.
6. **Compilación dinámica en `data/scripts/`:** Maven solo compila `src/`. Todo el código dentro de `AC-Game/data/scripts/` y `AC-Login/data/scripts/` (incluidos `MySQL5*DAO.java`, quests, AI2, instancias, comandos y zonas) se compila dinámicamente al arrancar mediante `ScriptManager`. Cualquier cambio de firma en clases base de `src/` romperá el arranque si no es 100 % compatible con `data/scripts/`.

---

## 3. Subsistemas Principales por Módulo

- **AC-Commons:** `ConfigurableProcessor` (`@Property`), `DatabaseFactory` (HikariCP + MariaDB), `DAOManager`, `NioServer`, `GlobalCallbackHelper` / `ObjectCallbackHelper`, `ThreadPoolManager`, `CronService`, `ScriptManager`, logging **SLF4J + Logback**.
- **AC-Login:** `LoginServer`, `AionAuthHandler`, `GsConnection`, `AccountController`, `AccountService`, `PlayerTransferService`, `BruteForceProtector`, `FloodProtector`, `BannedIpController`.
- **AC-Game:** `GameServer`, `DataManager`, `World`, `Player`, `Npc`, `QuestEngine`, `InstanceEngine`, `AI2Engine`, `SpawnEngine`, `ZoneService`, `GeoService` (`AC-Game/data/geo/`), `SiegeService`, `BrokerService`, `ExchangeService`, `AutoGroupService`, `eventEngine`.
- **AC-Chat:** `ChatServer`, `ChatChannels` (`LFG`, `TRADE`, `REGION`, `LANG`, `JOB`), pipelines Netty en `network/netty/`.
