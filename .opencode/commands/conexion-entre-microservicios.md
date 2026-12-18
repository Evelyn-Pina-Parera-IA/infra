---
description: Conexiones síncronas entre microservicios Java
agent: plan
---

# Conexiones síncronas entre microservicios Java
Las conexiones síncronas entre microservicios de Java usarán la anotación de Spring Boot 4 @HttpExchange para crear el cliente.
1. Se creará el package client si no está creado. Por ejemplo: cat.politecnicllevant.videoteca.client
2. Se creará el archivo con el nombre del microservicio destino. Por ejemplo, si queremos conectar Movies con Actors se creará una clase ActorsClient.java dentro de Movies.
3. Aplicaremos la anotación @HttpExchange dentro de la clase ActorsClient.java y llamaremos a los endpoints del microservicio remoto mediante los métodos HTTP:
   @GetExchange: para GET requests
   @PostExchange: para POST requests
   @PutExchange: para PUT requests
   @DeleteExchange: para DELETE requests
   @PatchExchange: para PATCH requests
4. El nombre de cada método tiene que ser igual en el cliente que en el destino. Por ejemplo, si ActorsController tiene un endpoint llamado /actors/findAll del método "findAllActors", en Movies el método se llamará también "findAllActors".
5. La anotación @HttpExchange se hara dentro de una interfaz, no una clase Java. Se declarán los métodos dentro de la interfaz.