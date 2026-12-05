package br.com.cinescope.api.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Domain entity representing a video streaming platform.
 * Designed to support future database persistence (e.g., subscription prices and last update timestamps).
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StreamingPlatform {

    private String code;
    private String name;
    private String tmdbProviderIds;
    private String monetizationModel;
    @Builder.Default
    private AccessType accessType = AccessType.STANDALONE;
    private String parentPlatformCode;
    private String alternativeBasePlatforms;
    private BigDecimal referenceMonthlyPrice;
    private LocalDate lastPriceUpdate;
}
