package br.com.cinescope.api.service;

import br.com.cinescope.api.dto.request.SearchRequestParams;
import br.com.cinescope.api.dto.response.ItemResponse;
import br.com.cinescope.api.entity.StreamingPlatform;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class PrimeVideoStreamingService implements VideoStreamingCommand {

    private static final StreamingPlatform PRIME_VIDEO = StreamingPlatform.builder()
            .code("PRIME_VIDEO")
            .name("Amazon Prime Video")
            // 119 = Amazon Prime Video subscription (flatrate excludes rent/buy titles from store id=10)
            .tmdbProviderIds("119")
            .monetizationModel("flatrate")
            .referenceMonthlyPrice(new BigDecimal("19.90"))
            .lastPriceUpdate(LocalDate.of(2026, 12, 2))
            .build();

    private final TmdbCatalogSearchService catalogSearchService;

    @Override
    public StreamingPlatform getPlatform() {
        return PRIME_VIDEO;
    }

    @Override
    public ItemResponse searchByCategories(SearchRequestParams requestParams) {
        return catalogSearchService.searchByCategories(PRIME_VIDEO, requestParams);
    }
}
