# Guía de implementación: recuperación automática del bloqueo USB-serial del K150

> **Versión base analizada:** `v2.9.16` (`6bbd4b3`, 29/12/2026)  
> **Ámbito:** programador **K150 original/Kitsrus-Micropro** y **clones compatibles** (PCB v3, firmware clon P18A) con cualquier puente USB-UART soportado: **PL2303/PL2303HX**, **CH340**, **CP210x** y **FTDI/clones FTDI**.  
> **Estado:** documento de diseño e implementación. No modifica todavía el código de la app.

---

## 1. Resumen ejecutivo

El fallo reportado (“no detecta chips” / el puerto USB no deja de recibir datos / el chip no llega a confirmarse) **no es un fallo del chip ni de la base de datos de PICs**. Es un **bloqueo de la sesión USB-serial con el programador K150**:

1. La app abre el `UsbSerialPort` y crea un `ProtocoloP18A`.
2. En algún momento la comunicación se desincroniza o el puerto queda recibiendo basura de forma continua.
3. `v2.9.16` ya evita el bucle infinito en `clearBuffer()` (límite de 64 KB / 250 ms), mueve la inicialización del chip fuera del hilo de UI y bloquea los botones hasta confirmar el chip, **pero no recupera el puerto**: mantiene abierta la misma sesión USB y el mismo `ProtocoloP18A`.
4. Ante cualquier fallo posterior, `MainActivity` deshabilita los botones y el usuario solo puede desconectar/reconectar o reiniciar la app/teléfono.

La solución real es una **recuperación automática de sesión** en `UsbConnectionManager`:

- detectar fallos de transporte en la capa de protocolo;
- **cerrar el puerto sin enviar comandos** (no llamar a `resetearComandos()` ni `clearBuffer()` sobre un puerto colgado);
- liberar `UsbSerialPort` / `UsbDeviceConnection` y descartar el `ProtocoloP18A` viejo;
- reabrir el mismo dispositivo USB (mismos VID/PID/deviceId), esperar un asentamiento y ejecutar de nuevo la sincronización por software `0x01 -> 'Q'`, `'P' -> 'P'`;
- reinicializar el chip seleccionado antes de habilitar operaciones;
- reintentar con retroceso acotado y, si se agota, mostrar un mensaje claro de **fallback físico**.

**Límite importante:** el software no puede recuperar todos los fallos. Si el firmware del PIC16F628A del K150 quedó colgado o el controlador USB/OTG del teléfono se bloqueó, cerrar y reabrir el puerto no basta: hará falta desconectar/conectar el K150 (cortar VBUS) y, en el peor caso, reiniciar el teléfono. La solución debe distinguir ambos casos y no prometer que el reinicio nunca sea necesario.

---

## 2. Síntoma y causa raíz

### 2.1 Qué se observa

- Al conectar el K150, la app muestra conexión USB pero el chip seleccionado no termina de confirmarse (`chipReady = false`, botones de lectura/borrado/programación deshabilitados).
- En logs puede aparecer `Timeout leyendo bytes...`, respuestas inesperadas (`Q`/`P`/`I`), `Error I/O...`, o el nuevo mensaje de `v2.9.16`: **`El puerto USB no deja de recibir datos`**.
- La app pide reconectar el dispositivo o reiniciar; volver a pulsar “Conectar” no siempre recupera porque el `UsbSerialPort` y/o el estado del firmware del K150 siguen bloqueados.

### 2.2 Diferencia entre `v2.9.15` y `v2.9.16`

| Aspecto | `v2.9.15` y anteriores | `v2.9.16` (`6bbd4b3`) |
|---|---|---|
| Limpieza de búfer | `clearBuffer()` podía quedar en bucle infinito si el adaptador emitía datos continuamente | Bucle acotado a **64 KB / 250 ms**; lanza `UsbCommunicationException("El puerto USB no deja de recibir datos")` |
| Inicialización del chip | Podía ejecutarse desde el flujo de UI | `ChipInitializer` ejecuta en el ejecutor serial único (`K150-USB`) y usa generaciones para descartar selecciones viejas |
| Estado de la UI | Botones podían quedar habilitados antes de confirmar chip | `chipReady` obliga a que el K150 confirme el chip antes de habilitar operaciones |
| Recuperación del puerto | No existía | **Tampoco existe**: un fallo deja la misma sesión abierta; `cleanupConnection()` incluso intenta `resetearComandos()` antes de cerrar |

Conclusión: `v2.9.16` cambia la **manifestación** del bloqueo (evita cuelgues infinitos y la UI colgada), pero no la **causa**: falta cerrar y reconstruir la sesión USB-serial.

### 2.3 Causa raíz técnica

La sesión de comunicación con el K150 es un recurso con estado:

- `UsbSerialPort` abierto sobre una `UsbDeviceConnection`;
- parámetros 19200 8N1 configurados en cada apertura;
- `ProtocoloP18A` con una cola `bytesPendientes` propia;
- firmware P18A del PIC16F628A en un estado interno (esperando comando, mitad de transferencia, salida continua de datos, etc.).

Cuando una operación falla a medias (timeout, trama corrupta, lectura continua, respuesta inesperada o desconexión), **la app no invalida ni reconstruye esos objetos**. `UsbConnectionManager` mantiene `protocolo` y `usbSerialPort`, `PicProgrammingManager`/`CalibracionManager` conservan referencias al protocolo antiguo y `MainActivity` solo deshabilita botones. En consecuencia:

- los bytes residuales o el flujo continuo siguen contaminando cada intento;
- la cola `bytesPendientes` puede quedar desincronizada;
- el firmware del K150 puede seguir atrapado en una subrutina;
- los comandos nuevos se envían sobre un puerto que ya no responde.

---

## 3. Evidencia en commits anteriores

Investigación del historial del repositorio (rama `main`):

| Commit | Fecha | Hallazgo | Implicación para la solución |
|---|---|---|---|
| `c5b7d1b` | 2026-09-20 | `sincronizacion_protocolo_k150_android.md`: la app usa resincronización por software `0x01 -> 'Q'`, `'P' -> 'P'`; el reset por `DTR/MCLR` no es fiable en clones PL2303HX/CH340 y el Power-up `'B\x03'` se pierde antes de abrir el puerto | La recuperación **no debe basarse en DTR/MCLR ni en esperar `'B\x03'`**. Al reabrir, usar la misma secuencia de software `0x01 -> 'Q' -> 'P' -> 'P'` |
| `37d17dc` | 2026-10-07 | Certificación en hardware real: K150 placa PCB v3 **compatible/clon**, PL2303, PIC16F628A; el blank check nativo del clon puede dar respuestas no deterministas y se usa lectura comparativa como fallback | La recuperación debe servir para **original y clon**. No asumir que comandos opcionales (p. ej. blank check nativo o cmd 21) funcionan igual en clones |
| `2955540` | 2026-10-10 | Blank check dual/fallback y diagnóstico de hardware K150 | Después de recuperar la sesión, la verificación debe seguir usando el fallback existente para clones; no convertir un fallo de comando opcional en un fallo de enlace |
| `7ec9a84` | 2026-10-10 | Autodetección de chip por Device ID y botón USB en la toolbar | Tras recuperar, se debe re-verificar el chip seleccionado por Device ID / sonda de zócalo; no reutilizar el estado `chipReady` anterior |
| `fe96323` | 2026-10-10 | Sensores ZIF (cmd 18/19), reconexión y saneamiento de respuestas de clones: `obtenerProtocoloDelProgramador()` trata respuestas no ASCII/`0xFF` como `(Firmware Compatible)` | La detección de fallo de enlace debe ocurrir en la capa de transporte, no confundir “respuesta rara de clon en comando opcional” con puerto colgado |
| `5d1c82e` | 2026-10-16 | Corrige borrado/reprogramación tras editar HEX: antes de borrar o programar hay que ejecutar `iniciarVariablesDeProgramacion(chip)` (Cmd 3) | Después de recuperar el puerto hay que **reinicializar el chip** (Cmd 3) antes de cualquier operación; no basta con reconectar el USB |
| `a663f39` / `7a0a0f7` | 2026-11-04 | `MIN_READ_BUFFER_SIZE = 3`, cola FIFO `bytesPendientes`, `readDisponible()` y envoltura de excepciones de drivers; corrige `IllegalArgumentException: Read buffer too small` en **FTDI y clones FTDI**; notas `v2.9.7` confirman soporte Prolific/FTDI/CH340/CP2102 | La reapertura debe crear un **`ProtocoloP18A` nuevo** (cola `bytesPendientes` vacía) y conservar los buffers mínimos de 3 bytes y el manejo de excepciones de driver |
| `6bbd4b3` | 2026-12-29 | `v2.9.16`: `clearBuffer()` acotado, `ChipInitializer`, ejecutor serial único para inicialización/consulta de modelo/desconexión y bloqueo por `chipReady` | Es la base directa a extender. Sus límites: el ejecutor serial puede quedar ocupado por una tarea atascada; `cleanupConnection()` llama a `resetearComandos()`; las operaciones de programación no pasan por ese ejecutor; `ChipInitializer` solo devuelve `boolean` |
| `864eb3c` | 2026-10-16 | Endurecimiento de recursos USB/ProPass (`UsbDeviceConnection` nula, etc.) | Mantener cierre/null-check idempotente al liberar la sesión |

### 3.1 Reglas que se derivan del historial

1. **No usar DTR/MCLR, no esperar Power-up `'B\x03'`, no asumir PIC original.**
2. **No depender de comandos opcionales** (cmd 21, blank check nativo) para decidir si el enlace está sano.
3. **Conservar el blindaje FTDI** (`MIN_READ_BUFFER_SIZE >= 3`, cola de pendientes, `readDisponible`, timeouts acotados).
4. **Reinicializar el chip después de recuperar** (Cmd 3) y no reutilizar `chipReady`.
5. **Un fallo de transporte debe cerrar y reconstruir la sesión**, no reintentar sobre el mismo puerto.

---

## 4. Alcance hardware: original vs clones

### 4.1 Programador K150

| Elemento | K150 original / Micropro / Kitsrus | K150 compatible / clon (p. ej. PCB v3) |
|---|---|---|
| Cerebro | PIC16F628A con firmware P18A original, identificador `0x03` | PIC16F628A o compatible con firmware clon P18A |
| Respuesta a comandos | Implementa los comandos esperados por la app | Puede devolver `0xFF` o bytes no ASCII en comandos opcionales como el 21; `obtenerProtocoloDelProgramador()` lo muestra como `(Firmware Compatible)` |
| Blank check nativo | Normalmente fiable | Puede ser inconsistente; se usa lectura comparativa como fallback (`verificarBorradoCompleto`) |
| Sensores ZIF (cmd 18/19) | Soportados si el firmware los implementa | Pueden no estar implementados o responder distinto; la sonda debe seguir siendo no bloqueante y tolerante a fallos |
| Recuperación de enlace | Cerrar/reabrir USB y resincronizar por software | Igual, **sin asumir comandos opcionales**; si el firmware clon quedó atrapado, el cierre USB no reinicia el PIC16F628A |

**Qué debe hacer la recuperación en ambos casos:**

- tratar el dispositivo como “K150 genérico” a nivel de enlace;
- no exigir que `obtenerProtocoloDelProgramador()` o blank check nativo respondan para considerar la sesión recuperada;
- usar como señal de enlace sano el handshake `0x01 -> 'Q'` y `'P' -> 'P'` (o `'P'` directo ya en jump table, como ya hace `Protocolo.iniciarProtocolo()`);
- tras recuperar, dejar que el flujo existente de inicialización del chip y su fallback de clon hagan su trabajo.

### 4.2 Puentes USB-UART

| Puente | VID/PID típicos | Particularidades relevantes |
|---|---|---|
| Prolific PL2303 / PL2303HX / HXD / GC | `067b:2303`, `067b:23a3`, etc. | El más común en K150; en clones el control DTR no genera reset fiable en MCLR. Reabrir el puerto tras un fallo puede requerir 300–500 ms de asentamiento |
| CH340 / CH341 | `1a86:7523` | Sin DTR fiable para reset; el firmware clon puede dejar de responder hasta cortar alimentación del K150 |
| Silicon Labs CP2102/CP210x | `10c4:ea60`, etc. | Abrir/cerrar normalmente limpio; mantener 19200 8N1 y los timeouts |
| FTDI / FT232 / clones FTDI | `0403:6001`, etc. | El driver antepone 2 bytes de cabecera; exige buffers ≥ 3 bytes (`MIN_READ_BUFFER_SIZE`), cola `bytesPendientes` y envolver `RuntimeException` del driver. Un clon FTDI puede tardar en reenumerar |

La librería es `usb-serial-for-android 3.12.0` (`com.github.mik3y`) y `device_filter.xml` ya declara filtros para FTDI, CP210x, PL2303x y CH340. La recuperación debe ser **agnóstica al puente**:

- usar solo la API `UsbSerialPort`/`UsbManager`;
- reaplicar `setParameters(19200, 8, STOPBITS_1, PARITY_NONE)` en cada apertura;
- no asumir que el puente conserva buffers entre sesiones (el `ProtocoloP18A` nuevo debe tener su propia cola);
- no usar `DTR`/`RTS` como mecanismo de reset;
- si el puente es un clon desconocido que `getDefaultProber()` no reconoce, no hay recuperación automática posible: registrar VID/PID y mostrar mensaje de hardware no soportado.

### 4.3 Dispositivos Android / OTG

- Al desconectar el cable, Android envía `ACTION_USB_DEVICE_DETACHED`: cerrar el puerto de inmediato **sin intentar escribir**. Ya existe `cleanupDisconnectedDevice()`; usarlo también desde el flujo de recuperación.
- Al reconectar, registrar y atender `ACTION_USB_DEVICE_ATTACHED` (además de `ACTION_USB_PERMISSION`) para permitir reconexión sin que el usuario pulse el botón, y comprobar `EXTRA_PERMISSION_GRANTED` y el dispositivo concreto antes de abrir.
- Si el permiso se denegó o se revocó, no entrar en bucle de reapertura: pedir permiso una vez y esperar el broadcast.
- Si el teléfono o el controlador OTG se cuelga a nivel de kernel/driver, la app no puede resolverlo; ese es el caso de fallback físico.

---

## 5. Arquitectura actual y huecos a cerrar

### 5.1 Archivos clave

| Archivo | Comportamiento actual | Problema para la recuperación |
|---|---|---|
| `app/src/main/java/com/diamon/nucleo/Protocolo.java` | `clearBuffer()` acotado; `readBytes()`, `readDisponible()`, `bytesPendientes`, `iniciarProtocolo()` con 5 intentos; `resetearComandos()` envía comando 0 | No registra el fallo de enlace para que la capa superior sepa que debe reconstruir sesión. `readBytes()` itera hasta timeout; un puerto que devuelve datos continuamente puede consumir tiempo/bytes antes de fallar |
| `app/src/main/java/com/diamon/protocolo/ProtocoloP18A.java` | `iniciarVariablesDeProgramacion()` llama `clearBuffer()` y devuelve `false` si falla; muchos métodos capturan `UsbCommunicationException` y devuelven `false`/cadena vacía; comandos opcionales saneados para clones | El fallo de transporte se pierde como un simple `false`; `ChipInitializer` no distingue “chip mal configurado/ausente” de “puerto USB roto”. `resetearComandos()` puede intentar E/S sobre un puerto colgado |
| `app/src/main/java/com/diamon/managers/UsbConnectionManager.java` | `openDevice()` abre, configura, crea `ProtocoloP18A`, llama `iniciarProtocolo()` y publica `onConnected()`; si falla limpia y notifica. `cleanupConnection()` llama `resetearComandos()` antes de cerrar. `connect()` reescanea y usa el primer driver. `serial` es un `ExecutorService` de un hilo | No hay estado de recuperación ni reintento automático. `cleanupConnection()` puede bloquearse/demorar enviando comandos a un puerto enfermo. No se guarda `UsbDeviceConnection` ni se cierra de forma explícita/segura. Solo se atiende `ACTION_USB_PERMISSION` y `DETACHED`; el permiso no valida `EXTRA_PERMISSION_GRANTED` ni el dispositivo solicitado. Varias operaciones no pasan por `serial` |
| `app/src/main/java/com/diamon/managers/ChipInitializer.java` | Usa generación para descartar selecciones viejas; captura `ChipConfigurationException | RuntimeException` y devuelve `boolean` | Si la tarea queda atrapada dentro de una lectura/limpieza del puerto, el ejecutor serial único queda ocupado y las tareas siguientes esperan. No informa si el fallo fue de transporte o de configuración del chip |
| `app/src/main/java/com/diamon/pic/MainActivity.java` | `onConnected()` actualiza `programmingManager`/`calibracionManager` con el protocolo actual y llama `initializeSelectedChip()`; `onConnectionError()` deja `chipReady=false` y botones deshabilitados; las operaciones se lanzan en hilos `new Thread(...)` | No hay recuperación automática tras error. Al reemplazar el protocolo en una recuperación, los managers conservarían la referencia vieja si no se actualizan. Las operaciones de usuario pueden solaparse con la inicialización/recuperación |
| `app/src/main/java/com/diamon/managers/PicProgrammingManager.java`, `CalibracionManager.java`, `DiagnosticoHardwareManager.java` | Llaman directamente a `ProtocoloP18A` desde hilos creados en `MainActivity` | No están serializados con el ejecutor `K150-USB`; una operación en curso puede competir con `initializeChip()`, `readModel()` o con el cierre de recuperación |
| `app/src/main/java/com/diamon/excepciones/UsbCommunicationException.java` | Tiene códigos (`TIMEOUT_LECTURA`, `RESPUESTA_INESPERADA`, `CONEXION_PERDIDA`, etc.) y sugerencias | La sugerencia de `CONEXION_PERDIDA` dice “Reconectar el dispositivo USB y reiniciar la aplicación”; debe reflejar la recuperación automática y el fallback físico real |
| `app/src/main/res/xml/device_filter.xml` | Filtros de FTDI, CP210x, PL2303x y CH340 | Mantener; la recuperación debe reutilizar los mismos drivers y no asumir un puente concreto |
| `sincronizacion_protocolo_k150_android.md`, `REPORTE_VALIDACION_HARDWARE_PIC16F628A.md`, `GUIA_PRUEBAS_HARDWARE_REAL_K150.md` | Documentan sincronización por software, validación real y topología PL2303/K150 clon | Base para criterios de aceptación y pruebas de hardware |

### 5.2 Huecos concretos (checklist de ingeniería)

1. **G1 — Sin reapertura:** ante un fallo de transporte no se cierra ni se reabre el puerto.
2. **G2 — Limpieza peligrosa:** `cleanupConnection()` envía `resetearComandos()` (comando 0) al puerto antes de cerrarlo; en un puerto atascado esto puede tardar o colgar. En la ruta de error debe cerrar directamente sin E/S.
3. **G3 — Serialización incompleta:** `serial` solo cubre apertura, `initializeChip`, `readModel`, desconexión; las operaciones de programación/lectura/borrado/calibración/diagnóstico van por hilos propios.
4. **G4 — Fallo de transporte invisible:** los métodos de `ProtocoloP18A` devuelven `false`/`""` tanto por una respuesta de chip como por un timeout USB; `ChipInitializer` solo recibe `boolean`.
5. **G5 — Sin reinicio del chip tras reconectar:** no se vuelve a ejecutar `iniciarVariablesDeProgramacion(chip)` (Cmd 3) ni se recalcula `chipReady`.
6. **G6 — UI terminal:** `onConnectionError` deshabilita botones y deja al usuario sin opción salvo reconectar; no hay estado “Recuperando…” ni reintento manual/automático.
7. **G7 — Permisos/eventos incompletos:** no se atiende `ACTION_USB_DEVICE_ATTACHED`; el receptor de permiso no verifica `EXTRA_PERMISSION_GRANTED` ni que el dispositivo sea el solicitado; `connect()` usa el primer driver encontrado.
8. **G8 — Sin presupuesto de reintentos:** no hay límite, backoff ni reset del contador; un fallo permanente podría convertirse en bucle.
9. **G9 — Ejecutor secuestrado:** si una lectura del driver se queda bloqueada dentro del hilo `K150-USB`, cualquier tarea de recuperación encolada en el mismo ejecutor nunca corre; además las tareas viejas pueden seguir vivas tras la reconexión.

---

## 6. Diseño de la solución

### 6.1 Principios

- **La sesión USB es propiedad exclusiva de `UsbConnectionManager`.** Ningún manager debe usar un `ProtocoloP18A` obtenido antes de una recuperación.
- **Toda operación de E/S pasa por un único carril serializado por sesión.** Las operaciones de usuario (leer, borrar, programar, blank check, calibración, diagnóstico, detectar chip) se ejecutan como tareas de ese carril, igual que `openDevice`, `initializeChip` y `readModel`.
- **Ante error de transporte, reconstruir; nunca “reintentar sobre el mismo puerto”.**
- **Cerrar primero, sin E/S.** El cierre de emergencia no envía `resetearComandos()`, `clearBuffer()`, `write()` ni lee respuestas.
- **Reabrir el mismo dispositivo**, no “el primer driver de la lista”.
- **Recuperación automática acotada** (máximo de intentos/tiempo) y **fallback físico explícito**.
- **No repetir automáticamente operaciones destructivas interrumpidas** (borrado, programación, fuses, calibración): el usuario debe repetirlas tras confirmar el chip.
- **No depender de DTR/MCLR ni del Power-up `'B\x03'`.**

### 6.2 Máquina de estados de la sesión

Añadir en `UsbConnectionManager` un estado explícito y un contador de generación de sesión:

```java
public enum EstadoConexion {
    DESCONECTADO,
    CONECTANDO,
    LISTO,
    RECUPERANDO,
    ERROR_HARDWARE
}
```

Transiciones principales:

```text
DESCONECTADO --connect/attach/permiso--> CONECTANDO
CONECTANDO --openDevice+iniciarProtocolo OK--> LISTO
CONECTANDO --fallo recuperable--> RECUPERANDO (si hay dispositivo/permiso)
CONECTANDO --fallo no recuperable/agotado--> ERROR_HARDWARE
LISTO --fallo de transporte--> RECUPERANDO
LISTO --disconnect/detach--> DESCONECTADO
RECUPERANDO --reapertura+iniciarProtocolo OK--> LISTO (reinit chip)
RECUPERANDO --agotado--> ERROR_HARDWARE
RECUPERANDO --detach--> DESCONECTADO
ERROR_HARDWARE --connect manual/attach--> CONECTANDO
```

- Cada sesión tiene un `long sessionGeneration` creciente. Las tareas y callbacks capturan su generación; si ya no coincide, se descartan sin tocar la UI.
- `isConnected()` solo devuelve `true` en `LISTO` con `protocolo != null` y `!released && !disconnecting`.
- `protocolo`, `usbSerialPort`, `usbDriver` y la referencia de dispositivo se publican de forma segura (`volatile` o bajo lock).

### 6.3 Detección del fallo de transporte

No hacer que la recuperación dependa de revisar cada valor de retorno booleano de `ProtocoloP18A`. Centralizar la señal en `Protocolo` (capa baja), donde realmente se originan los errores:

Añadir en `Protocolo.java`:

```java
public enum FalloEnlace {
    TIMEOUT,
    E_IO,
    DRIVER,
    RESPUESTA_INESPERADA,
    CONEXION_PERDIDA,
    BUFFER_CONTINUO
}
```

- Registrar el último fallo en `clearBuffer()`, `readBytes()`, `readDisponible()`, `enviarComandoOpcode()` (fallo de `'Q'`/`'P'` o `expectResponse`) y en las escrituras cuando ocurra `IOException`, `RuntimeException` del driver, timeout, EOF/desconexión o el límite de `clearBuffer()` (64 KB/250 ms).
- Exponer un callback opcional `Consumer<FalloEnlace>` o un método `consumirUltimoFalloEnlace()`.
- **No** marcar como fallo de enlace un resultado de comando opcional del clon (por ejemplo cmd 21 devolviendo `0xFF` y siendo saneado a `(Firmware Compatible)`), ni un `N` de configuración de chip que llegó íntegro por una trama válida. Solo los errores de framing/timeout/IO/flujo continuo son fallo de enlace.
- En `iniciarProtocolo()`, mantener la sincronización `0x01 -> 'Q'`, `'P' -> 'P'` y el fallback `'P' -> 'P'`; si los 5 intentos fallan, es fallo recuperable de enlace (si el dispositivo sigue presente) y se pasa a `RECUPERANDO`.

Alternativa mínima si no se quiere tocar el callback: después de cada operación, `UsbConnectionManager` consulta `protocolo.consumirUltimoFalloEnlace()` y, si hay fallo, programa la recuperación. El callback permite detectar también fallos dentro de métodos que capturan la excepción internamente.

### 6.4 Algoritmo de recuperación automática

La recuperación debe ejecutarse en un **hilo/ejecutor de control distinto del carril serial**, para poder cerrar el puerto aunque el hilo serial esté esperando una lectura:

```java
private synchronized void solicitarRecuperacion(FalloEnlace motivo) {
    if (released || disconnecting) return;
    if (estado == EstadoConexion.RECUPERANDO || estado == EstadoConexion.ERROR_HARDWARE) return;
    estado = EstadoConexion.RECUPERANDO;
    long gen = ++sessionGeneration;
    initializer.cancel();              // invalida selección de chip en curso
    notificarRecuperando(gen, motivo); // UI: chipReady=false, botones deshabilitados
    recoveryExecutor.execute(() -> recuperarSesion(gen, motivo));
}
```

Pasos de `recuperarSesion(gen, motivo)`:

1. **Comprobar precondiciones**
   - Si `released` o `disconnecting`, abortar.
   - Localizar el `UsbDevice` activo (guardado al abrir) mediante `usbManager.getDeviceList()` por `deviceId` y VID/PID. Si ya no está (desconexión física), pasar a `DESCONECTADO`, notificar `onDisconnected()` y esperar `ACTION_USB_DEVICE_ATTACHED`/botón manual; no reintentar sobre un dispositivo ausente.
   - Si no hay permiso, solicitarlo (con `PendingIntent` y verificación posterior en el broadcast) y salir de `RECUPERANDO` sin bucle.

2. **Cerrar la sesión anterior sin E/S**
   - Invalidar `protocolo` actual y cualquier tarea pendiente (generación).
   - Llamar a `closeSessionQuietly()`: cierra `usbSerialPort` (y la `UsbDeviceConnection` asociada si se guarda explícitamente) con `try/catch`, anula referencias, limpia `drivers`/driver activo y **no llama** a `resetearComandos()` ni `clearBuffer()` ni `write()`.
   - Si el hilo serial de la sesión vieja sigue ocupado en una lectura bloqueada:
     - cerrar el puerto desde este hilo de control suele desbloquear la lectura (el driver devuelve error/EOF);
     - esperar un tiempo acotado (p. ej. 1–1,5 s) a que termine la tarea en curso;
     - si no termina, **abandonar ese ejecutor** (no reutilizar su hilo) y crear un ejecutor serial nuevo para la sesión; el hilo viejo queda aislado con referencias al puerto ya cerrado. Limitar el número de ejecutores abandonados (si se supera, pasar a `ERROR_HARDWARE`).
   - No mantener nunca dos `UsbSerialPort` abiertos sobre el mismo dispositivo.

3. **Esperar asentamiento y reabrir**
   - Esperar `300–500 ms` (configurable; algunos clones FTDI/PL2303 tardan en reenumerar). No bloquear el hilo principal.
   - Re-enumerar con `UsbSerialProber.getDefaultProber().findAllDrivers(usbManager)` y seleccionar el driver cuyo `UsbDevice` coincida con el dispositivo original (deviceId + VID/PID); si no se encuentra, fallo recuperable para el siguiente intento.
   - `UsbManager.openDevice(device)`, comprobar `null`; `port = driver.getPorts().get(0)`; `port.open(connection)`; `port.setParameters(19200, 8, STOPBITS_1, PARITY_NONE)`.
   - Crear **una instancia nueva** de `ProtocoloP18A(context, port, tipoProtocolo)` (cola `bytesPendientes` vacía) y llamar `iniciarProtocolo()`.
   - Verificar que la generación sigue siendo la actual y que no hubo `detach`.

4. **Publicar y avisar**
   - Si `iniciarProtocolo()` devuelve `true`: guardar `protocolo` y referencias, pasar a `LISTO`, resetear contador de intentos y notificar `onRecovered()`/`onConnected()` (según diseño de la interfaz) para que la UI actualice managers y reinicialice el chip.
   - Si falla: cerrar de nuevo sin E/S e ir al paso 5.

5. **Reintentos con backoff**
   - `MAX_RECOVERY_ATTEMPTS = 3` (configurable).
   - Esperas entre intentos: p. ej. `250 ms`, `600 ms`, `1200 ms` (más el asentamiento de cada apertura).
   - Cada intento debe tener presupuesto acotado: `iniciarProtocolo()` ya está acotado a 5 intentos con esperas de 80–400 ms; `clearBuffer()` a 250 ms/64 KB; no añadir bucles infinitos.
   - Si se agotan los intentos o el fallo es no recuperable (`openDevice == null` persistente, dispositivo ausente, permiso denegado, driver no reconocido):
     - liberar todo con `closeSessionQuietly()`;
     - pasar a `ERROR_HARDWARE`;
     - notificar `onConnectionError(...)` con mensaje de fallback físico;
     - no seguir reintentando en segundo plano hasta que el usuario pulse “Conectar” o llegue `ACTION_USB_DEVICE_ATTACHED`.

6. **Reset del contador**
   - Reiniciar `recoveryAttempts = 0` cuando el usuario conecta manualmente, cuando se recupera con éxito y, opcionalmente, tras un periodo estable sin fallos (p. ej. 30 s) o tras una operación de usuario completada correctamente.

### 6.5 Serialización de todas las operaciones

Actualmente `PicProgrammingManager`, `CalibracionManager` y `DiagnosticoHardwareManager` reciben `ProtocoloP18A` y lo usan directamente en hilos creados por `MainActivity`. Eso rompe la recuperación: una operación podría estar usando el puerto mientras el hilo de control intenta cerrarlo.

Diseño recomendado:

- `UsbConnectionManager` expone un método de ejecución de operaciones de sesión, por ejemplo:

```java
public <T> void submitSerialOperation(String nombre, Callable<T> operacion,
                                      Consumer<T> onSuccess,
                                      Consumer<Throwable> onError)
```

que:

1. Comprueba `estado == LISTO` y captura `sessionGeneration` + `ProtocoloP18A actual`.
2. Encola la tarea en el ejecutor serial de la sesión actual (nunca en un hilo arbitrario).
3. Dentro de la tarea, verifica que la generación sigue vigente; ejecuta `operacion` pasándole el protocolo actual (o un proveedor `Supplier<ProtocoloP18A>`).
4. Al terminar, si `protocolo.consumirUltimoFalloEnlace()` indica fallo de transporte, solicita recuperación y entrega a la UI un resultado de error de enlace (no un simple `false` engañoso).
5. Si la generación cambió durante la operación, descarta el resultado.

- Los managers (`PicProgrammingManager`, `CalibracionManager`, `DiagnosticoHardwareManager`) deben dejar de guardar una copia estática del protocolo para operar; o bien reciben un `SerialSession`/proveedor que resuelva el protocolo actual dentro del carril serial, o bien `MainActivity` los actualiza en `onConnected()` **y** en `onRecovered()` y todas sus llamadas pasan por `submitSerialOperation`. La primera opción evita referencias obsoletas.
- `MainActivity` puede seguir usando `new Thread(...)` para trabajo de CPU (parsear HEX, UI), pero **no** debe invocar directamente métodos del protocolo fuera del carril serial.
- `ChipInitializer` sigue usando el ejecutor serial de la sesión, pero su callback debe devolver un resultado tipado:

```java
public final class ResultadoInicializacion {
    public final boolean ok;
    public final FalloEnlace falloEnlace; // null si ok o si el fallo no fue de enlace
    public final String detalle;
}
```

Así `MainActivity` distingue “chip no responde / configuración rechazada” (mensaje de chip, sin recuperar USB) de “se perdió el enlace” (disparar recuperación y reintentar la inicialización del chip cuando vuelva la sesión).

### 6.6 Cierre seguro (`cleanupConnection` / `closeSessionQuietly`)

Cambios concretos en `UsbConnectionManager`:

- **Eliminar `protocolo.resetearComandos()` de `cleanupConnection()`** en la ruta de error/recuperación. El comando 0 no es necesario para cerrar el USB y puede bloquear o generar más tráfico sobre un puerto saturado.
- Si se quiere conservar un reset “de cortesía” en una desconexión manual con sesión sana, hacerlo solo si `estado == LISTO` y con un presupuesto muy pequeño; aun así, no es imprescindible. La opción recomendada es **no enviar nada al cerrar**.
- Cerrar `usbSerialPort` con `try/catch (Exception ignored)` y después anular `usbSerialPort`, `protocolo`, `driverActivo`, `usbDeviceActivo`. Si se guarda la `UsbDeviceConnection`, cerrarla una sola vez y anularla (en `usb-serial-for-android 3.12.0`, `UsbSerialPort.close()` cierra la conexión asociada; guardar la referencia solo si se necesita para diagnóstico y cerrar de forma idempotente).
- `handleDeviceDetached()` debe usar la ruta de cierre directo (`cleanupDisconnectedDevice()`), cancelar cualquier recuperación en curso, invalidar generación y notificar `onDisconnected()` sin intentar E/S.
- `release()` debe marcar `released`, cancelar inicializador y recuperación, cerrar sin E/S y apagar los ejecutores; ningún callback debe llegar a la UI después de `release()`.
- `disconnect()` manual: mismo cierre directo, sin reintentos automáticos, notificando `onDisconnected()`.

### 6.7 Reapertura, permisos y eventos USB

- En `UsbConnectionManager` guardar el `UsbDevice`/driver actualmente abierto para reabrir **ese** dispositivo. En `connect()` y en `requestPermissionsIfNeeded()`:
  - si hay varios drivers, preferir el último dispositivo usado o el que el usuario seleccione; como mínimo, no asumir ciegamente `drivers.get(0)` tras una recuperación;
  - al recibir `ACTION_USB_PERMISSION`, comprobar `intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)` y obtener el dispositivo de `EXTRA_DEVICE`; solo entonces abrir; si se denegó, notificar error y no reintentar en bucle;
  - registrar también `UsbManager.ACTION_USB_DEVICE_ATTACHED` con `SafeBroadcastManager`; al recibir attach, si hay permiso y la app está activa, intentar conexión (respetando `released`/`disconnecting`), y si no hay permiso solicitarlo;
  - en `detach`, comprobar si el dispositivo desconectado es el activo antes de cerrar (o cerrar si coincide) y cancelar la recuperación.
- Si `openDevice()` falla por `IOException`/`SecurityException`/`connection == null`:
  - cerrar sin E/S;
  - si el dispositivo sigue presente y hay permiso, entrar en el mismo flujo de reintentos acotados (no notificar error terminal en el primer intento);
  - si no, notificar error con mensaje adecuado.
- Mantener `serial` como ejecutor de un solo hilo **por sesión**, con nombre de hilo que incluya la generación (p. ej. `K150-USB-g3`) para facilitar diagnóstico; no compartir un ejecutor cuyo hilo quedó atrapado con la sesión nueva.

### 6.8 Reinicialización del chip y operaciones interrumpidas

Al recibir `onRecovered()` (o `onConnected()` tras una reconexión):

1. `MainActivity` debe actualizar inmediatamente las referencias de protocolo de todos los managers (`programmingManager`, `calibracionManager`, `diagnostico...`) o, mejor, usar el proveedor de sesión descrito en 6.5.
2. Poner `chipReady = false`, `initializingChip = true` y deshabilitar botones de operaciones.
3. Si hay `currentChip` seleccionado, ejecutar de nuevo `initializeSelectedChip()` (Cmd 3 `iniciarVariablesDeProgramacion`) en el carril serial; solo si confirma (`success == true`) marcar `chipReady = true` y rehabilitar lectura/borrado/programación.
4. Si el fallo anterior ocurrió durante una operación de usuario:
   - registrar en el log que la operación se interrumpió por pérdida de enlace;
   - **no reanudar automáticamente** borrado/programación/fuses/calibración (podría dejar el chip a medias);
   - tras recuperar y reinicializar, pedir al usuario que repita la operación; si era una escritura, recomendar verificar/blank check antes.
5. Si el fallo anterior fue en la inicialización del chip (`initializeChip`), tras recuperar se puede reintentar automáticamente **una vez** la inicialización con el chip seleccionado (con el límite de reintentos global), sin bucle.
6. Si el fallo fue en `readModel()` o `obtenerProtocoloDelProgramador()`, no bloquear la recuperación por un comando opcional; se puede volver a consultar después de forma no bloqueante.

### 6.9 Interacción con clones y comandos opcionales

- `obtenerProtocoloDelProgramador()`: sigue saneando respuestas no ASCII/`0xFF` a `TipoProtocolo.getNombre() + " (Firmware Compatible)"`. No usarlo como test obligatorio de enlace.
- `verificarBorradoCompleto`: mantener el blank check dual/fallback (nativo + lectura comparativa) de `37d17dc`/`2955540`; un blank check nativo que responde raro en un clon no debe disparar la recuperación USB.
- Sensores ZIF cmd 18/19: mantener las sondas no bloqueantes y sus timeouts; si un clon no implementa un comando, tratarlo como “no soportado / falso”, no como puerto perdido, salvo que la propia trama `0x01 -> 'Q'` falle.
- Detección de chip: tras recuperar, usar de nuevo Device ID / sonda de zócalo (`leerDeviceIDDelSocket`, `sondaPicPresenteEnSocket`) sin asumir que el chip cambió ni que sigue presente.

---

## 7. Plan de implementación por archivos

Orden recomendado para mantener cambios revisables y probables:

### Paso 1 — `Protocolo.java` y `ProtocoloP18A.java`

- Añadir `FalloEnlace` y el registro centralizado del último fallo de transporte en las primitivas de E/S (`clearBuffer`, `readBytes`, `readDisponible`, `enviarComandoOpcode`, escrituras).
- Mantener el límite de `clearBuffer()` (64 KB / 250 ms) y marcar `BUFFER_CONTINUO` cuando se alcance; no ampliar el límite sin medición.
- Marcar `CONEXION_PERDIDA` en `bytesRead < 0` y `E_IO`/`DRIVER` en las excepciones correspondientes.
- Revisar que las capturas de `UsbCommunicationException` en `ProtocoloP18A` no oculten el fallo registrado (el callback/último fallo lo conserva).
- Añadir helper `consumirUltimoFalloEnlace()` o callback; reiniciar el estado al crear una instancia nueva (no reutilizar `ProtocoloP18A` entre sesiones).
- No tocar la secuencia de sincronización `0x01 -> 'Q'`, `'P' -> 'P'` ni introducir DTR/MCLR.

### Paso 2 — `ChipInitializer.java`

- Cambiar el callback de `boolean` a `ResultadoInicializacion` (ok / falloEnlace / detalle) o añadir una sobrecarga que exponga el fallo de enlace.
- Mantener `generation` y cancelación; asegurar que una cancelación no dispara callbacks viejos.
- Si el fallo es de enlace, notificar a `UsbConnectionManager` para recuperación en lugar de limitarse a `success = false`.
- Considerar que si el ejecutor serial actual quedó atrapado, el `ChipInitializer` debe usar el ejecutor de la sesión vigente (el que gestione el reemplazo de sesión).

### Paso 3 — `UsbConnectionManager.java`

- Implementar `EstadoConexion`, `sessionGeneration`, `recoveryExecutor` (hilo de control separado) y `recoveryAttempts`.
- Implementar `closeSessionQuietly()` (sin `resetearComandos()`), usada por error, recuperación, `disconnect`, `detach`, `release` y fallo de `openDevice`.
- Implementar `solicitarRecuperacion(FalloEnlace)` y `recuperarSesion(...)` según la sección 6.4.
- Reestructurar `openDevice()` para que pueda abrir un dispositivo concreto y devolver éxito/fallo tipado, reutilizable por apertura inicial y recuperación.
- Añadir `submitSerialOperation(...)` / proveedor de protocolo actual y exponer la API a los managers.
- Registrar `ACTION_USB_DEVICE_ATTACHED`, validar `EXTRA_PERMISSION_GRANTED`/`EXTRA_DEVICE` y seleccionar el dispositivo correcto.
- Añadir callbacks a `UsbConnectionListener` (o métodos por defecto para compatibilidad): `onRecovering(int intento, int maximo, String motivo)` y `onRecovered()`; `onConnectionError` se reserva para fallo terminal/agotado o error de configuración.
- Asegurar que `isConnected()` solo es `true` en `LISTO`.
- Cuidar `release()`: cancelar recuperación, marcar `released`, cerrar sin E/S, apagar ejecutores y no emitir callbacks posteriores.

### Paso 4 — Managers y `MainActivity.java`

- Serializar todas las operaciones de `PicProgrammingManager`, `CalibracionManager`, `DiagnosticoHardwareManager` a través de `UsbConnectionManager.submitSerialOperation(...)` o del proveedor de sesión. Eliminar el uso directo de un `ProtocoloP18A` capturado fuera del carril serial.
- `MainActivity`:
  - implementar `onRecovering`: `chipReady = false`, `initializingChip = false` temporalmente, indicador ámbar/“Recuperando…”, botones deshabilitados;
  - implementar `onRecovered`: actualizar referencias/estado, mostrar log de recuperación y llamar `initializeSelectedChip()`;
  - no reanudar automáticamente operaciones destructivas interrumpidas; registrar el motivo y pedir repetir tras confirmar chip;
  - deshabilitar el botón de conexión o mostrar estado ocupado durante la recuperación para evitar carreras; si el usuario pulsa “Desconectar” durante la recuperación, cancelar y cerrar limpiamente.
- Revisar los hilos `new Thread(...)` de `MainActivity` que invocan operaciones de hardware: el cálculo/parseo puede seguir fuera del carril, pero la llamada al protocolo debe entrar por `submitSerialOperation`.

### Paso 5 — Excepciones, textos y documentación

- `UsbCommunicationException`:
  - actualizar `getSugerenciaResolucion()` de `CONEXION_PERDIDA`/timeouts para indicar que la app intenta reconectar automáticamente y que, si persiste, hay que reconectar el K150 o reiniciar el teléfono;
  - añadir código específico para flujo continuo de datos si se quiere diferenciar (`BUFFER_CONTINUO` / `PUERTO_SATURADO`) y conservar `puedeReintentarse()`/`esProblemaDeHardware()` coherentes.
- `strings.xml` (inglés por defecto) y `values-es/strings.xml`: añadir mensajes de recuperación, éxito y fallback físico.
- Actualizar `README.md`, notas de versión (p. ej. `RELEASE_NOTES_v2.9.17.md` cuando se implemente) y, si aplica, `GUIA_PRUEBAS_HARDWARE_REAL_K150.md` con el nuevo procedimiento de prueba de recuperación.

---

## 8. Esqueletos de código orientativos

### 8.1 Registro de fallo en `Protocolo`

```java
public enum FalloEnlace {
    TIMEOUT, E_IO, DRIVER, RESPUESTA_INESPERADA, CONEXION_PERDIDA, BUFFER_CONTINUO
}

private volatile FalloEnlace ultimoFalloEnlace;

protected void registrarFalloEnlace(FalloEnlace fallo) {
    ultimoFalloEnlace = fallo;
}

public FalloEnlace consumirUltimoFalloEnlace() {
    FalloEnlace fallo = ultimoFalloEnlace;
    ultimoFalloEnlace = null;
    return fallo;
}
```

En `clearBuffer()`:

```java
if (total >= 64 * 1024 || System.nanoTime() - start >= 250_000_000L) {
    registrarFalloEnlace(FalloEnlace.BUFFER_CONTINUO);
    throw new UsbCommunicationException("El puerto USB no deja de recibir datos");
}
```

En `readBytes()` / `readDisponible()`:

- `IOException` o `RuntimeException` del driver → `registrarFalloEnlace(E_IO/DRIVER)` y lanzar `UsbCommunicationException`.
- timeout → `registrarFalloEnlace(TIMEOUT)`.
- `bytesRead < 0` → `registrarFalloEnlace(CONEXION_PERDIDA)`.

En `enviarComandoOpcode()`:

- fallo de `clearBuffer()` (ignorado en el código actual) debe registrarse; si el `'Q'`/`'P'` no llega o es incorrecto → `RESPUESTA_INESPERADA`/`TIMEOUT`.

### 8.2 Cierre directo y recuperación en `UsbConnectionManager`

```java
private synchronized void closeSessionQuietly() {
    // No enviar comandos ni limpiar buffers sobre un puerto posiblemente colgado.
    ProtocoloP18A old = protocolo;
    protocolo = null;
    if (usbSerialPort != null) {
        try {
            usbSerialPort.close();
        } catch (Exception ignored) {
        }
        usbSerialPort = null;
    }
    if (usbConnection != null) { // si se guarda referencia explícita
        try {
            usbConnection.close();
        } catch (Exception ignored) {
        }
        usbConnection = null;
    }
    driverActivo = null;
    if (old != null) {
        old.consumirUltimoFalloEnlace(); // descartar estado viejo
    }
}
```

```java
private void recuperarSesion(long gen, FalloEnlace motivo) {
    int intento = 0;
    while (!released && !disconnecting && gen == sessionGeneration
            && intento < MAX_RECOVERY_ATTEMPTS) {
        intento++;
        if (intento > 1) {
            dormir(backoffMs(intento)); // 250, 600, 1200 ms
        }
        if (gen != sessionGeneration) return;

        UsbDevice device = buscarDispositivoActivo();
        if (device == null) {
            finalizarDesconexion(gen);
            return;
        }
        if (!usbManager.hasPermission(device)) {
            solicitarPermiso(device);
            return; // reanudar desde el broadcast de permiso
        }

        closeSessionQuietly();
        dormir(300); // asentamiento USB

        try {
            UsbSerialDriver driver = buscarDriverPorDispositivo(device, gen);
            if (driver == null) continue;

            UsbDeviceConnection conn = usbManager.openDevice(device);
            if (conn == null) continue;

            UsbSerialPort port = driver.getPorts().isEmpty() ? null : driver.getPorts().get(0);
            if (port == null) {
                conn.close();
                continue;
            }
            port.open(conn);
            port.setParameters(19200, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE);

            ProtocoloP18A nuevo = new ProtocoloP18A(context, port, tipoProtocolo);
            if (gen != sessionGeneration) {
                try { port.close(); } catch (Exception ignored) {}
                return;
            }
            if (nuevo.iniciarProtocolo()) {
                usbConnection = conn;
                driverActivo = driver;
                usbSerialPort = port;
                protocolo = nuevo;
                recoveryAttempts = 0;
                estado = EstadoConexion.LISTO;
                notificarRecuperado(gen);
                return;
            }
            try { port.close(); } catch (Exception ignored) {}
            try { conn.close(); } catch (Exception ignored) {}
        } catch (Exception e) {
            closeSessionQuietly();
        }
    }

    if (gen == sessionGeneration && !released && !disconnecting) {
        closeSessionQuietly();
        estado = EstadoConexion.ERROR_HARDWARE;
        notificarErrorTerminal(gen, motivo);
    }
}
```

Notas sobre el esqueleto:

- `buscarDispositivoActivo()`, `buscarDriverPorDispositivo()`, `solicitarPermiso()`, `dormir()` y los callbacks deben implementarse con comprobaciones de `released`, `disconnecting` y generación; el código anterior es orientativo.
- Si el hilo serial viejo sigue vivo tras `closeSessionQuietly()`, esperar su finalización hasta un límite y, si no termina, crear un `ExecutorService` nuevo para la sesión (no encolar la recuperación detrás de ese hilo).
- El `estado = ERROR_HARDWARE` final no debe impedir que `connect()` manual o `ACTION_USB_DEVICE_ATTACHED` reintenten desde cero.

---

## 9. Mensajes y UX

Textos recomendados (añadir a `values/strings.xml` en inglés y `values-es/strings.xml` en español):

| Situación | Español | Inglés |
|---|---|---|
| Inicio de recuperación | “Se perdió la comunicación con el K150. Recuperando puerto USB (intento %1$d/%2$d)…” | “Lost communication with the K150. Recovering USB port (attempt %1$d/%2$d)…” |
| Recuperación exitosa | “Conexión USB recuperada. Verificando el chip…” | “USB connection recovered. Checking chip…” |
| Chip listo tras recuperación | “Chip listo. Repite la operación interrumpida.” | “Chip ready. Repeat the interrupted operation.” |
| Operación destructiva interrumpida | “La operación se interrumpió por un fallo de comunicación. No se reanudó automáticamente; verifica el chip y vuelve a intentarlo.” | “The operation was interrupted by a communication failure. It was not resumed automatically; verify the chip and try again.” |
| Fallback físico | “No se pudo recuperar el puerto USB. Desconecta y reconecta el K150 (o reinicia el teléfono si persiste).” | “Could not recover the USB port. Disconnect and reconnect the K150 (or restart the phone if it persists).” |
| Dispositivo no soportado | “El adaptador USB no es compatible con los drivers disponibles (VID:PID).” | “The USB adapter is not supported by the available drivers (VID:PID).” |

Comportamiento visual:

- Durante `RECUPERANDO`: indicador naranja/ámbar, texto de estado “Recuperando…”, botones de lectura/borrado/programación/blank check deshabilitados, botón USB en estado ocupado o “Desconectar” para cancelar.
- Tras recuperar: no habilitar botones hasta que `initializeSelectedChip()` confirme el chip (mantener `chipReady=false` durante la reinit).
- No mostrar el diálogo de error terminal en fallos intermedios que se recuperan solos; solo registrar en el log.
- En error terminal, botón “Conectar” operativo y mensaje de fallback físico claro; no prometer que reiniciar la app siempre lo arregla.

---

## 10. Pruebas y criterios de aceptación

### 10.1 Pruebas unitarias / JVM

Añadir o extender pruebas en `app/src/test/java/...`:

1. **`Protocolo` / buffer**
   - `clearBuffer()` con un puerto falso que devuelve datos sin parar lanza `UsbCommunicationException` dentro del límite (≤ ~250 ms/64 KB) y registra `BUFFER_CONTINUO`.
   - `readBytes()` con timeout registra `TIMEOUT`; `readDisponible()` con `-1` registra `CONEXION_PERDIDA`.
   - Instancia nueva de `ProtocoloP18A` tras reapertura tiene `bytesPendientes` vacía y no arrastra bytes de la sesión anterior.
   - Extender `ProtocoloFtdiReadBufferTest` para verificar que tras recuperación se sigue exigiendo buffer ≥ 3 y que las lecturas cortas funcionan con el puerto falso tipo FTDI.
2. **`ChipInitializer`**
   - Última selección gana y callbacks viejos se descartan.
   - Fallo de enlace devuelve `falloEnlace != null` y dispara recuperación una sola vez; fallo de configuración de chip devuelve `falloEnlace == null` y no recupera USB.
   - Cancelación durante tarea en curso no emite callback.
3. **Controlador de sesión/recuperación** (extraer lógica detrás de interfaces `PortFactory`/`ProtocolFactory` o usar dobles de prueba)
   - `openDevice` con `iniciarProtocolo()` fallando una vez y funcionando al segundo intento: se cierra sin enviar comandos, se reabre el mismo dispositivo y se notifica `LISTO`.
   - Fallo de transporte en operación: no se llama `resetearComandos()`, se cierra el puerto, se espera el asentamiento, se crea `ProtocoloP18A` nuevo y se reinicializa chip.
   - Tres fallos de reapertura: estado `ERROR_HARDWARE`, notificación terminal una vez, sin bucles.
   - `detach` durante recuperación: cancela, cierra, `DESCONECTADO`, sin más intentos.
   - Permiso denegado: no se abre ni se reintenta en bucle; permiso concedido: continúa.
   - Varios drivers USB: se reabre el mismo `UsbDevice` (deviceId/VID/PID), no otro.
   - Tarea serial bloqueada: la recuperación no queda encolada detrás de ella; se cierra el puerto y/o se reemplaza el ejecutor; callbacks de la generación vieja se ignoran.
   - `release()`/`disconnect()` durante recuperación no emiten callbacks posteriores ni dejan el puerto abierto.
   - Clon: cmd 21 devuelve `0xFF`/no ASCII → `(Firmware Compatible)`, no se dispara recuperación; blank check nativo inconsistente → fallback comparativo sigue funcionando.
4. **Regresión funcional**
   - Ciclo completo PIC12/PIC16/PIC18, EEPROM y fuses contra emulador (como en `ProtocoloP18AIntegrationTest`).
   - `iniciarVariablesDeProgramacion` tras recuperación: sin Cmd 3 no se habilitan operaciones; con Cmd 3 OK se habilita.
   - Repetición de selección de chip/cancelación durante recuperación.

### 10.2 Pruebas de integración con emulador

- Usar `emulador_pic_k150/emulador_k150.py` y `emulador_k150_cpp` (y `emulador_k150_termux` en Android/Termux) mediante `ejecutar_pruebas_con_emulador.sh`.
- Simular con un `UsbSerialPort` falso sobre PTY:
  - flujo continuo de bytes para forzar `BUFFER_CONTINUO`;
  - cierre del emulador a mitad de operación y reinicio para simular reconexión;
  - respuestas corruptas en `'Q'`/`'P'` para forzar resincronización;
  - retraso de apertura del puerto para probar backoff/asentamiento;
  - respuestas de clon (`0xFF` en cmd 21, blank check inconsistente) para verificar que no se confunde con fallo de enlace.
- Verificar que el flujo `picpro` y el ciclo de programación/lectura/verificación siguen pasando sin regresiones.

### 10.3 Pruebas en hardware real (imprescindible)

Matriz mínima:

| Caso | Equipo | Qué verificar |
|---|---|---|
| K150 original / Micropro + PL2303 | PIC16F628A (u otro PIC soportado) | Conectar, leer, borrar, programar; forzar desconexión/reconexión USB; recuperación automática y reinit del chip |
| K150 clon PCB v3 + PL2303HX | PIC16F628A | Igual que arriba; cmd 21 con `(Firmware Compatible)`; blank check con fallback; recuperación no depende de comandos opcionales |
| K150 con CH340 / CP2102 | PIC16F628A | Reapertura y sincronización `0x01 -> 'Q' -> 'P' -> 'P'`; tiempos de asentamiento |
| K150 con FTDI o clon FTDI | PIC16F628A | Buffers ≥ 3, sin `Read buffer too small`; recuperación tras error |
| Cable desconectado a mitad de operación | Cualquiera | `DETACHED` cierra sin E/S, no reintenta hasta reconectar; al conectar de nuevo vuelve a `LISTO` y pide reinit |
| K150 con firmware colgado (flujo continuo) | Clon/original si se reproduce | Se agotan reintentos, mensaje de fallback físico; tras cortar VBUS/reconectar, la app vuelve a conectar y checklist de chip OK |

Registrar en log: sesión/generación, dispositivo VID/PID, motivo del fallo, intento de recuperación, resultado y tiempos, sin volcar datos sensibles del usuario.

### 10.4 Criterios de aceptación

- [ ] Un fallo de timeout/IO/respuesta inesperada/flujo continuo en una operación **no deja la app en estado terminal** si el dispositivo sigue conectado y hay permiso: se recupera automáticamente en ≤ 3 intentos.
- [ ] La ruta de error **no envía** `resetearComandos()` ni `clearBuffer()` sobre el puerto antes de cerrarlo.
- [ ] Se crea un `ProtocoloP18A` nuevo por sesión; nunca se reutiliza el objeto ni su cola `bytesPendientes` tras un fallo.
- [ ] Tras recuperar se ejecuta `iniciarVariablesDeProgramacion(chip)` y los botones solo se habilitan con `chipReady == true`.
- [ ] Ninguna operación de usuario usa el protocolo fuera del carril serial de la sesión.
- [ ] El handshake tras reabrir es `0x01 -> 'Q'` / `'P' -> 'P'`; no se usa DTR/MCLR ni se espera `'B\x03'`.
- [ ] Original y clones: `(Firmware Compatible)`, fallback de blank check y comandos opcionales no disparan recuperación ni bloquean la reconexión.
- [ ] FTDI/clones FTDI conservan `MIN_READ_BUFFER_SIZE = 3`, `readDisponible()` y la cola de pendientes.
- [ ] Si se agotan los intentos o el dispositivo/OTG está bloqueado, se muestra el fallback físico y no hay bucle de reintentos ni callbacks tras `release()`.
- [ ] `ACTION_USB_DEVICE_ATTACHED`/`DETACHED`/permisos se manejan correctamente y sin abrir el dispositivo equivocado.
- [ ] Existen pruebas automatizadas para buffer continuo, reapertura, backoff, cancelación/generaciones, detach y no falsos positivos con clones.
- [ ] Documentación y notas de versión actualizadas.

---

## 11. Límites de la recuperación automática

1. **Firmware del K150 colgado:** si el PIC16F628A del programador dejó de responder incluso a `0x01 -> 'Q'` o está emitiendo datos continuamente, cerrar/reabrir el puerto USB-UART no lo reinicia. El firmware solo vuelve a su estado inicial si se corta su alimentación (desconectar USB/OTG) o se reinicia la placa. La app debe detectar este caso tras los reintentos y mostrar el fallback físico, no entrar en bucle.
2. **Chip en zócalo ausente o mal insertado:** no es un fallo USB; si `iniciarVariablesDeProgramacion` devuelve `N` o el Device ID es inválido, no se debe disparar recuperación de puerto ni mostrar error de conexión USB.
3. **Driver/OTG del teléfono bloqueado:** si `UsbManager.openDevice()` devuelve `null`, el dispositivo desaparece del bus o el kernel no reenumera, la app no puede liberar el estado del host USB; se requiere reconectar el cable/adaptador o reiniciar el teléfono.
4. **Puente USB no reconocido:** si `getDefaultProber()` no encuentra driver para el VID/PID, no hay recuperación posible; mostrar VID/PID y solicitar reporte.
5. **DTR/MCLR no es una solución portable:** aunque en PC con algunos PL2303 originales DTR reinicia el PIC16F628A, en Android y clones el control no es fiable; no debe usarse como plan de recuperación.
6. **Integridad de escritura:** una recuperación automática no garantiza que una programación interrumpida haya quedado completa; nunca reanudar escrituras automáticamente. Verificar o repetir la operación completa tras reinit y, si aplica, blank check.

---

## 12. Referencias internas

- `sincronizacion_protocolo_k150_android.md` — sincronización por software `0x01 -> 'Q'` / `'P' -> 'P'`, limitaciones de DTR y Power-up en Android.
- `REPORTE_VALIDACION_HARDWARE_PIC16F628A.md` — validación real con K150 clon PCB v3, PL2303, PIC16F628A y fallback de blank check.
- `GUIA_PRUEBAS_HARDWARE_REAL_K150.md` — topología, procedimiento de pruebas y sensores ZIF cmd 18/19.
- `RELEASE_NOTES_v2.9.16.md` — cambios de `v2.9.16` sobre inicialización y datos continuos.
- `RELEASE_NOTES_v2.9.7.md` — corrección de buffer FTDI y compatibilidad con Prolific/FTDI/CH340/CP2102.
- `GEMINI.md` — historial técnico resumido del proyecto.
- Commits citados: `c5b7d1b`, `37d17dc`, `2955540`, `7ec9a84`, `fe96323`, `a663f39`, `7a0a0f7`, `5d1c82e`, `6bbd4b3`, `864eb3c`.
