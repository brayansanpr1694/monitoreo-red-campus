# Arquitectura

El navegador carga HTML, CSS y JavaScript desde Spring Boot y consulta la API cada cinco segundos mientras la pestaña está visible. Las observaciones e incidencias se conservan en memoria.

## Componentes

`HttpProbe` consulta las URLs declaradas con tiempo límite, validación TLS y sin seguir redirecciones. Las sondas LIVE usan hilos virtuales para mantener disponible el panel durante I/O.

`AnomalyDetector` mantiene la referencia de latencia y aplica confirmación y recuperación. `MonitorService` organiza historial, agrupación y explicaciones mediante reglas. `MonitorController` expone lecturas, escenarios y acciones.

## Flujo

URL configurada o escenario sintético → observación → detector por servicio → agrupación → incidencia con evidencia → API → panel guiado.

## Decisiones

- DEMO y LIVE se eligen al iniciar; no se mezclan sus datos.
- No se pueden registrar URLs arbitrarias mediante la API.
- Las explicaciones son reglas revisables. No se envían datos a modelos externos.
- Reconocer un incidente no cambia la salud del servicio.
- Al cerrarlo se conserva su evidencia de fallo.
- El detalle técnico se presenta en desplegables.

## Pendientes

Persistencia, cuentas, permisos, mantenimiento, reglas configurables, notificaciones, observación desde varias ubicaciones y pruebas funcionales de servicios. No se presentan como implementados.
