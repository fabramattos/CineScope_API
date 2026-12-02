package br.com.cinescope.api.service;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.entity.StreamingPlatform;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class DisneyPlusStreamingService extends AbstractTmdbStreamingService {

    private static final StreamingPlatform DISNEY_PLUS = StreamingPlatform.builder()
            .code("DISNEY_PLUS")
            .name("Disney+")
            // 337 = Disney+ (in Brazil includes legacy Star+ / Hulu hub catalog)
            .tmdbProviderIds("337")
            .monetizationModel("flatrate")
            .referenceMonthlyPrice(new BigDecimal("49.90"))
            .lastPriceUpdate(LocalDate.of(2026, 12, 2))
            .build();

    public DisneyPlusStreamingService(TmdbClient tmdbClient) {
        super(tmdbClient);
    }

    @Autowired
    public DisneyPlusStreamingService(TmdbClient tmdbClient, StreamingCatalogCountService catalogCountService) {
        super(tmdbClient, catalogCountService);
    }

    @Override
    public StreamingPlatform getPlatform() {
        return DISNEY_PLUS;
    }
}
