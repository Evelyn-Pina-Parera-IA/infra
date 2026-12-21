package cat.politecnicllevant.videoteca.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propiedades de configuración de Kafka para el microservicio {@code movies}.
 *
 * <p>Se cargan desde el bloque {@code kafka:} de {@code application.yml} y
 * pueden sobreescribirse mediante variables de entorno
 * ({@code KAFKA_BOOTSTRAP_SERVERS}, {@code KAFKA_TOPIC_EVENTS}, etc.).</p>
 */
@ConfigurationProperties(prefix = "kafka")
public record KafkaProperties(
        String bootstrapServers,
        Topic topic
) {

    public record Topic(
            String events
    ) {
    }
}
