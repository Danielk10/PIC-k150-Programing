# Notas de lanzamiento — v2.9.15 (versionCode 69)

Fecha: 30 de noviembre de 2026

## Español

- Corrige el cierre inesperado al abrir la app en Android 12 (SwitchCompat / Modo ICSP).
- El interruptor Modo ICSP usa ahora gráficos propios, sin depender de recursos de AppCompat.
- Se refuerza el empaquetado de recursos para evitar Resources$NotFoundException.
- Mejoras de estabilidad general.

## English

- Fixes the crash on app launch on Android 12 (SwitchCompat / ICSP mode).
- The ICSP mode switch now uses its own graphics and no longer depends on AppCompat resources.
- Hardened resource packaging to prevent Resources$NotFoundException.
- General stability improvements.

## Crashlytics

Issue `857da16195dd070f687c07a80e369d06` (FATAL, OPEN):
`activity_main.xml` → `SwitchCompat` → `abc_switch_thumb_material` →
`abc_btn_switch_to_on_mtrl_00012` ausente.

Corrección: drawables propios `switch_thumb_icsp` / `switch_track_icsp` y
`shrinkResources false` + `res/raw/keep.xml` como barreras adicionales.
