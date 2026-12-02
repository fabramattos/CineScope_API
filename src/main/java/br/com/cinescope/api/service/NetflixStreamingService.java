package br.com.cinescope.api.service;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.entity.StreamingPlatform;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class NetflixStreamingService extends AbstractTmdbStreamingService {

    private static final StreamingPlatform NETFLIX = StreamingPlatform.builder()
            .code("NETFLIX")
            .name("Netflix")
            // 8 = Netflix standard | 1796 = Netflix Standard with Ads
            .tmdbProviderIds("8|1796")
            .monetizationModel("flatrate")
            .referenceMonthlyPrice(new BigDecimal("51.90"))
            .lastPriceUpdate(LocalDate.of(2026, 12, 2))
            .build();

    public NetflixStreamingService(TmdbClient tmdbClient) {
        super(tmdbClient);
    }

    @Autowired
    public NetflixStreamingService(TmdbClient tmdbClient, StreamingCatalogCountService catalogCountService) {
        super(tmdbClient, catalogCountService);
    }

    @Override
    public StreamingPlatform getPlatform() {
        return NETFLIX;
    }
}
