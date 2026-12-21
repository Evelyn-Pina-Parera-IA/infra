package cat.politecnicllevant.videoteca;

import cat.politecnicllevant.videoteca.util.KafkaProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del microservicio de notificaciones.
 *
 * <p>El servicio ENVÍA notificaciones salientes por email (SMTP), RECIBE
 * notificaciones entrantes de otros servicios (vía HTTP y vía Kafka) y consume
 * eventos del topic Kafka {@code videoteca-events} para registrarlos como
 * notificaciones inbound. La persistencia es EN MEMORIA (ConcurrentHashMap):
 * los datos se pierden al reiniciar la aplicación.</p>
 */
@SpringBootApplication
@EnableConfigurationProperties(KafkaProperties.class)
public class NotificationsApplication {

	public static void main(String[] args) {
		SpringApplication.run(NotificationsApplication.class, args);
	}

}
