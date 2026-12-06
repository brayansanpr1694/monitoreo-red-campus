# Enfoque de investigación

## Problema

Un equipo de soporte puede disponer de señales técnicas sin comprender qué comprobación conviene realizar primero. Se estudiará si explicar las señales y agrupar patrones reduce el tiempo hasta una primera acción correcta.

## Aporte propuesto

Una experiencia orientada a servicios del campus: resumen comprensible, evidencia consultable, hipótesis limitada y ruta de comprobación. No se afirma novedad mundial del monitoreo por servicios ni de la correlación.

## Pregunta evaluable

Con las mismas observaciones e incidentes, ¿un panel con explicaciones y rutas guiadas reduce el tiempo hasta elegir una primera comprobación correcta frente a una lista técnica de métricas y eventos?

## Estudio propuesto

Preparar casos equivalentes de resolución fallida, error HTTP, demora y fallo transitorio. Definir antes del ensayo qué respuestas son correctas. Alternar el orden de las interfaces y usar variantes equivalentes para reducir el aprendizaje del caso.

Medir tiempo desde que se muestra la incidencia hasta la respuesta, corrección de la primera comprobación y comprensión del alcance. Registrar experiencia previa, instrucciones, errores y casos no completados. Presentar distribuciones y medianas sin atribuir mejoras antes de tener datos.

La comparación inicial debe usar exactamente los mismos datos. Comparar directamente con Wireshark introduciría diferencias de propósito, preparación y señales disponibles que dificultan interpretar el resultado.

## Dos tiempos distintos

La detección se mide desde el inicio conocido del fallo hasta la confirmación del detector. La atención incluye comprender el incidente y elegir una acción. Una interfaz más clara no demuestra por sí sola detección más rápida.

La meta de menos de 30 minutos requiere fallos de inicio conocido en un laboratorio o piloto autorizado e intervalos documentados. El historial precargado de la demo no la valida.

## Riesgos de interpretación

La agrupación DNS sugiere una comprobación compartida, sin demostrar causalidad. El umbral de latencia es una heurística, no un modelo entrenado. Deben medirse falsos positivos, cambios de carga y mantenimiento.

## Referencias

- [Wireshark](https://www.wireshark.org/faq): analizador de protocolos.
- [Zabbix](https://www.zabbix.com/documentation/current/en/manual/it_services): monitoreo por servicios existente.
- [Spring Boot 4.0](https://docs.spring.io/spring-boot/4.0/system-requirements.html).
