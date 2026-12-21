package cat.politecnicllevant.videoteca.repository;

import cat.politecnicllevant.videoteca.entity.MovieEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Repositorio Spring Data JPA de la entidad {@link MovieEntity} (tabla {@code movies}).
 */
public interface MovieRepository extends JpaRepository<MovieEntity, UUID> {

    /**
     * Busqueda por titulo: coincidencia parcial, sin distinguir mayusculas/minusculas.
     */
    Page<MovieEntity> findByTitleContainingIgnoreCase(String title, Pageable pageable);
}
