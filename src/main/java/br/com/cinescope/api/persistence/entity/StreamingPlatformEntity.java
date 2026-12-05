package br.com.cinescope.api.persistence.entity;

import br.com.cinescope.api.entity.AccessType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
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

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "access_type", length = 16, nullable = false)
    private AccessType accessType = AccessType.STANDALONE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_platform_id")
    private StreamingPlatformEntity parentPlatform;

    @Column(name = "alternative_base_platforms", length = 120)
    private String alternativeBasePlatforms;

    @Column(name = "reference_monthly_price", precision = 8, scale = 2)
    private BigDecimal referenceMonthlyPrice;

    @Column(name = "last_price_update")
    private LocalDate lastPriceUpdate;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;
}
