package br.com.cinescope.api.service;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.entity.StreamingPlatform;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class PrimeVideoStreamingService extends AbstractTmdbStreamingService {

    private static final StreamingPlatform PRIME_VIDEO = StreamingPlatform.builder()
            .code("PRIME_VIDEO")
            .name("Amazon Prime Video")
            // 119 = Amazon Prime Video subscription (flatrate excludes rent/buy titles from store id=10)
            .tmdbProviderIds("119")
            .monetizationModel("flatrate")
            .referenceMonthlyPrice(new BigDecimal("19.90"))
            .lastPriceUpdate(LocalDate.of(2026, 12, 2))
            .build();

    public PrimeVideoStreamingService(TmdbClient tmdbClient) {
        super(tmdbClient);
    }

    @Autowired
    public PrimeVideoStreamingService(TmdbClient tmdbClient, StreamingCatalogCountService catalogCountService) {
        super(tmdbClient, catalogCountService);
    }

    @Override
    public StreamingPlatform getPlatform() {
        return PRIME_VIDEO;
    }
}
