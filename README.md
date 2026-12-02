# SOLO SYSTEM — EXTREME PROTOCOL

Interfaz web experimental inspirada en el Sistema de Solo Leveling. La prioridad es separar el motor de reglas de la presentación visual y no confundir una declaración del jugador con una misión verificada.

## Estructura
- `index.html`: estructura de la terminal del jugador.
- `styles.css`: interfaz holográfica responsive.
- `app.js`: eventos, renderizado y persistencia local.
- `index.js`: motor de reglas, misiones, ciclos, pruebas y progresión.

## Qué funciona en esta etapa
- Misiones diarias asignadas por el Sistema con estado individual.
- Presentación de una declaración con descripción y archivo de evidencia.
- Estados diferenciados: asignada, declarada/pendiente, aprobada y fallida.
- Prueba aleatoria de conocimiento con explicación.
- Atributos, puntos de nivel, rango, EXP, racha y registro preparados en el modelo.
- Ciclo diario y persistencia local en el navegador.
- Interfaz adaptable a móvil y escritorio.

## Límite importante: verificación
Esta versión **no tiene backend ni revisión externa**. Los archivos seleccionados no se suben a ningún servidor; solo se conserva su nombre y metadatos en el navegador. Por eso:
- Una misión presentada queda como `DECLARED / PENDING REVIEW`.
- Una declaración o una foto no se consideran prueba concluyente.
- No se otorga EXP por misiones reales hasta incorporar un proceso de validación fiable.
- Los datos de `localStorage` pueden ser modificados por el usuario; no es un almacenamiento anti-trampas.

No se debe describir esta etapa como un sistema anti-cheat seguro. La siguiente fase técnica necesaria es backend con autenticación, almacenamiento de evidencias, historial inmutable y validadores adecuados por tipo de misión.

## Seguridad del jugador
La dificultad EXTREME no autoriza privación de sueño o comida, ejercicio peligroso, entrenar con dolor ni castigos económicos. Las rutinas físicas deben adaptarse al nivel inicial, progresar gradualmente y contemplar enfermedad y emergencias.

## Ejecutar
Publicar en GitHub Pages o servir la carpeta mediante un servidor estático local. Se usa JavaScript ES Modules (`type="module"`).

**Build:** 0.2.0 — Core engine + evidence workflow
