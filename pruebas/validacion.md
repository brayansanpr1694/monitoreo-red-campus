# Validación de la versión 0.2

Código revisado y pruebas repetidas el 6 de diciembre de 2026. Se recuperó el prototipo local 0.1 y se añadió exportación de historial por servicio.

## Automatizada

- Maven: diecisiete pruebas Java completadas sin fallos (doce existentes y cinco de historial/exportación).
- Compilación y empaquetado del ejecutable Spring Boot completados.
- Sintaxis de JavaScript comprobada con Node.
- Recorrido de la API de una instancia Spring Boot real: escenarios DNS, normal, demora y error HTTP; reconocimiento; informe; rechazo de escenario nulo.
- Prueba LIVE con un servidor HTTP local: tres respuestas 503 confirman el fallo; dos respuestas 200 recuperan el estado y conservan la evidencia 503.
- API del JAR ejecutable: historial JSON con límite, CSV de dos muestras con origen DEMO y evidencia 503, 404 para servicio desconocido y 400 para límites cero, mayores a 60 y no numéricos.

## Navegador (revisión previa de la versión 0.1)

Las observaciones siguientes corresponden a la revisión del 27 de noviembre; no se repitió la revisión visual en esta entrega 0.2. Se comprobó la sintaxis JavaScript y la API de la nueva descarga.

- Panel conectado al backend y contenido identificado como simulación.
- Navegación entre resumen y servicios.
- Escenario normal y escenario con HTTP 503.
- Apertura de ruta guiada, despliegue de evidencia y reconocimiento sin resolver el fallo.
- Revisión visual a 1280 px y a 390 px; sin desbordamiento horizontal en las mediciones realizadas.
- Escenarios de prueba ocultables para priorizar la incidencia en móvil.
- Sin errores o advertencias en los registros de navegador consultados.

## Límites

No es una auditoría exhaustiva de accesibilidad, carga ni compatibilidad. No se ejecutó contra servicios reales de una universidad. No hay resultados de una prueba con operadores ni un resultado medido de reducción del tiempo de detección.
