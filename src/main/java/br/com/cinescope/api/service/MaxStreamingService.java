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
public class MaxStreamingService implements VideoStreamingCommand {

    private static final StreamingPlatform MAX = StreamingPlatform.builder()
            .code("MAX")
            .name("HBO Max")
            // 1899 = Max / HBO Max standalone subscription (excludes Amazon Prime Channel add-on 1825)
            .tmdbProviderIds("1899")
            .monetizationModel("flatrate")
            .referenceMonthlyPrice(new BigDecimal("44.90"))
            .lastPriceUpdate(LocalDate.of(2026, 12, 2))
            .build();

    private final TmdbCatalogSearchService catalogSearchService;

    @Override
    public StreamingPlatform getPlatform() {
        return MAX;
    }

    @Override
    public ItemResponse searchByCategories(SearchRequestParams requestParams) {
        return catalogSearchService.searchByCategories(MAX, requestParams);
    }
}
