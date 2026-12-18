---
description: estructura de packages de un proyecto Java
---
La estructura de packages de los proyectos en Java tiene que ser la siguiente:

Nombre del package: cat.politecnicllevant.videoteca

Estructura de carpetas dentro del package: cat.politecnicllevant.videoteca

controller: Controladores del proyecto donde irán todos los endpoints. Nomenclatura: XXXController.java
domain: Dominio del proyecto. Nomenclatura: XXX
service: Servicios del proyecto. Nomenclatura: XXXService.java
util: Clases de utilidades varias y transversales del proyecto.
dto: DTOs del proyecto. Nomenclatura XXXDto.java
repository: repositorios del proyecto. Nomenclatura: XXXRepository.java
entity: Entidades de persistencia en la BBDD del proyecto. Nomenclatura: XXXEntity.java