package cat.politecnicllevant.videoteca.repository;

import cat.politecnicllevant.videoteca.entity.ActorEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositorio Spring Data JPA de la entidad {@link ActorEntity}.
 */
public interface ActorRepository extends JpaRepository<ActorEntity, UUID> {
}
