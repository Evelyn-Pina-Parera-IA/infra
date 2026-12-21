package cat.politecnicllevant.videoteca.repository;

import cat.politecnicllevant.videoteca.dto.MovieCreateRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;

/**
 * Repositorio de películas sobre la tabla de siembra {@code pelicula}.
 *
 * <p>Utiliza {@link JdbcTemplate} directamente (no hay entidad JPA mapeada
 * sobre {@code pelicula} en tiempo de ejecución, {@code ddl-auto: none}).</p>
 */
@Repository
public class MovieRepository {

    private final JdbcTemplate jdbc;

    public MovieRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Inserta una nueva película en la tabla {@code pelicula} y devuelve el ID
     * generado.
     *
     * @param request datos de la película a insertar
     * @return identificador generado de la película insertada
     */
    public Long save(MovieCreateRequest request) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO pelicula (titulo, sinopsis, anio_estreno, duracion_minutos, genero_id) " +
                            "VALUES (?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, request.titulo());
            ps.setString(2, request.sinopsis());
            ps.setInt(3, request.anioEstreno());
            ps.setInt(4, request.duracionMinutos() != null ? request.duracionMinutos() : 0);
            ps.setInt(5, request.generoId() != null ? request.generoId() : 1);
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key != null ? key.longValue() : null;
    }
}
