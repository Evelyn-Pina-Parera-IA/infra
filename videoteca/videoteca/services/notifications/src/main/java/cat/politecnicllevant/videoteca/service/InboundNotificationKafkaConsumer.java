package cat.politecnicllevant.videoteca.service;

import cat.politecnicllevant.videoteca.dto.InboundCreateRequestDto;
import cat.politecnicllevant.videoteca.dto.InboundKafkaMessageDto;
import cat.politecnicllevant.videoteca.dto.OutboundSendRequestDto;
import cat.politecnicllevant.videoteca.event.MovieAddedEvent;
import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumidor Kafka del topic de eventos de videoteca.
 *
 * <p>Escucha el topic {@code videoteca-events} con el grupo de consumo
 * {@code videoteca-kafka-group}. Cada mensaje recibido se evalúa de dos formas:
 * <ol>
 *   <li>Si es un evento {@link MovieAddedEvent} (tipo {@code PELICULA_AÑADIDA}),
 *       se envía un email de notificación mediante
 *       {@link OutboundNotificationService}.</li>
 *   <li>En cualquier otro caso, se deserializa como
 *       {@link InboundKafkaMessageDto} y se registra como notificación inbound
 *       mediante {@link InboundNotificationService}.</li>
 * </ol></p>
 */
@Component
public class InboundNotificationKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(InboundNotificationKafkaConsumer.class);

    private static final String TYPE_PELICULA_AÑADIDA = "PELICULA_AÑADIDA";

    private final InboundNotificationService inboundService;
    private final OutboundNotificationService outboundService;
    private final ObjectMapper objectMapper;
    private final String emailDestinatario;

    public InboundNotificationKafkaConsumer(InboundNotificationService inboundService,
                                            OutboundNotificationService outboundService,
                                            ObjectMapper objectMapper,
                                            @org.springframework.beans.factory.annotation.Value("${notifications.email.to:}") String emailDestinatario) {
        this.inboundService = inboundService;
        this.outboundService = outboundService;
        this.objectMapper = objectMapper;
        this.emailDestinatario = emailDestinatario;
    }

    /**
     * Maneja cada mensaje recibido del topic de eventos.
     *
     * @param message payload JSON del mensaje de Kafka
     */
    @KafkaListener(
            topics = "${kafka.topic.events}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onEvent(String message) {
        try {
            // Intento 1: interpretar como evento de película añadida
            MovieAddedEvent movieEvent = objectMapper.readValue(message, MovieAddedEvent.class);
            if (TYPE_PELICULA_AÑADIDA.equals(movieEvent.tipo())) {
                handleMovieAdded(movieEvent);
                return;
            }
        }
        catch (Exception ex) {
            log.debug("Mensaje no es un MovieAddedEvent, intentando como InboundKafkaMessageDto: {}", ex.getMessage());
        }

        // Intento 2: flujo genérico de notificación inbound
        try {
            InboundKafkaMessageDto dto = objectMapper.readValue(message, InboundKafkaMessageDto.class);
            InboundCreateRequestDto request = toCreateRequest(dto);
            inboundService.receive(request);
            log.info("Notificación inbound desde Kafka registrada: type={}, sender={}, referenceId={}",
                    dto.type(), dto.sender(), dto.referenceId());
        }
        catch (Exception ex) {
            log.error("Error procesando mensaje de Kafka: {}", message, ex);
        }
    }

    /**
     * Procesa un evento de película añadida: envía un email al destinatario
     * configurado con los datos de la película.
     *
     * @param evento evento de película añadida
     */
    private void handleMovieAdded(MovieAddedEvent evento) {
        if (emailDestinatario == null || emailDestinatario.isBlank()) {
            log.warn("notifications.email.to no configurado: no se enviará email para película añadida id={}", evento.peliculaId());
            return;
        }

        String asunto = "Nueva película añadida: " + evento.titulo();
        String cuerpo = "Se ha añadido la siguiente película al catálogo:\n" +
                "\nTítulo: " + evento.titulo() +
                "\nAño: " + evento.anio() +
                "\nFecha de alta: " + evento.fechaAlta() +
                "\nID: " + evento.peliculaId();

        OutboundSendRequestDto request = new OutboundSendRequestDto(
                emailDestinatario,
                null,
                asunto,
                cuerpo,
                "PELICULA_AÑADIDA",
                String.valueOf(evento.peliculaId()),
                null
        );

        outboundService.send(request);
        log.info("Email enviado por película añadida: id={}, titulo={}, anio={}, fecha={}, to={}",
                evento.peliculaId(), evento.titulo(), evento.anio(), evento.fechaAlta(), emailDestinatario);
    }

    private InboundCreateRequestDto toCreateRequest(InboundKafkaMessageDto dto) {
        return new InboundCreateRequestDto(
                dto.sender(),
                dto.type(),
                dto.subject(),
                dto.body(),
                dto.referenceId(),
                dto.payload());
    }
}
