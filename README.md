# LEVELING — Android

Aplicación Android nativa con estética de interfaz holográfica inspirada en Solo Leveling.

## Funciones actuales
- Misión diaria: 100 flexiones, 100 abdominales, 100 sentadillas y 10 km en 24 horas.
- Registro de repeticiones y distancia en tramos de 100 metros.
- EXP, niveles y rangos E, D, C, B, A, S y Nacional.
- Recompensa única al completar la misión diaria y seguimiento de rachas.
- Logros desbloqueables con recompensas reclamables una sola vez.
- Inventario persistente y equipamiento de títulos.
- Tienda cosmética con compras usando monedas ganadas en el juego.
- Desafío diario de participación y desafío semanal de 1.000 acciones.
- Guardado local con Android DataStore: progreso, monedas, EXP, inventario, títulos, logros y desafíos.
- Recordatorio Android diario mediante WorkManager.

## Pendiente
- Registro e inicio de sesión.
- Sincronización entre dispositivos.
- Ranking global y ligas competitivas entre usuarios.
Estas funciones requieren una instancia propia de Supabase. No se conectan bases de otros proyectos.

## Compilación
JDK 17, Android SDK 35 y Gradle 8.9. GitHub Actions compila el APK debug y lo publica como artefacto `leveling-debug-apk`.

## Nota de uso
Las cantidades de la misión reproducen el reto ficticio de la obra. La app permite registrar el progreso por partes y no debe incentivar entrenar con dolor, enfermedad o agotamiento.
