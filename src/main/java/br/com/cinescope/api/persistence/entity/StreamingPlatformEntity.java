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

import java.time.OffsetDateTime;

@Entity
@Table(name = "streaming_platforms")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StreamingPlatformEntity {

    @Id
    private Short id;

    @Column(name = "code", length = 32, nullable = false, unique = true)
    private String code;

    @Column(name = "name", length = 80, nullable = false)
    private String name;

    @Column(name = "tmdb_provider_ids", length = 64, nullable = false)
    private String tmdbProviderIds;

    @Column(name = "monetization_model", length = 24, nullable = false)
    private String monetizationModel;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;
}
