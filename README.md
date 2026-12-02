# LEVELING — Android

Aplicación Android nativa inspirada en la progresión RPG de Solo Leveling, enfocada en desarrollar fuerza, resistencia, disciplina y constancia de forma gradual y segura.

## Estado

Primera base Android creada. Incluye interfaz Compose, misiones físicas adaptables por nivel inicial, progreso RPG local, EXP, monedas, racha y una sección de ligas preparada visualmente. El ranking mostrado en esta primera versión es una vista de ejemplo local, no un ranking global conectado.

## Requisitos

- Android Studio reciente
- JDK 17
- Android SDK 35
- Gradle 8.9 (el workflow de GitHub Actions lo configura automáticamente)

## Abrir

1. Clonar este repositorio.
2. Abrir la carpeta en Android Studio.
3. Esperar la sincronización de Gradle.
4. Ejecutar la configuración `app` en un emulador o dispositivo Android.

## Generar APK

El workflow `.github/workflows/android-apk.yml` compila un APK debug en cada push a `main`. El APK queda disponible como artefacto de GitHub Actions.

También se puede compilar desde Android Studio con **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

## Próximas etapas

- Persistencia local Room y sincronización segura.
- Registro e inicio de sesión.
- Ranking global y ligas competitivas con backend.
- Verificación de retos y prevención de trampas.
- Notificaciones y permisos Android opcionales.
- Seguimiento de actividad y planes personalizados.

## Seguridad y entrenamiento

Las misiones iniciales son conservadoras y ajustables. La app no debe premiar entrenar con dolor, ignorar lesiones, privarse de sueño ni hacer ejercicio excesivo. Los días de recuperación forman parte del progreso.
