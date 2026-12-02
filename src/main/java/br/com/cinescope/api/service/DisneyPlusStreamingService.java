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
public class DisneyPlusStreamingService implements VideoStreamingCommand {

    private static final StreamingPlatform DISNEY_PLUS = StreamingPlatform.builder()
            .code("DISNEY_PLUS")
            .name("Disney+")
            // 337 = Disney+ (in Brazil includes legacy Star+ / Hulu hub catalog)
            .tmdbProviderIds("337")
            .monetizationModel("flatrate")
            .referenceMonthlyPrice(new BigDecimal("49.90"))
            .lastPriceUpdate(LocalDate.of(2026, 12, 2))
            .build();

    private final TmdbCatalogSearchService catalogSearchService;

    @Override
    public StreamingPlatform getPlatform() {
        return DISNEY_PLUS;
    }

    @Override
    public ItemResponse searchByCategories(SearchRequestParams requestParams) {
        return catalogSearchService.searchByCategories(DISNEY_PLUS, requestParams);
    }
}
