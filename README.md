<div align="center">

# PIC k150 Programming

### Programa microcontroladores PIC desde tu dispositivo Android

[![Get it on Google Play](https://upload.wikimedia.org/wikipedia/commons/7/78/Google_Play_Store_badge_EN.svg)](https://play.google.com/store/apps/details?id=com.diamon.pic)

![Version](https://img.shields.io/badge/version-2.9.16-blue.svg)
![API Level](https://img.shields.io/badge/API-24%2B-brightgreen.svg)
![License](https://img.shields.io/badge/license-GPL--3.0-orange.svg)
![Target SDK](https://img.shields.io/badge/Target%20SDK-37-blueviolet.svg)
![Hardware Validated](https://img.shields.io/badge/Hardware%20Tested-PIC16F628A%20%E2%9C%85-success.svg)
[![Buy Me A Coffee](https://img.shields.io/badge/Buy%20Me%20a%20Coffee-ffdd00?style=flat-square&logo=buy-me-a-coffee&logoColor=black)](https://buymeacoffee.com/danielpdiai)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-F16061?style=flat-square&logo=ko-fi&logoColor=white)](https://ko-fi.com/danieleliasdiamonvazquez)

---

</div>

> **Información de la versión actual:**
> - **Versión de la app:** `v2.9.16`
> - **Código de versión (`versionCode`):** `70`
> - **Novedades** · [Notas de lanzamiento v2.9.16](./RELEASE_NOTES_v2.9.16.md): alternativa al selector de documentos para archivos HEX/BIN, perfil WebView independiente durante el cierre del proceso anterior e inicialización del K150 en segundo plano con confirmación del chip antes de leer, borrar o programar.
> - **Requisitos:** Android 7.0 (API 24) o superior, con Android 17 (API 37) como objetivo y NDK r30 estable (`30.0.16248370`).

## 📋 Descripción

**PIC k150 Programming** es una aplicación Android profesional que permite programar microcontroladores PIC utilizando el programador PIC k150, todo desde la comodidad de tu dispositivo móvil. La aplicación implementa el **Protocolo P018/P18A** de **KITSRUS Programmer Firmware Protocol**, versión de agosto de 2004, garantizando compatibilidad con todos los dispositivos que soportan este estándar industrial.

El protocolo y la aplicación han sido **100% verificados y certificados sobre hardware físico real** (microcontrolador **Microchip PIC16F628A** con programador K150 mediante USB-OTG) y en un entorno de **emulación virtual local** (C++/Python con puertos PTY), asegurando máxima estabilidad y confiabilidad operativa sin requerir una PC de escritorio.

## ✨ Características principales

- **🚀 Programación móvil sin PC**: Programa microcontroladores PIC directamente desde tu teléfono o tablet Android usando el programador PIC k150 o cualquier dispositivo compatible con el protocolo P018
- **🔬 Protocolo P18A 100% Verificado en Silicio Real y Emulador**: Validación integral de ciclo de vida probada en laboratorio sobre microcontrolador físico Microchip PIC16F628A montado en K150 vía USB-OTG (Android 12), y respaldada por suite automatizada de pruebas JUnit con emulador local (C++/Python)
- **🔘 Selector de Protocolos de Alto Contraste**: Diálogo moderno con RadioButtons diferenciados (`#00E676` seleccionado / `#B0BEC5` no seleccionado) en tarjetas interactivas oscuras mostrando únicamente el nombre limpio del protocolo (`P18A`, `P018`, `P016` y `P014`).
- **⚡ Diagnóstico de Hardware y Control 13V/5V**: Medición interactiva de eco serial, sensores ZIF y botón unificado `13V/5V` que energiza simultáneamente VPP (13V) y VDD (5V) con protección fail-safe.
- **🧮 Editor Hexadecimal en Tarjetas**: Editor interactivo estructurado en 3 tarjetas (métricas de memoria, desglose Little-Endian y teclado hexadecimal monospace de 20sp).
- **🛡️ Blindaje de Sonda en Zócalo ZIF**: Detección segura no bloqueante de microcontroladores (Comandos 18 y 19) inmune a zócalos vacíos o contactos deficientes.
- **📋 Copiado de Log al Portapapeles (Estilo C-PIC)**: Selección de texto y copiado por pulsación prolongada (long-click) sin saltos involuntarios de scroll.
- **🧼 Interfaz Profesional Libre de Paréntesis**: Diseño visual limpio, técnico y estandarizado en todos los menús y modales.
- **📡 Protocolo P018/P18A Multi-Variante**: Basado en el estándar industrial KITSRUS con soporte para programadores K150, K128, K149 y K182.
- **🔌 Comunicación USB-Serial**: Utiliza la librería de código abierto `usb-serial-for-android` para establecer comunicación USB confiable entre el dispositivo Android y el programador.
- **🎯 Interfaz intuitiva**: Diseño Material Design con flujo de trabajo optimizado para cargar archivos HEX y programar con mínimos pasos.
- **📊 Soporte multiarquitectura**: Compatible con todas las arquitecturas Android modernas (ARM64, ARMv7, x86, x86_64).
- **💾 Compatible con archivos HEX y BIN**: Soporta Intel HEX estándar y binarios crudos para carga, exportación y verificación.
- **🌍 Internacionalización en 53 Idiomas**: Recursos traducidos en 53 variantes de idioma, con respaldo en el idioma predeterminado para las claves nuevas y cero cadenas hardcodeadas.
- **🔒 Consentimiento de Privacidad UMP**: Los anuncios solo se cargan tras el consentimiento de Google UMP y la opción «Privacidad» permite revisarlo o cambiarlo.
- **🎬 Pase Pro de 15 Minutos**: El video recompensado activa un pase Pro rellenable de 15 minutos con contador en vivo en el menú.
- **🛡️ Arranque Robusto**: Alternativa al selector de documentos para archivos HEX/BIN, perfil WebView independiente si el proceso anterior sigue cerrándose e inicialización del K150 en segundo plano con confirmación del chip antes de operar.
- **📱 OTG Ready**: Funciona con cualquier dispositivo Android que soporte USB Host Mode.

## 🏗️ Arquitectura y compatibilidad

### Arquitecturas de procesador soportadas

| Arquitectura | Soportada | Notas |
|--------------|-----------|-------|
| **armeabi-v7a** | ✅ | ARM 32-bit (común en dispositivos antiguos) |
| **arm64-v8a** | ✅ | ARM 64-bit (estándar en dispositivos modernos) |
| **x86** | ✅ | Intel 32-bit (emuladores y tablets Intel) |
| **x86_64** | ✅ | Intel 64-bit (dispositivos Intel modernos) |

### Requisitos del sistema

- **API mínima**: Android 7.0 (Nougat) - API Level 24
- **API objetivo**: Android 17 - API Level 37
- **Permisos requeridos**: USB Host Mode
- **Hardware**: Cable USB OTG y programador PIC k150 o compatible

## 🔧 Dispositivos compatibles

La aplicación es compatible con todos los dispositivos que implementan el **Protocolo P018/P18A** de **KITSRUS**, incluyendo:

- ✅ **Programador PIC k150** (100% Verificado y certificado en silicio real con PIC16F628A y en emulador virtual)
- ✅ **Programador PIC k128**
- ✅ **Programador PIC k149** (versiones A-F)
- ✅ **Programador PIC k182**
- ✅ **Cualquier dispositivo compatible con protocolo P018**

Este protocolo es ampliamente utilizado en la industria para programación de microcontroladores PIC, asegurando flexibilidad y compatibilidad con diversos fabricantes de hardware.

## 🔬 Validación en Hardware Real y Emulación

La suite de comunicación y el motor del protocolo ([`ProtocoloP18A.java`](file:///home/danielpdiamon/PIC-k150-Programing/app/src/main/java/com/diamon/protocolo/ProtocoloP18A.java)) disponen de una doble capa de certificación y validación rigurosa:

### 1. Validación en Hardware Físico Real (PIC16F628A + K150 por USB-OTG)
Se completó de forma exitosa el ciclo integral de validación sobre silicio real con la siguiente configuración:
* **Microcontrolador Target:** Microchip PIC16F628A (DIP de 18 pines, Device ID `0x6810`, 2048 bytes flash ROM, 128 bytes EEPROM).
* **Programador Físico:** PIC K150 con chip puente USB-Serial Prolific PL2303 (`067b:2303`).
* **Host Android:** Teléfono móvil físico TECNO BF7 / SPARK Go 2023 ejecutando Android 12 conectado mediante cable USB-OTG y operado de forma remota vía túnel reverso ADB.

#### Matriz de Fases del Ciclo de Vida Validadas en Silicio Real:
| Fase | Operación Protocolo P18A | Resultado Obtenido | Evidencia Visual |
|:---:|:---|:---|:---:|
| **1** | **Detección de Socket** | Identificación exitosa de Device ID `0x6810` (PIC16F628A) en zócalo ZIF | [Captura 04](file:///home/danielpdiamon/PIC-k150-Programing/docs/capturas_hardware_k150/04_hex_loaded_pic_detected.png) |
| **2** | **Blank Check Inicial** | Detección precisa de código previamente grabado en ROM y EEPROM | [Captura 05](file:///home/danielpdiamon/PIC-k150-Programing/docs/capturas_hardware_k150/05_blank_check_initial_not_blank.png) |
| **3** | **Lectura de Memoria** | Volcado completo de 1024 palabras ROM y 128 bytes EEPROM a la UI | [Captura 06](file:///home/danielpdiamon/PIC-k150-Programing/docs/capturas_hardware_k150/06_read_memory_dump.png) |
| **4** | **Borrado (Chip Erase)** | Borrado masivo exitoso aplicando ciclo de voltajes de programación Vpp | [Captura 07](file:///home/danielpdiamon/PIC-k150-Programing/docs/capturas_hardware_k150/07_chip_erased_success.png) |
| **5** | **Blank Check Post-Erase** | Confirmación de memoria completamente en blanco (`0x3FFF` / `0xFF`) | [Captura 08](file:///home/danielpdiamon/PIC-k150-Programing/docs/capturas_hardware_k150/08_blank_check_post_erase_ok.png) |
| **6** | **Programación Completa** | Grabación íntegra de firmware (`pwmc_main107_628A.HEX`) con barra al 100% | [Captura 09](file:///home/danielpdiamon/PIC-k150-Programing/docs/capturas_hardware_k150/09_programming_success_dialog.png) |
| **7** | **Verificación & Fuses** | Verificación bit a bit de memoria flash y decodificación exitosa de fuses | [Captura 10](file:///home/danielpdiamon/PIC-k150-Programing/docs/capturas_hardware_k150/10_memory_and_fuses_verified.png) |

#### Documentos de Referencia Técnica:
* 📘 **Manual Paso a Paso para Agentes y Desarrolladores:** [`GUIA_PRUEBAS_HARDWARE_REAL_K150.md`](file:///home/danielpdiamon/PIC-k150-Programing/GUIA_PRUEBAS_HARDWARE_REAL_K150.md)
* 📊 **Reporte Técnico y Análisis de Protocolo:** [`REPORTE_VALIDACION_HARDWARE_PIC16F628A.md`](file:///home/danielpdiamon/PIC-k150-Programing/REPORTE_VALIDACION_HARDWARE_PIC16F628A.md)
* 🖼️ **Galería Completa de Evidencias:** [`docs/capturas_hardware_k150/`](file:///home/danielpdiamon/PIC-k150-Programing/docs/capturas_hardware_k150/)

### 2. Pruebas de Integración con Emulador Virtual Local (PTY)
La lógica del protocolo Java se prueba de manera determinista y automatizada en entornos de integración continua (CI) contra los emuladores K150 en C++ y Python:
```bash
./run_java_emulator_tests.sh cpp    # Ejecuta pruebas JUnit de ProtocoloP18A contra emulador C++
./run_java_emulator_tests.sh python # Ejecuta pruebas JUnit de ProtocoloP18A contra emulador Python
```


## 📦 Dependencias y librerías

El proyecto se basa en las siguientes tecnologías y recursos de código abierto:

### Librerías principales

#### usb-serial-for-android
- **Función**: Comunicación serial USB entre Android y hardware externo
- **Licencia**: MIT License
- **Autor**: Mike Wakerly (Google Inc.)
- **Repositorio**: [mik3y/usb-serial-for-android](https://github.com/mik3y/usb-serial-for-android)
- **Descripción**: Librería driver para comunicación con dispositivos seriales USB en Android, usando USB Host Mode disponible desde Android 3.1+

#### picprogrammer
- **Función**: Implementación de lógica de programación basada en protocolo P018
- **Repositorio**: [almost/picprogrammer](https://github.com/almost/picprogrammer)
- **Descripción**: Proyecto original que implementa el protocolo de programación KITSRUS P018

#### picpro
- **Función**: Implementación de múltiples versiones del protocolo KITSRUS
- **Licencia**: LGPL-3.0
- **Autor**: Adam Schubert (Salamek)
- **Repositorio**: [Salamek/picpro](https://github.com/Salamek/picpro)
- **Descripción**: Reescritura completa en Python 3 del programador KITSRUS con mejoras y correcciones

### Herramientas de desarrollo

#### Android Code Studio
- **Función**: IDE de desarrollo Android nativo para dispositivos móviles
- **Repositorio**: [AndroidCSOfficial/android-code-studio](https://github.com/AndroidCSOfficial/android-code-studio)
- **Descripción**: Plataforma potente para desarrollar aplicaciones Android directamente desde un dispositivo Android

#### AndroidIDE (versiones anteriores)
- **Función**: IDE móvil utilizado en versiones anteriores del proyecto
- **Sitio web**: [androidide.com](https://m.androidide.com/)
- **Repositorio**: [AndroidIDEOfficial/AndroidIDE](https://github.com/AndroidIDEOfficial/AndroidIDE)
- **Descripción**: IDE completo para desarrollo Android en dispositivos móviles

#### Termux
- **Función**: Emulador de terminal y entorno Linux para Android para pruebas locales, scripting y emulación de hardware
- **Licencia**: GPL-3.0
- **Repositorio**: [termux/termux-app](https://github.com/termux/termux-app)
- **Descripción**: Entorno Linux autocontenido que permite ejecutar herramientas de compilación, scripts Python para el emulador y la suite de pruebas locales de comunicación serial

### Servicios integrados

- **Firebase Crashlytics**: Reporte y análisis de errores en tiempo real
- **Firebase Analytics**: Análisis de uso y comportamiento de usuarios
- **Google AdMob**: Monetización mediante publicidad
- **Microsoft App Center**: Analytics y crash reporting adicional

## 🔗 Enlaces útiles

- 🌐 **KITSRUS - Página oficial**: [kitsrus.com](https://www.kitsrus.com)
- 📚 **Documentación Protocolo P018**: [KITSRUS Programmer Protocols](https://www.kitsrus.com/pic.html)
- 📱 **Aplicación en Google Play**: 

  <a href="https://play.google.com/store/apps/details?id=com.diamon.pic">
    <img src="https://upload.wikimedia.org/wikipedia/commons/7/78/Google_Play_Store_badge_EN.svg" alt="Get it on Google Play" width="200">
  </a>

## 📱 Otras aplicaciones del desarrollador en Google Play

Descubre otras aplicaciones educativas y herramientas de ingeniería electrónica desarrolladas por el autor en Google Play Store:

- 💻 **[C PIC Compiler](https://play.google.com/store/apps/details?id=com.diamon.ptc)**: Compila código C y ensamblador ASM para microcontroladores PIC directamente en Android.
- 💾 **[Flash SPI Tool](https://play.google.com/store/apps/details?id=com.diamon.curso)**: Herramienta para leer y escribir en memorias Flash SPI desde dispositivos Android.
- 🔌 **[EEPROM Flasher](https://play.google.com/store/apps/details?id=com.diamon.mini)**: Herramienta para leer y programar memorias EEPROM, Flash SPI y microcontroladores vía USB OTG.

## 🚀 Instrucciones de instalación

### Para usuarios

1. **Descarga desde Google Play Store**:
   - Visita [Google Play Store](https://play.google.com/store/apps/details?id=com.diamon.pic)
   - Instala la aplicación en tu dispositivo Android

2. **Configura el hardware**:
   - Conecta el programador PIC k150 a tu dispositivo Android mediante un cable USB OTG
   - La aplicación solicitará permisos USB automáticamente

3. **Comienza a programar**:
   - Abre la aplicación
   - Selecciona tu archivo HEX
   - Conecta el microcontrolador PIC al programador
   - Presiona el botón de programación

### Para desarrolladores

1. **Clona el repositorio**:
   ```bash
   git clone https://github.com/Danielk10/PIC-k150-Programing.git
   cd PIC-k150-Programing
   ```

2. **Abre el proyecto**:
   - Usa Android Studio o Android Code Studio
   - Abre el proyecto clonado
   - Espera a que Gradle sincronice las dependencias

3. **Configura el entorno**:
   - **JDK**: Java 11
   - **NDK**: 30.0.16248370 (instalado en `/tmp/android-sdk` por defecto)
   - **Build Tools**: 37.0.0
   - **Compile SDK**: 37

4. **Compila y prueba**:
   ```bash
   ./gradlew assembleDebug
   ```

    *   **Pruebas de Integración con Emulador Local:**
        Puedes validar la lógica de comunicación Java (`ProtocoloP18A.java`) contra el emulador virtual K150 en tu máquina local:
        ```bash
        ./run_java_emulator_tests.sh cpp    # Con emulador en C++
        ./run_java_emulator_tests.sh python # Con emulador en Python
        ```
        *(Este script inicia el emulador K150 en segundo plano, ejecuta las pruebas JUnit de `ProtocoloP18AIntegrationTest` mediante Gradle, y detiene el emulador al finalizar).*

    *   **Pruebas y Validación en Hardware Real (K150 + PIC16F628A):**
        Para reproducir las 7 fases del ciclo de vida en silicio físico conectado por USB-OTG mediante ADB:
        - Consulta la guía operativa completa: [`GUIA_PRUEBAS_HARDWARE_REAL_K150.md`](file:///home/danielpdiamon/PIC-k150-Programing/GUIA_PRUEBAS_HARDWARE_REAL_K150.md)
        - Revisa el análisis técnico y reporte de tramas: [`REPORTE_VALIDACION_HARDWARE_PIC16F628A.md`](file:///home/danielpdiamon/PIC-k150-Programing/REPORTE_VALIDACION_HARDWARE_PIC16F628A.md)

5. **Instala en dispositivo**:
   - Conecta tu dispositivo Android con depuración USB habilitada
   - Ejecuta desde Android Studio o:
   ```bash
   ./gradlew installDebug
   ```

6. **Prueba la aplicación**:
   - Conecta el programador PIC k150 mediante USB OTG
   - Carga un archivo HEX de prueba
   - Verifica la comunicación con el programador

## 👨‍💻 Autores y agradecimientos

### Desarrollador principal

**Danielk10**
- Desarrollador y mantenedor principal del proyecto
- Implementación de la interfaz Android y lógica de programación
- Integración del protocolo P018 con Android

### Agradecimientos especiales

- **Mike Wakerly y Google Inc.** - Por la excelente librería `usb-serial-for-android` que hace posible la comunicación USB
- **Colaboradores de picprogrammer** - Por la implementación de referencia del protocolo P018
- **Adam Schubert (Salamek)** - Por el proyecto `picpro` y la documentación del protocolo KITSRUS
- **Equipo de AndroidIDE** - Por proporcionar las herramientas de desarrollo móvil
- **Equipo de Android Code Studio** - Por el IDE de desarrollo actual
- **KITSRUS** - Por el desarrollo y documentación del protocolo P018 que permite la interoperabilidad estándar

## 🤝 Contribuciones

Las contribuciones son bienvenidas y apreciadas. Si deseas mejorar la aplicación o agregar nuevas características:

1. **Fork** el proyecto
2. Crea una **rama** para tu característica (`git checkout -b feature/AmazingFeature`)
3. **Commit** tus cambios (`git commit -m 'Add some AmazingFeature'`)
4. **Push** a la rama (`git push origin feature/AmazingFeature`)
5. Abre un **Pull Request**

### Guías de contribución

- Sigue las mejores prácticas de codificación Java/Android
- Realiza pruebas exhaustivas antes de enviar
- Documenta nuevas funcionalidades
- Mantén compatibilidad con API 24+
- Respeta la arquitectura del proyecto

## 📄 Licencia

Este proyecto está licenciado bajo la **GNU General Public License v3.0 (GPL-3.0)**.

### Resumen de la licencia

- ✅ **Uso comercial permitido**
- ✅ **Modificación permitida**
- ✅ **Distribución permitida**
- ✅ **Uso privado permitido**
- ⚠️ **Obligatorio**: Revelar código fuente de modificaciones
- ⚠️ **Obligatorio**: Mantener misma licencia en derivados
- ⚠️ **Obligatorio**: Incluir aviso de copyright y licencia

Para más detalles, consulta el archivo [LICENSE.txt](LICENSE.txt).

### Licencias de dependencias

| Proyecto | Licencia | Autor / Colaborador |
|----------|----------|---------|
| usb-serial-for-android | MIT | Google Inc. / Mike Wakerly |
| picpro | LGPL-3.0 | Adam Schubert (Salamek) |
| picprogrammer | LGPL-2.0 | Proyecto comunitario |
| Termux | GPL-3.0 | Fredrik Fornwall y colaboradores |
| Android Code Studio | Apache-2.0 / MIT | AndroidCSOfficial |

## 🛠️ Especificaciones técnicas

### Tecnologías utilizadas

- **Lenguaje**: Java 11
- **Framework**: Android SDK
- **Build System**: Gradle 9.6.0 (Gradle 9.x)
- **UI Framework**: Material Design Components
- **Comunicación**: USB Host API + usb-serial-for-android
- **Crash Reporting**: Firebase Crashlytics + App Center
- **Analytics**: Firebase Analytics + App Center Analytics

### Estructura del proyecto

```
PIC-k150-Programing/
├── app/                                # Módulo principal de la aplicación Android
│   ├── src/
│   │   ├── main/
│   │   │   ├── cpp/                    # Librería nativa C++ (bypass fdsan con alineación de 16 KB)
│   │   │   ├── java/                   # Código fuente en Java de la aplicación
│   │   │   │   └── com/diamon/
│   │   │   │       ├── billing/        # Integración con Google Play Billing (Compras In-App)
│   │   │   │       ├── chip/           # Modelado y especificaciones de chips PIC soportados
│   │   │   │       ├── datos/          # Procesamiento de archivos HEX/BIN y base de datos chipinfo.cid
│   │   │   │       ├── excepciones/    # Excepciones personalizadas para el flujo de comunicación
│   │   │   │       ├── managers/       # Gestores de hardware, UI, editor hex, diagnóstico y Pase Pro
│   │   │   │       ├── nucleo/         # Clases base y contratos de protocolo, archivos y publicidad
│   │   │   │       ├── pic/            # Actividad principal, aplicación y servicios Firebase
│   │   │   │       ├── politicas/      # Gestión de políticas de privacidad de la aplicación
│   │   │   │       ├── protocolo/      # Implementación del Protocolo P18A/P018/P016/P014
│   │   │   │       ├── publicidad/     # Módulos y adaptadores para Google AdMob
│   │   │   │       ├── tutorial/       # Guías visuales y renderizadores para GPUTILS y SDCC
│   │   │   │       └── utilidades/     # Clases utilitarias seguras para bytes, HEX y pantalla
│   │   │   ├── res/                    # Recursos de la interfaz (53 idiomas)
│   │   │   └── AndroidManifest.xml     # Manifiesto de Android (permisos USB, actividades, configuración)
│   │   └── test/                       # Suite de 133 pruebas JUnit (110 unitarias y 23 de integración con emulador K150)
│   └── build.gradle                    # Configuración del build a nivel de módulo
├── emulador_pic_k150/                  # Emulador virtual de hardware K150 en C++ y Python (PTY)
├── gradle/                             # Wrapper de Gradle y catálogo de versiones
│   └── libs.versions.toml              # Catálogo de dependencias (AGP 9.2.1, SDK 37)
├── docs/                               # Documentación técnica adicional y evidencias fotográficas
│   ├── capturas_hardware_k150/         # Galería de capturas de validación en hardware físico
│   └── imagenes_microbrn/              # Referencias visuales de orientación ZIF de MicroBrn
├── build.gradle                        # Configuración de compilación del proyecto raíz
├── settings.gradle                     # Ajustes del proyecto y habilitación del catálogo de plugins
├── setup-sdk.sh                        # Script automatizado para configurar Android SDK y NDK en /tmp
├── ejecutar_pruebas_con_emulador.sh    # Script principal de pruebas integradas Java + Emulador C++/Python
├── run_java_emulator_tests.sh          # Alias directo de ejecución de pruebas con emulador
├── sincronizacion_protocolo_k150_android.md # Arquitectura de sincronización USB-OTG vs PC Linux/DTR
├── GUIA_PRUEBAS.md                     # Guía de pruebas unitarias y de integración con el emulador
├── GUIA_PRUEBAS_HARDWARE_REAL_K150.md  # Manual exhaustivo de pruebas en hardware real por ADB y USB-OTG
├── GUIA_CONFIGURACION_PLAY_CONSOLE_MONETIZACION.md # Guía de monetización híbrida y Google Play Console
├── REPORTE_VALIDACION_HARDWARE_PIC16F628A.md # Certificación técnica y análisis de tramas en PIC16F628A
├── RELEASE_NOTES_v2.9.16.md             # Notas de lanzamiento vigentes (v2.9.16)
├── GEMINI.md                           # Guía de desarrollo, compilación y arquitectura para agentes/devs
├── LICENSE.txt                         # Licencia de código abierto del proyecto (GPL-3.0)
└── README.md                           # Documentación general del proyecto (este archivo)
```

## 📱 Capturas de pantalla

<div align="center">

<table>
  <tr>
    <td align="center">
      <img src="captura1.jpg" width="350" alt="Pantalla principal">
      <br>
      <em>Pantalla principal</em>
    </td>
    <td align="center">
      <img src="captura2.jpg" width="350" alt="Selección de dispositivos">
      <br>
      <em>Selección de dispositivos</em>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="captura3.jpg" width="350" alt="Menú">
      <br>
      <em>Menú</em>
    </td>
    <td align="center">
      <img src="captura4.jpg" width="350" alt="Proceso de programación">
      <br>
      <em>Proceso de programación</em>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="captura5.jpg" width="350" alt="Leer memoria">
      <br>
      <em>Leer memoria</em>
    </td>
    <td align="center">
      <img src="captura6.jpg" width="350" alt="Opciones avanzadas">
      <br>
      <em>Opciones avanzadas</em>
    </td>
  </tr>
  <tr>
    <td align="center" colspan="2">
      <img src="captura7.jpg" width="350" alt="ISCP">
      <br>
      <em>ICSP</em>
    </td>
  </tr>
</table>

</div>

## 🔮 Roadmap

- [x] Soporte para protocolos KITSRUS P18A, P018, P016 y P014 con selector de alto contraste
- [x] Interfaz de configuración de fuses avanzada y vector de depuración ICD
- [x] Diagnóstico de hardware en vivo con prueba de voltajes 13V/5V y sensores ZIF
- [x] Editor Hexadecimal interactivo en tarjetas con decodificación Little-Endian
- [x] Autodetección de PIC por Device ID en silicio y reconexión USB en vivo
- [x] Internacionalización en 53 idiomas
- [ ] Soporte para familias adicionales de microcontroladores PIC (PIC24 / dsPIC)
- [ ] Modo batch para programación secuencial múltiple
- [ ] Modo offline con caché de configuraciones avanzadas

## 📞 Soporte y contacto

Si encuentras algún problema o tienes sugerencias:

- 🐛 **Reportar bugs**: [GitHub Issues](https://github.com/Danielk10/PIC-k150-Programing/issues)
- 💡 **Sugerencias**: [GitHub Discussions](https://github.com/Danielk10/PIC-k150-Programing/discussions)
- 📧 **Email**: [Contacto mediante Google Play](https://play.google.com/store/apps/details?id=com.diamon.pic)

---

## ☕ Apoyo y Donaciones

Si este proyecto te ha sido de utilidad y deseas apoyar el desarrollo continuo:

[![Buy Me A Coffee](https://img.buymeacoffee.com/button-api/?text=Cómprame%20un%20café&emoji=☕&slug=danielpdiai&button_colour=FFDD00&font_colour=000000&font_family=Cookie&outline_colour=000000&coffee_colour=ffffff)](https://buymeacoffee.com/danielpdiai)
[![Support me on Ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/danieleliasdiamonvazquez)

---

<div align="center">

**Hecho con ❤️ por Danielk10**

**Powered by Android · KITSRUS Protocol P018 · Open Source**

[![Star on GitHub](https://img.shields.io/github/stars/Danielk10/PIC-k150-Programing?style=social)](https://github.com/Danielk10/PIC-k150-Programing)
[![Fork on GitHub](https://img.shields.io/github/forks/Danielk10/PIC-k150-Programing?style=social)](https://github.com/Danielk10/PIC-k150-Programing/fork)

</div>
