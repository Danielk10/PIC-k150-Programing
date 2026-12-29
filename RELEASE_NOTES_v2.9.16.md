# PIC k150 Programming v2.9.16 · Android · 70

29 de diciembre de 2026 / December 29, 2026

## Español

- Si falta el selector de documentos de Android, la app intenta abrir archivos HEX y BIN con otro gestor. Cuando no se puede abrir o guardar un archivo, el registro indica cómo habilitar el selector.
- WebView reserva un perfil independiente si el proceso anterior de la app todavía está cerrándose.
- La selección de chip y la consulta del modelo del programador se ejecutan en segundo plano. El K150 debe confirmar el chip elegido antes de que se habiliten la lectura, el borrado y la programación. Si el puerto recibe datos sin parar, la inicialización se interrumpe.

## English

- If the Android document picker is missing, the app tries another file manager for HEX and BIN files. When opening or saving is unavailable, the log explains how to enable the picker.
- WebView reserves a separate profile if the previous app process is still shutting down.
- Chip selection and programmer model queries run in the background. Reading, erasing and programming become available once the K150 confirms the selected chip. Initialization stops if the USB port keeps receiving data continuously.
