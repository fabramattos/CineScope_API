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
public class NetflixStreamingService implements VideoStreamingCommand {

    private static final StreamingPlatform NETFLIX = StreamingPlatform.builder()
            .code("NETFLIX")
            .name("Netflix")
            // 8 = Netflix standard | 1796 = Netflix Standard with Ads
            .tmdbProviderIds("8|1796")
            .monetizationModel("flatrate")
            .referenceMonthlyPrice(new BigDecimal("51.90"))
            .lastPriceUpdate(LocalDate.of(2026, 12, 2))
            .build();

    private final TmdbCatalogSearchService catalogSearchService;

    @Override
    public StreamingPlatform getPlatform() {
        return NETFLIX;
    }

    @Override
    public ItemResponse searchByCategories(SearchRequestParams requestParams) {
        return catalogSearchService.searchByCategories(NETFLIX, requestParams);
    }
}
