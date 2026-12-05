package br.com.cinescope.api.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "categories")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryEntity {

    @Id
    private Short id;

    @Column(name = "code", length = 32, nullable = false, unique = true)
    private String code;

    @Column(name = "name_pt", length = 64, nullable = false)
    private String namePt;

    @Column(name = "tmdb_movie_genre_id")
    private Integer tmdbMovieGenreId;

    @Column(name = "tmdb_tv_genre_id")
    private Integer tmdbTvGenreId;

    @Column(name = "supports_movies", nullable = false)
    private boolean supportsMovies;

    @Column(name = "supports_series", nullable = false)
    private boolean supportsSeries;
}
