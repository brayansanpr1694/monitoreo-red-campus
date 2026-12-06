# Sistema de monitoreo de red — Proyecto de investigación

Proyecto de investigación para un backend en **Java / Spring Boot** que detecte anomalías y monitoree en tiempo real la red de un campus institucional.

> Estado: **fase de investigación**. Todavía no hay código; este repositorio reúne el planteamiento, los requisitos y el diseño propuesto. El desarrollo empieza después de cerrar esta fase.

## Problema

Hoy las anomalías de la red de un campus se detectan tarde, a veces horas después de ocurrir.

## Objetivo

Reducir el tiempo de detección de anomalías de horas a **menos de 30 minutos**, con una API REST y un panel de alertas.

## Diseño propuesto (aún no implementado)

```
Equipos de red ──► Recolector ──► Backend Spring Boot ──► Detección de anomalías ──► Alertas
                                        │
                                        └──► API REST ──► Panel
```

| Pieza | Propuesta |
|---|---|
| Backend | Java + Spring Boot |
| Interfaz | API REST |
| Salida | Panel de alertas |

## Avance

- [x] Planteamiento del problema y objetivo (curso Investigación II, Corporación Universitaria Iberoamericana)
- [ ] Revisión de fuentes de datos de la red (SNMP, registros de los equipos)
- [ ] Prototipo del recolector
- [ ] Primera versión de la API REST
- [ ] Reglas de detección y alertas

---
Autor: [Brayan Santamaría](https://brayansantamaria.dev)

