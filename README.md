# Pulso Campus

Prototipo de monitoreo de servicios institucionales con backend Spring Boot y una interfaz en español. Muestra qué servicios tienen señales de fallo, agrupa errores de resolución de nombres y propone una ruta de comprobación con evidencia y límites explícitos.

## Estado

Prototipo 0.2. Código disponible en este repositorio. Incluye una demostración sintética y sondas HTTP para URLs configuradas. No hay todavía validación en una red universitaria ni resultados de un estudio con usuarios. La meta de detectar anomalías en menos de 30 minutos sigue siendo un objetivo de investigación.

No captura paquetes, descubre equipos ni escanea rangos de red. El enfoque es interpretar comprobaciones de servicios. El monitoreo por servicios ya existe en otros productos; el aporte por evaluar es la comprensión y el tiempo hasta elegir una primera comprobación correcta.

## Ejecutar

Requisitos: JDK 21 o superior y Maven 3.6.3 o superior. Se usa Spring Boot 4.0.10. En este equipo se comprobó con JDK 25 y el Maven de IntelliJ IDEA.

En PowerShell, desde esta carpeta:

```powershell
.\iniciar.ps1
```

O desde `backend` con Maven instalado:

```bash
mvn spring-boot:run
```

Abre `http://127.0.0.1:8085`. Usa Ctrl+C para detenerlo. La primera compilación necesita descargar las dependencias que no estén en la caché de Maven.

## Probar la experiencia

1. Explora la demo inicial: tres servicios presentan fallos de resolución y el correo permanece operativo.
2. Pulsa **Entender y atender** y consulta hipótesis, pasos y evidencia.
3. Marca **Me encargo de revisarlo**. El incidente queda en atención, pero el fallo no desaparece.
4. Descarga un informe. En DEMO indica expresamente que los datos son simulados.
5. Prueba los escenarios de demora, error del portal y funcionamiento normal.
6. Abre un servicio para consultar su historial y referencia de latencia.

Cambiar de escenario reinicia el historial sintético. No interviene en una red real.

## Exportar evidencia por servicio

Abre un servicio y pulsa **Descargar historial CSV**. Descarga hasta las 60 lecturas disponibles, en orden cronológico, con modo DEMO/LIVE, escenario, hora UTC, resultado, latencia, detalle y fecha de exportación. Los fallos conservan la duración de la comprobación; esa cifra no es una respuesta satisfactoria del servicio. El CSV usa UTF-8 y punto y coma. El modo DEMO se indica en cada fila. Las cadenas se entrecomillan y los prefijos de fórmula se protegen para su lectura en una hoja de cálculo.

También puedes consultar JSON: `GET /api/services/campus/history?limit=10`. El límite permitido es de 1 a 60; por defecto JSON entrega 30 y CSV 60. Un servicio desconocido devuelve 404 y un límite inválido 400. El historial se toma en una instantánea y se conserva inmutable durante la descarga.

## Conectar sondas reales

En `backend/src/main/resources/application.properties`, configura endpoints autorizados:

```properties
monitor.mode=LIVE
monitor.targets[0].id=campus
monitor.targets[0].name=Campus virtual
monitor.targets[0].audience=Clases y actividades
monitor.targets[0].url=https://tu-servicio/health
```

Reinicia el proceso. En LIVE no se generan historiales de ejemplo. Cada sonda hace HEAD con tiempo límite. Se consideran correctas las respuestas 2xx y 3xx; las redirecciones no se siguen. El endpoint debe aceptar HEAD. No se verifica autenticación ni un recorrido completo de usuario.

Se esperan lecturas reales antes de confirmar un incidente. La agrupación de errores DNS es una pista desde ese punto de observación, no una prueba de que un resolvedor concreto sea la causa.

## Detección y recuperación

- Tres observaciones consecutivas del mismo tipo confirman el fallo o la demora.
- Dos observaciones correctas recuperan el estado.
- Tras cinco muestras correctas se aprende la latencia habitual con mediana y MAD, hasta veinte muestras aceptadas.
- Umbral: máximo de mediana por 2.5, mediana más 150 ms y mediana más seis MAD. Regla inicial pendiente de calibración.
- Hasta 60 lecturas por servicio, 30 eventos y 50 incidencias archivadas, en memoria.
- El ciclo espera cinco segundos después de terminar las sondas. No garantiza detección en quince segundos.

## API

| Método | Ruta | Función |
| --- | --- | --- |
| GET | `/api/dashboard` | Lecturas, incidencias y actividad. |
| GET | `/api/services/{id}/history?limit=30` | Últimas lecturas y origen en JSON. |
| GET | `/api/services/{id}/history.csv?limit=60` | Evidencia CSV por servicio. |
| POST | `/api/demo/scenario` | Solo DEMO. Cuerpo `{"scenario":"NORMAL"}`. |
| POST | `/api/incidents/{id}/acknowledge` | Atención sin resolver el fallo. |
| GET | `/api/incidents/{id}/report` | Informe de la incidencia. |

## Validación

```powershell
.\iniciar.ps1 -Probar
```

O `mvn test` desde `backend`. Las pruebas cubren confirmación, recuperación, latencia, agrupación, reconocimiento y conservación de evidencia. Una prueba usa un servidor HTTP local real que pasa de 503 a 200.

Se añadieron pruebas de historial acotado, ausencia de lecturas inventadas en LIVE, exportación CSV y protección de fórmulas. La comprobación funcional adicional se ejecuta con `python pruebas/comprobar_api.py --base http://127.0.0.1:8085` sobre una instancia DEMO. Cambia temporalmente sus escenarios y los restaura al terminar.

## Límites y siguientes pasos

El historial se borra al reiniciar. Se escucha solo en 127.0.0.1 y no hay cuentas de usuario. Un despliegue compartido requiere persistencia, autenticación, permisos y manejo de mantenimiento. No calcula personas afectadas ni asegura una causa raíz. No hay SNMP, sondas por sede ni notificaciones externas.

El estado HTTP no sustituye una prueba funcional. Una sola ubicación no demuestra disponibilidad desde todo el campus.

- [Enfoque de investigación](docs/investigacion.md)
- [Arquitectura](docs/arquitectura.md)
- [Estado](docs/estado.md)

## Origen del trabajo

Esta versión recupera y amplía el prototipo local Pulso Campus que ya existía. Conserva el [planteamiento original del repositorio](docs/planteamiento-original.md) como contexto de investigación; las sondas HTTP no son todavía un recolector SNMP. El objetivo de menos de 30 minutos continúa pendiente de validación en campus.
