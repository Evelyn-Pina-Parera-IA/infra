package cat.politecnicllevant.videoteca.event;

import cat.politecnicllevant.videoteca.config.KafkaProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.util.concurrent.CompletableFuture;

/**
 * Productor de eventos de película al topic Kafka {@code videoteca-events}.
 *
 * <p>Cada vez que se añade una película al catálogo, se publica un mensaje
 * {@link MovieAddedEvent} serializado a JSON para que los consumidores (p. ej.
 * {@code notifications}) puedan reaccionar (enviar email, etc.).</p>
 */
@Service
public class MovieEventProducer {

    private static final Logger log = LoggerFactory.getLogger(MovieEventProducer.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;

    public MovieEventProducer(KafkaTemplate<String, String> kafkaTemplate,
                              ObjectMapper objectMapper,
                              KafkaProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = properties.topic().events();
    }

    /**
     * Publica un evento de película añadida al topic Kafka.
     *
     * @param evento evento a publicar
     * @ futuro con el destino asignado (topic:partición)
     */
    public CompletableFuture<String> sendMovieAdded(MovieAddedEvent evento) {
        try {
            String payload = objectMapper.writeValueAsString(evento);
            log.info("Publicando evento en topic '{}': {}", topic, payload);
            return kafkaTemplate.send(topic, payload)
                    .thenApply(record -> topic + ":" + record.getRecordMetadata().partition());
        }
        catch (Exception ex) {
            log.error("Error serializando/envíando evento de película: {}", evento, ex);
            throw new RuntimeException("No se pudo publicar el evento de película", ex);
        }
    }
}
