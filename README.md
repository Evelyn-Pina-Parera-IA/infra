# Infraestructura Videoteca

Este repositorio contiene toda la infraestructura y configuración del proyecto Videoteca, excluyendo el código fuente de los microservicios (que vive en `videoteca/services/`).

## Contenido

- `docker-compose.yaml` — stack de servicios locales: MariaDB, phpMyAdmin, Kafka broker, Eureka, Gateway, Kafka UI, Movies, Frontend.
- `.memory/` — arquitectura, decisiones, learnings y estado actual del proyecto (memoria compartida entre agentes).
- `.opencode/` — plugins, skills, reglas y comandos de OpenCode.
- `docs/` — informes de estado (planissi, etc.).
- `resources/` — scripts SQL de siembra de la base de datos.

## Servicios en el compose

| Servicio | Puerto host | Rol |
|----------|-------------|-----|
| mariadb | 127.0.0.1:3306 | Base de datos del proyecto |
| phpmyadmin | 127.0.0.1:8080 | Gestor web de la BD |
| kafka-broker | 127.0.0.1:9092 | Broker Kafka (KRaft) |
| kafka-ui | 127.0.0.1:8081 | UI web para Kafka |
| eureka | 127.0.0.1:8761 | Registro de servicios |
| gateway | 127.0.0.1:8090 | API Gateway |
| movies | 127.0.0.1:8083 | Catálogo de películas |
| frontend | 127.0.0.1:3001 | Frontend Nuxt 3 |

Todos los puertos están expuestos solo en `127.0.0.1` (no a la LAN).
