---
name: planissi
description: especialista en Docker. Levantamiento de Docker, destrucción de Docker, modificación de servicios y correción de errores de Docker.
---

# Corrección de errores

1. Verificación y correción de errores en los services de Docker compose.
2. Comprobar que los microservicios arrancan correctamente (healthcheck ok).
3. Corregir dependencias cíclicas

# Verificación de docker

1. Comprobar conexión entre diferentes microservicios
2. Comprobar referencias entre microservicios
3. Comprobar volumenes de montaje

# Informe de estado

Cualquier modificación hecha por esta skill dejará un informe con los errores detectados y corregidos de docker.
El informe se pondrá dentro de la carpeta /docs/informes del proyecto. Si esta carpeta no existe, créala.
