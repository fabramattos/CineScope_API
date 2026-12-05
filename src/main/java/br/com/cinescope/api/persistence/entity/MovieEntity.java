package br.com.cinescope.api.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "movies")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MovieEntity {

    @Id
    @Column(name = "tmdb_id")
    private Long tmdbId;

    @Column(name = "title_pt", length = 300)
    private String titlePt;

    @Column(name = "title_en", length = 300)
    private String titleEn;

    @Column(name = "original_title", length = 300)
    private String originalTitle;

    @Column(name = "release_date")
    private LocalDate releaseDate;

    @Column(name = "release_year")
    private Short releaseYear;

    @Column(name = "poster_path", length = 255)
    private String posterPath;

    @Column(name = "tmdb_rating", precision = 4, scale = 2)
    private BigDecimal tmdbRating;

    @Column(name = "tmdb_votes", nullable = false)
    private Integer tmdbVotes;

    @Column(name = "popularity", nullable = false)
    private Double popularity;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Builder.Default
    @ManyToMany
    @JoinTable(
            name = "movie_categories",
            joinColumns = @JoinColumn(name = "movie_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    private Set<CategoryEntity> categories = new HashSet<>();
}
