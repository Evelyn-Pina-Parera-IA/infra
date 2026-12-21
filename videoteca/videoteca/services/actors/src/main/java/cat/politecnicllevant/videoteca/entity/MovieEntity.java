package cat.politecnicllevant.videoteca.entity;

import cat.politecnicllevant.videoteca.dto.MovieDto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidad de persistencia: tabla {@code movies} de la base de datos videoteca.
 *
 * <p>Los campos {@code createdAt} y {@code updatedAt} se mantienen de forma
 * automática mediante los callbacks de ciclo de vida JPA
 * ({@code @PrePersist} / {@code @PreUpdate}).
 */
@Entity
@Table(name = "movies")
public class MovieEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "description", length = 1024)
    private String description;

    @Column(name = "release_year")
    private Integer releaseYear;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Column(name = "genre", length = 100)
    private String genre;

    @Column(name = "poster_url", length = 500)
    private String posterUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected MovieEntity() {
        // Requerido por JPA
    }

    /**
     * Crea una entidad nueva a partir de los datos de alta.
     */
    public static MovieEntity from(MovieDto dto) {
        MovieEntity entity = new MovieEntity();
        entity.updateFrom(dto);
        return entity;
    }

    /**
     * Aplica los datos del DTO sobre la entidad (actualizacion completa:
     * los campos no enviados pasan a null).
     */
    public void updateFrom(MovieDto dto) {
        this.title = dto.title();
        this.description = dto.description();
        this.releaseYear = dto.releaseYear();
        this.durationMinutes = dto.durationMinutes();
        this.genre = dto.genre();
        this.posterUrl = dto.posterUrl();
    }

    /**
     * Se fija la fecha de creación (y la de última actualización)
     * la primera vez que la entidad se persiste.
     */
    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    /**
     * Actualiza la fecha de última modificación en cada actualización.
     */
    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Integer getReleaseYear() {
        return releaseYear;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public String getGenre() {
        return genre;
    }

    public String getPosterUrl() {
        return posterUrl;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /** Permite fijar la fecha de última modificación (la asigna el servicio). */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
