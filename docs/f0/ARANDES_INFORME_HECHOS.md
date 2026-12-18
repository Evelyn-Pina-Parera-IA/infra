INFORME DE HECHOS - ARANDES VIDEOTECA
======================================

Fecha: Mon Nov 23 2026

1. COHERENCIA DE TODOS LOS REPOSITORIOS
----------------------------------------

HECHO: El directorio raíz /Users/joangalmesriera/Development/projects/IA_proves/videoteca
no contiene ningún archivo .git.
ORIGEN: Comando `ls -la` sobre el directorio raíz (ver arriba).
ESTADO: SIN MEDIR - No hay repositorio git raiz queifique la coherencia.

HECHO: Ningún microservicio individual contiene directorio .git propio.
Servicios verificados: actors, movies, notifications, kafka, eureka, gateway, frontend.
Comando: `ls /services/*/.git` sobre cada directorio de microservicio.
RESULTADO: Todos regresaron "No .git en [servicio]".
ESTADO: SIN MEDIR - No hay repositorios git a nivel de microservicio.

2. SECRETS O VARIABLES SENSIBLES EXPUESTAS EN CADA MICROSERVICIO
-----------------------------------------------------------------

HECHO: El microservicio actors tiene contraseña hardcoded en configuración.
FICHERO: actors/src/main/resources/application.yml, línea 12.
CONTENIDO: `password: videoteca_dev`
ORIGEN: Lectura directa del fichero application.yml.
NIVEL: CRITICO - Contraseña hardcoded visible en el código fuente.

HECHO: El microservicio movies tiene configuración de contraseña con valor por defecto.
FICHERO: movies/src/main/resources/application.yml, línea 22.
CONTENIDO: `password: ${DB_PASSWORD:videoteca_dev}`
ORIGEN: Lectura directa del fichero application.yml.
NOTA: Utiliza variable de entorno DB_PASSWORD con default "videoteca_dev" si no está establecida.
NIVEL: ALTO - Valor por defecto de contraseña en configuración.

HECHO: El microservicio notifications no tiene secretos hardcoded fijados por defecto.
FICHERO: notifications/src/main/resources/application.yml, líneas 8-9.
CONTENIDO: Comentario "username y password NO se fijan por defecto: no hay secretos hardcoded".
Adicional: host usa `${SPRING_MAIL_HOST:localhost}`, port usa `${SPRING_MAIL_PORT:25}`.
ORIGEN: Lectura directa del fichero application.yml.
NIVEL: BAJO - Configuración explícita sin credenciales hardcoded.

HECHO: El microservicio kafka no tiene contraseñas o secretos hardcoded en código fuente principal.
FICHERO: kafka/src/main/resources/application.yml.
CONFIGURACION: Usa variables de entorno con defaults:
  - `KAFKA_BOOTSTRAP_SERVERS: localhost:9092`
  - `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://eureka:8761/eureka/`
ORIGEN: Lectura directa del fichero application.yml.
NIVEL: BAJO - Sin credenciales hardcoded detectadas.

HECHO: El microservicio eureka no contiene secretos ni configuraciones sensibles en el código fuente analizado.
FICHERO: eureka/src/main/java/cat/politecnicllevant/videoteca/EurekaServiceApplication.java.
CONTENIDO: Clase principal con paquete `cat.politecnicllevant.videoteca`, sin propiedades de conexión hardcodeadas en el fuente Java analizado.
ORIGEN: Lectura del fichero Java principal.
NIVEL: SIN DETECTAR - No hay código Java con secretos en el servicio Eureka analizado.

HECHO: El microservicio gateway no contiene secretos ni configuraciones sensibles más allá de su clase principal.
FICHERO: gateway/src/main/java/cat/politecnicllevant/videoteca/GatewayServiceApplication.java.
CONTENIDO: Clase main `@SpringBootApplication` con paquete `cat.politecnicllevant.videoteca`.
ORIGEN: Lectura del fichero Java principal.
NIVEL: SIN DETECTAR - No hay código Java con secretos en el gateway analizado.

HECHO: El microservicio frontend tiene variable de entorno expuesta en .env.example.
FICHERO: frontend/.env.example, línea 6.
CONTENIDO: `NUXT_GATEWAY_URL=http://localhost:8090`
ORIGEN: Lectura directa del fichero .env.example.
NOTA: Esta variable expone la URL interna del gateway (puerto 8090), no es una credencial de acceso, pero revela topología interna.
NIVEL: MEDIO - Variable de configuración que expone ruta interna.

3. COMPROBACIÓN DE COBERTURA DE TESTING
-----------------------------------------

HECHO: El microservicio actors tiene 4 ficheros de test implementados.
FICHEROS:
  - actors/src/test/java/cat/politecnicllevant/videoteca/service/ActorServiceTest.java
  - actors/src/test/java/cat/politecnicllevant/videoteca/ActorIntegrationTest.java
  - actors/src/test/java/cat/politecnicllevant/videoteca/MovieApiIntegrationTest.java
  - actors/src/test/java/cat/politecnicllevant/videoteca/ActorsServiceApplicationTests.java
ORIGEN: Listado con `grep -r "assert\|@Test\|test\|Test" ... -l | sort`.
DEPENDENCIAS POM: spring-boot-starter-webmvc-test, spring-boot-starter-restclient-test, spring-boot-starter-data-jpa-test.
MOTOR DB PARA TESTS: H2 en memoria (según comentarios en pom.xml).

HECHO: El microservicio movies tiene 3 ficheros de test implementados.
FICHEROS:
  - movies/src/test/java/cat/politecnicllevant/videoteca/service/MovieServiceTest.java
  - movies/src/test/java/cat/politecnicllevant/videoteca/MovieIntegrationTest.java
  - movies/src/test/java/cat/politecnicllevant/videoteca/MoviesServiceApplicationTests.java
ORIGEN: Listado con `grep -r "assert\|@Test\|test\|Test" ... -l | sort`.
DEPENDENCIAS POM: spring-boot-starter-test.
MOTOR DB PARA TESTS: H2 en modo MariaDB (profile "h2" activado en tests, pom.xml líneas 48-65).

HECHO: El microservicio notifications tiene 5 ficheros de test implementados.
FICHEROS:
  - notifications/src/test/java/cat/politecnicllevant/videoteca/service/InboundNotificationServiceTest.java
  - notifications/src/test/java/cat/politecnicllevant/videoteca/service/OutboundNotificationServiceTest.java
  - notifications/src/test/java/cat/politecnicllevant/videoteca/repository/inmemory/InMemoryInboundNotificationRepositoryTest.java
  - notifications/src/test/java/cat/politecnicllevant/videoteca/repository/inmemory/InMemoryOutboundNotificationRepositoryTest.java
  - notifications/src/test/java/cat/politecnicllevant/videoteca/NotificationsApiIntegrationTest.java
ORIGEN: Listado con `grep -r "assert\|@Test\|test\|Test" ... -l | sort`.
DEPENDENCIAS POM: spring-boot-starter-test, spring-boot-starter-webmvc-test.

HECHO: El microservicio kafka tiene 1 fichero de test implementado.
FICHERO: kafka/src/test/java/cat/politecnicllevant/videoteca/KafkaServiceApplicationTests.java
ORIGEN: Listado con `grep -r "assert\|@Test\|test\|Test" ... -l | sort`.
DEPENDENCIAS POM: spring-boot-starter-test, spring-kafka-test.

HECHO: El microservicio eureka tiene dependencia de test en pom.xml.
ORIGEN: Lectura del fichero pom.xml de eureka.
CONTENIDO: `artifactId>spring-boot-starter-test</artifactId>` con scope test.

HECHO: El microservicio gateway no tiene ficheros de test descubiertos en el directorio src.
ORIGEN: Listado de directorio `ls -la services/gateway/src/` mostró solo directorio main.
ESTADO: SIN MEDIR - No se encontraron ficheros de test en el gateway.

HECHO: El microservicio frontend no tiene configuración de test detectada en package.json.
ORIGEN: Búsqueda con `grep -r "test\|vitest\|jest\|@test" package.json` no retornó resultados.
NOTA: El frontend usa Nuxt 3; puede usar el test runner por defecto de Nuxt o configuración aparte.
ESTADO: SIN MEDIR - No se confirmó cobertura de testing para el frontend.