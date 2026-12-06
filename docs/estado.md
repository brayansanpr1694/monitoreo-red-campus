# Estado de la implementación

## Implementado

- Backend Spring Boot con API REST e interfaz en español.
- Resumen, servicios, actividad y detalle guiado.
- Cuatro escenarios sintéticos separados del modo real.
- Sondas HEAD de URLs HTTP/HTTPS explícitas.
- Fallos consecutivos y referencia de latencia propia del servicio.
- Agrupación de errores de resolución en varios servicios.
- Reconocimiento de atención e informe descargable.
- API de historial por servicio con límite de 1 a 60 muestras.
- Exportación CSV con origen DEMO/LIVE y enlace desde el detalle del servicio.
- Pruebas automatizadas con un servidor HTTP local real.

## Pendiente validar

Comprensión y tiempo hasta una primera comprobación correcta con usuarios; precisión de reglas en una red real; lectores de pantalla; despliegue compartido.

## No implementado

Persistencia, usuarios, permisos, notificaciones, captura de tráfico, descubrimiento, SNMP y sondas distribuidas. No existe un resultado medido de reducción del tiempo de detección en un campus.
