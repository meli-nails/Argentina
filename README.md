# LEVELING — Android
## Implementado en 0.2.0
- Misión diaria de Jinwoo: 100 flexiones, 100 abdominales, 100 sentadillas y 10 km de carrera en 24 horas.
- Registro de repeticiones y distancia en tramos de 100 metros.
- Persistencia Android DataStore: EXP, monedas, acciones, rachas, días completos y desafíos.
- Niveles, rangos, puntuación personal y desafío diario.
- Recordatorio Android mediante WorkManager y permiso de notificaciones.
- El ranking global no se simula: requiere cuentas y backend.
## Pendiente
Registro/inicio de sesión, sincronización y clasificación mundial requieren una instancia propia de Supabase. No se reutilizan bases de otras aplicaciones.
## Compilación
JDK 17, Android SDK 35 y Gradle 8.9. GitHub Actions publica el APK debug como artefacto leveling-debug-apk.
La misión reproduce cantidades ficticias de una obra. No entrenes con dolor ni uses castigos físicos reales.