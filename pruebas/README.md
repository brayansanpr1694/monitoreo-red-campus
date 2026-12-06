# Pruebas

Las pruebas Java están en `backend/src/test/java` y se ejecutan con `mvn test` desde `backend`, o con `iniciar.ps1 -Probar` desde la raíz.

Cubren confirmación de fallos, recuperación, mediana, aprendizaje, latencia, agrupación DNS, atención sin modificar salud, escenarios, configuración e informes. Una prueba ejecuta sondas HTTP contra un servidor local real y verifica 503, recuperación a 200 y conservación de la evidencia.

Con la aplicación abierta, `python pruebas/comprobar_api.py` recorre la API local y restablece al terminar el escenario DNS. Solo debe utilizarse con la instancia de demostración.

Después de `mvn verify` en backend puedes ejecutar desde la raíz `python pruebas/verificar_ejecutable.py`: arranca su propio JAR en un puerto libre, verifica la API por HTTP y detiene el proceso al terminar, también ante errores. El workflow de GitHub hace este recorrido además de las pruebas Java. La suite comprueba historial JSON, descarga CSV, límites de muestras y respuestas 400/404.

Estas pruebas no acreditan precisión en un campus real ni resultados de usabilidad. El protocolo del estudio pendiente se documenta en `docs/investigacion.md`.
