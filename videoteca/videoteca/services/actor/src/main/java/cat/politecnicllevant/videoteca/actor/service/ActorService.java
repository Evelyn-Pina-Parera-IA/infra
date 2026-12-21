package cat.politecnicllevant.videoteca.actor.service;

import cat.politecnicllevant.videoteca.actor.dto.ActorPatchRequestDto;
import cat.politecnicllevant.videoteca.actor.dto.ActorRequestDto;
import cat.politecnicllevant.videoteca.actor.dto.ActorResponseDto;
import cat.politecnicllevant.videoteca.actor.dto.FilmographyEntryRequestDto;
import cat.politecnicllevant.videoteca.actor.entity.ActorEntity;
import cat.politecnicllevant.videoteca.actor.entity.FilmographyEntryEntity;
import cat.politecnicllevant.videoteca.actor.domain.ActorNotFoundException;
import cat.politecnicllevant.videoteca.actor.repository.ActorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Reglas de negocio de actores.
 *
 * <p>Capa intermedia entre el {@code controller.ActorController} (solo HTTP) y el
 * {@code repository} (persistencia).
 */
@Service
public class ActorService {

    private final ActorRepository repository;

    public ActorService(ActorRepository repository) {
        this.repository = repository;
    }

    /**
     * Lista todos los actores.
     */
    @Transactional(readOnly = true)
    public List<ActorResponseDto> findAll() {
        return repository.findAll().stream()
                .map(ActorResponseDto::fromEntity)
                .toList();
    }

    /**
     * Detalle de un actor por id.
     *
     * @throws ActorNotFoundException si no existe
     */
    @Transactional(readOnly = true)
    public ActorResponseDto findById(UUID id) {
        return repository.findById(id)
                .map(ActorResponseDto::fromEntity)
                .orElseThrow(() -> notFound(id));
    }

    /**
     * Crea un actor a partir de la petición.
     */
    @Transactional
    public ActorResponseDto create(ActorRequestDto request) {
        ActorEntity actor = new ActorEntity(
                request.name(),
                request.birthDate(),
                request.birthPlace(),
                request.biography(),
                toEntities(request.filmography()));
        return ActorResponseDto.fromEntity(repository.save(actor));
    }

    /**
     * Sustitución completa de un actor existente.
     *
     * <p>Los campos no enviados (null) se vacían, incluida la filmografía.
     *
     * @throws ActorNotFoundException si no existe
     */
    @Transactional
    public ActorResponseDto update(UUID id, ActorRequestDto request) {
        ActorEntity actor = repository.findById(id).orElseThrow(() -> notFound(id));
        actor.setName(request.name());
        actor.setBirthDate(request.birthDate());
        actor.setBirthPlace(request.birthPlace());
        actor.setBiography(request.biography());
        actor.setFilmography(toEntities(request.filmography()));
        // Se fija explícitamente para que la respuesta 200 refleje la modificación
        // real; @PreUpdate queda como red de seguridad.
        actor.setUpdatedAt(LocalDateTime.now());
        // Se persiste por dirty-checking al finalizar la transacción.
        return ActorResponseDto.fromEntity(actor);
    }

    /**
     * Actualización parcial: solo se modifican los campos presentes
     * (distintos de null) en la petición.
     *
     * @throws ActorNotFoundException si no existe
     */
    @Transactional
    public ActorResponseDto patch(UUID id, ActorPatchRequestDto request) {
        ActorEntity actor = repository.findById(id).orElseThrow(() -> notFound(id));
        if (request.name() != null) {
            actor.setName(request.name());
        }
        if (request.birthDate() != null) {
            actor.setBirthDate(request.birthDate());
        }
        if (request.birthPlace() != null) {
            actor.setBirthPlace(request.birthPlace());
        }
        if (request.biography() != null) {
            actor.setBiography(request.biography());
        }
        if (request.filmography() != null) {
            actor.setFilmography(toEntities(request.filmography()));
        }
        // Se fija explícitamente para que la respuesta 200 refleje la modificación
        // real; @PreUpdate queda como red de seguridad.
        actor.setUpdatedAt(LocalDateTime.now());
        // Se persiste por dirty-checking al finalizar la transacción.
        return ActorResponseDto.fromEntity(actor);
    }

    /**
     * Elimina un actor por id.
     *
     * @throws ActorNotFoundException si no existe
     */
    @Transactional
    public void delete(UUID id) {
        if (!repository.existsById(id)) {
            throw notFound(id);
        }
        repository.deleteById(id);
    }

    /**
     * Convierte los DTOs de filmografía en entidades embebidas.
     *
     * <p>Un null se interpreta como "sin filmografía" (en la sustitución
     * completa vacía la colección; en el PATCH solo se invoca si el campo
     * está presente).
     */
    private List<FilmographyEntryEntity> toEntities(List<FilmographyEntryRequestDto> entries) {
        if (entries == null) {
            return List.of();
        }
        return entries.stream()
                .map(entry -> new FilmographyEntryEntity(entry.title(), entry.year(), entry.role()))
                .toList();
    }

    private ActorNotFoundException notFound(UUID id) {
        return new ActorNotFoundException("Actor con id %s no encontrado".formatted(id));
    }
}
