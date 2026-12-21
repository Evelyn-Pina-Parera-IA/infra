package cat.politecnicllevant.videoteca.util;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propiedades de configuración de Kafka del microservicio de notificaciones.
 *
 * <p>Se cargan desde el bloque {@code kafka:} de {@code application.yml} y son
 * sobreescribibles mediante variables de entorno (p. ej. {@code KAFKA_BOOTSTRAP_SERVERS}).</p>
 */
@ConfigurationProperties(prefix = "kafka")
public record KafkaProperties(
        String bootstrapServers,
        Topic topic,
        Consumer consumer
) {

    public record Topic(
            /** Topic del que se consumen los eventos de notificación. */
            String events
    ) {
    }

    public record Consumer(
            /** Grupo de consumo del listener de notificaciones entrantes. */
            String groupId
    ) {
    }
}
