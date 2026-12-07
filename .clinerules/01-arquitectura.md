# Arquitectura y Mapeo del Proyecto Aion Core (AC)

Este documento define la estructura modular, los paquetes Java, los protocolos de comunicación y las reglas de arquitectura del emulador **Aion Core (AC)** para servir como contexto base de desarrollo.

---

## 1. Visión General y Topología de Módulos

El ecosistema está compuesto por **5 módulos** escritos en Java (base de paquetes `com.aionemu.*`, con artefactos bajo el grupo `org.aionlightning`):

| Módulo | Rol en el sistema | Tipo de componente | Paquete raíz principal |
| :--- | :--- | :--- | :--- |
| **AC-Commons** | Núcleo técnico compartido (BD, red NIO, configuración, callbacks, utilidades). | Librería compilada (`.jar`) | `com.aionemu.commons` |
| **AC-Login** | Autenticación de cuentas, validación RSA, control de acceso y gestión de sesiones. | Proceso servidor independiente | `com.aionemu.loginserver` |
| **AC-Game** | Servidor principal con toda la lógica del mundo, combate, IA, misiones y jugadores. | Proceso servidor independiente | `com.aionemu.gameserver` |
| **AC-Chat** | Gestión de canales y mensajería en tiempo real entre jugadores. | Proceso servidor independiente | `com.aionemu.chatserver` |
| **AL-EventEngine** | Motor de eventos PvP y minijuegos personalizados (FFA, 1v1, Battlegrounds). | Extensión embebida en `AC-Game` | *(Integrado en `AC-Game`)* |

### Diagrama de Dependencias y Conexiones

```text
                 ┌──────────────────────────────────┐
                 │   AC-Commons (Librería .jar)     │
                 └──────────────────────────────────┘
                    ▲             ▲              ▲
          (compila) │   (compila) │    (compila) │
            ┌───────┴───┐   ┌─────┴─────┐   ┌────┴──────┐
            │ AC-Login  │   │  AC-Chat  │   │  AC-Game  │
            └─────▲─────┘   └─────▲─────┘   └─────┬─────┘
                  │               │               │
                  │  TCP (NIO)    │  TCP (Netty)  │ (inicializa)
                  └───────┬───────┴───────┐       │
                          │               │       ▼
               (AC-Game se conecta como   │ ┌──────────────────┐
                cliente a ambos servidores) │ │  AL-EventEngine  │
                                            └──────────────────┘
```

---

## 2. Reglas Clave y Desambiguación (Contexto Crítico)

Antes de modificar o generar código en este repositorio, respeta estas reglas de arquitectura:

1. **Procesos JVM aislados (sin memoria compartida):** Aunque `AC-Login`, `AC-Game` y `AC-Chat` compilan contra `AC-Commons` y apuntan a la misma base de datos MySQL, **cada servidor corre en su propia JVM**. Cada proceso instancia su propio pool de conexiones (`DatabaseFactory`) y carga su propia carpeta `config/` mediante `ConfigurableProcessor`.
2. **Clases homónimas (`LoginServer` y `ChatServer`):**
   - `com.aionemu.loginserver.LoginServer` y `com.aionemu.chatserver.ChatServer` son los puntos de entrada (`main`) de sus respectivos servidores.
   - `com.aionemu.gameserver.network.loginserver.LoginServer` y `com.aionemu.gameserver.network.chatserver.ChatServer` son **singletons clientes dentro de `AC-Game`** que gestionan la conexión saliente hacia los servidores de Login y Chat.
3. **Dirección de red y prefijos de paquetes (`CM_` vs. `SM_`):**
   - **Es `AC-Game` quien inicia la conexión TCP** hacia `AC-Login` y hacia `AC-Chat` (no al revés).
   - Los prefijos `CM_` (*Client Message* / entrante) y `SM_` (*Server Message* / saliente) siempre son relativos al servidor que recibe o envía el paquete. Por ello, los paquetes que `AC-Game` envía a `AC-Login` o `AC-Chat` llevan prefijo `CM_` (`CM_GS_AUTH`, `CM_CS_AUTH`), y las respuestas llevan prefijo `SM_` (`SM_GS_AUTH_RESPONSE`).
4. **Pilas de red diferenciadas:** `AC-Commons` provee el motor NIO propio (`NioServer`) utilizado por `AC-Game` y `AC-Login`. En cambio, **`AC-Chat` utiliza Netty** para su capa de red.
5. **Sin comunicación directa entre `AC-Login` y `AC-Chat`:** No existe enlace ni dependencia entre `AC-Login` y `AC-Chat`. Toda coordinación de estado de jugadores pasa por `AC-Game`.
6. **Ubicación de `AL-EventEngine`:** No es un demonio externo ni administra tareas de `AC-Login`. Es una extensión de eventos in-game inicializada desde `AC-Game` mediante `EventManager.getInstance().Init()`.
7. **Compilación en tiempo de ejecución (`data/scripts/`):** Maven (`pom.xml`) únicamente compila el código fuente bajo `src/`. Todo el código dentro de `AC-Game/data/scripts/` y `AC-Login/data/scripts/` (incluyendo las implementaciones `MySQL5*DAO.java`, handlers de misiones, IA de NPCs y comandos administrativos) se compila dinámicamente al arrancar el servidor mediante `ScriptService`. Cualquier cambio en las firmas de métodos (tipos de retorno o parámetros) de clases base en `src/` romperá el arranque del servidor si no se mantiene compatibilidad exacta con `data/scripts/`.
---

## 3. Detalle por Módulo

### 3.1 AC-Commons (Librería Base)

Provee la infraestructura común reutilizada por los módulos ejecutables:

- **Configuración (`com.aionemu.commons.configuration`):**
  - `ConfigurableProcessor.java`: Inyecta valores desde archivos `.properties` hacia campos anotados con `@Property`.
  - `PropertyTransformerFactory.java` y *Transformers*: Conversión automática de tipos (`int`, `boolean`, `String`, etc.) y soporte de valores por defecto.
- **Base de datos (`com.aionemu.commons.database`):**
  - `DatabaseFactory.java`: Administración del pool de conexiones JDBC (MySQL) respaldado por **HikariCP**.
  - `dao.DAOManager`: Registro y obtención centralizada de *Data Access Objects*.
- **Red (`com.aionemu.commons.network`):**
  - `NioServer.java`: Servidor TCP no bloqueante basado en Java NIO (utilizado por `AC-Game` y `AC-Login`).
  - `IPRange.java`: Validación y filtrado de rangos de direcciones IP.
- **Callbacks y Eventos Internos (`com.aionemu.commons.callbacks`):**
  - `GlobalCallbackHelper.java`, `ObjectCallbackHelper.java` y `CallbackPriorityComparator.java`: Sistema de suscripción y ejecución priorizada de callbacks globales o por instancia.
- **Hilos, Tareas y Utilidades (`com.aionemu.commons.utils`, `com.aionemu.commons.services`):**
  - `ThreadPoolManager.java`: Gestión base de pools de hilos (nota: `AC-Login` posee su propio wrapper en `com.aionemu.loginserver.utils.ThreadPoolManager`).
  - `CronService.java`: Planificación de tareas periódicas.
  - `XmlUtils.java`, `JAXBUtil.java`, `AEInfos.java`: Serialización/validación XML, diagnóstico del sistema y utilidades de versionado.
- **Logging:** Estandarizado mediante **SLF4J + Logback** en todos los módulos.

---

### 3.2 AC-Login (Servidor de Autenticación)

Gestiona el inicio de sesión del cliente Aion, la seguridad de acceso y el registro de servidores de juego activos.

- **Estructura de directorios:**
  - `src/com/aionemu/loginserver/` (raíz y `LoginServer.java`)
  - `src/com/aionemu/loginserver/network/` (protocolo con cliente Aion y con Game Servers)
  - `src/com/aionemu/loginserver/service/` (servicios de cuentas y transferencias)
  - `src/com/aionemu/loginserver/controller/` (lógica de negocio y seguridad)
  - `src/com/aionemu/loginserver/dao/` (acceso a datos de cuentas e IPs)
  - `data/scripts/` (scripts de configuración y base de datos)
- **Componentes principales:**
  - `LoginServer.java`: Punto de entrada; inicializa logging, `config/`, `DatabaseFactory`, `DAOManager`, `ThreadPoolManager`, `DeadLockDetector` y los listeners de red.
  - **Red Cliente Aion:** `AionAuthHandler`, `AionClientPacket` (ej. `CM_LOGIN` con credenciales cifradas en RSA), `AionServerPacket` (ej. `SM_LOGIN_OK`).
  - **Red Game Server:** `GsConnection`, `GsClientPacket`, `GsServerPacket`.
  - **Servicios y Controladores:** `AccountController`, `AccountService`, `PlayerTransferService` (coordinación de transferencias a nivel de cuenta).
  - **Seguridad:** `BruteForceProtector`, `FloodProtector`, `BannedIpController` (bloqueo por IP y validación de direcciones MAC).

---

### 3.3 AC-Game (Servidor Principal de Juego)

Contiene la simulación del mundo, entidades, combate y orquestación con el resto de servidores.

- **Clases de entrada y núcleo:**
  - `GameServer.java`: Punto de entrada; inicializa utilidades, carga datos estáticos mediante `DataManager`, arranca los motores de juego, abre conexiones hacia `AC-Login` y `AC-Chat`, e inicializa `AL-EventEngine`.
  - `DataManager.java`: Carga y indexación de plantillas XML/datos del juego.
  - `World.java`, `Player.java`, `Npc.java`: Representación en memoria del mundo y sus entidades activas.
- **Subsistemas principales:**
  - **Motores:** `QuestEngine` (misiones), `InstanceEngine` (mazmorras/instancias), `AI2Engine` (comportamiento de NPCs mediante `NpcAI2`), `SpawnEngine` (aparición de entidades).
  - **Servicios de juego:** `EventService`, `PlayerEventService`, `RewardService`, `SiegeService` (asedios), `BrokerService` (subastas/comercio), `WeddingService`, `AnnouncementService`.
  - **Mundo y física:** `ZoneService` (zonas y regiones), `GeoService` (geodata, terreno y colisiones).
  - **Jugadores:** `PlayerDAO`, `PlayerLimitService`, `PlayerTransferService` (serialización y aplicación de personajes transferidos en el lado del servidor de juego).
  - **Habilidades y Combate:** `Skill`, `SkillTemplate`, `Effect`, `ChainSkills`, `AttackType`, `HitType`, `SpellStatus`, `EffectResult`.
- **Conectores externos (ubicados dentro de `AC-Game`):**
  - `com.aionemu.gameserver.network.loginserver.LoginServer`: Gestiona el enlace con `AC-Login` (referencia aproximada: `GameServer.java`, líneas ~205-206).
  - `com.aionemu.gameserver.network.chatserver.ChatServer`: Gestiona el enlace con `AC-Chat` (referencia aproximada: `GameServer.java`, líneas ~205-206).
  - `GameConnectionFactoryImpl`: Fábrica de conexiones de clientes de juego sobre `NioServer`.

---

### 3.4 AC-Chat (Servidor de Chat)

Gestiona los canales de comunicación y la mensajería en tiempo real mediante **Netty**.

- **Estructura de directorios:**
  - `src/com/aionemu/chatserver/common/`
  - `src/com/aionemu/chatserver/configs/` (`Config.java`: IPs/puertos de cliente y GS, contraseña de enlace con GS, idioma y logging)
  - `src/com/aionemu/chatserver/model/` (modelos de canales y mensajes)
  - `src/com/aionemu/chatserver/network/aion/` (protocolo binario hacia el cliente Aion)
  - `src/com/aionemu/chatserver/network/gameserver/` (protocolo de control con `AC-Game`)
  - `src/com/aionemu/chatserver/network/netty/` (pipelines y codecs TCP no bloqueantes)
- **Componentes clave:**
  - `ChatServer.java`: Punto de entrada; inicializa configuración, fábrica de IDs (`IDFactory`), servicio de juegos, servicio de difusión (*broadcast*), servicio principal de chat y servicio de reinicio.
  - `ChatChannels.java`: Administra canales dinámicos por categoría: **LFG** (búsqueda de grupo), **TRADE** (comercio), **REGION** (mapa/zona), **LANG** (idioma) y **JOB** (clase/género).

---

### 3.5 AL-EventEngine (Motor de Eventos Embebido)

- **Integración:** Forma parte del árbol de ejecución de `AC-Game` y se arranca durante su inicialización mediante `EventManager.getInstance().Init()` (referencia aproximada: `GameServer.java`, línea ~324).
- **Funcionalidad:** Implementa modos competitivos y eventos automatizados dentro del mundo del juego, incluyendo **FFA** (*Free For All*), **OneVsOne** (duelos 1v1), **Battlegrounds** (campos de batalla) y otros eventos PvP.

---

## 4. Protocolos y Flujos de Comunicación

### 4.1 Paquetes entre `AC-Game` y `AC-Login`

| Dirección | Paquete | Propósito |
| :--- | :--- | :--- |
| `AC-Game` → `AC-Login` | `CM_GS_AUTH` | Registro y autenticación del Game Server ante el Login Server. |
| `AC-Login` → `AC-Game` | `SM_GS_AUTH_RESPONSE` | Confirmación o rechazo del registro del Game Server. |
| `AC-Game` → `AC-Login` | `CM_ACCOUNT_AUTH` | Validación de la sesión de cuenta del jugador que intenta entrar al mundo. |
| `AC-Login` → `AC-Game` | `SM_ACCOUNT_AUTH_RESPONSE` | Respuesta con los datos/permisos de la cuenta autenticada. |
| `AC-Game` → `AC-Login` | `CM_ACCOUNT_DISCONNECTED` | Notificación de cierre de sesión del jugador en el Game Server. |
| `AC-Game` → `AC-Login` | `CM_ACCOUNT_LIST` | Sincronización de cuentas activas conectadas al Game Server. |
| `AC-Login` → `AC-Game` | `SM_PTRANSFER_RESPONSE` | Autorización/respuesta en procesos de transferencia de personajes. |

### 4.2 Paquetes entre `AC-Game` y `AC-Chat`

| Dirección | Paquete | Propósito |
| :--- | :--- | :--- |
| `AC-Game` → `AC-Chat` | `CM_CS_AUTH` | Autenticación del Game Server ante el Chat Server (ID de servidor y contraseña). |
| `AC-Chat` → `AC-Game` | `SM_GS_AUTH_RESPONSE` | Confirmación de enlace entre ambos servidores. |
| `AC-Game` → `AC-Chat` | `CM_PLAYER_AUTH` | Solicitud de registro/token de sesión de chat para un jugador conectado. |
| `AC-Chat` → `AC-Game` | `SM_PLAYER_AUTH_RESPONSE` | Credenciales/confirmación de sesión de chat para el cliente. |
| `AC-Game` → `AC-Chat` | `CM_PLAYER_LOGOUT` | Desconexión del jugador del sistema de chat. |
| `AC-Game` → `AC-Chat` | `CM_PLAYER_GAG` | Aplicación de silencio (*gag*/mute) a un jugador desde el servidor de juego. |

### 4.3 Secuencia Operativa del Ecosistema

1. **Arranque de infraestructura:**
   1. Se inicia `AC-Login` y abre escucha para clientes Aion y Game Servers.
   2. Se inicia `AC-Chat` y levanta sus listeners Netty para Game Servers y clientes de chat.
   3. Se inicia `AC-Game`, carga `DataManager`, se conecta como cliente a `AC-Login` (`CM_GS_AUTH`) y a `AC-Chat` (`CM_CS_AUTH`), e inicializa `AL-EventEngine` (`EventManager.getInstance().Init()`).
2. **Entrada de un jugador al juego:**
   1. El cliente Aion envía `CM_LOGIN` (RSA) a `AC-Login`; si es válido, recibe `SM_LOGIN_OK` y la lista de servidores.
   2. Al seleccionar el servidor, el cliente se conecta a `AC-Game` (`NioServer`), que valida la sesión contra `AC-Login` (`CM_ACCOUNT_AUTH` / `SM_ACCOUNT_AUTH_RESPONSE`).
   3. `AC-Game` registra al jugador en `AC-Chat` (`CM_PLAYER_AUTH` / `SM_PLAYER_AUTH_RESPONSE`) para habilitar los canales de chat en tiempo real.