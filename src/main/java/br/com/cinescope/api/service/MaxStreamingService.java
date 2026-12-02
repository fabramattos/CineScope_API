package br.com.cinescope.api.service;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.entity.StreamingPlatform;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class MaxStreamingService extends AbstractTmdbStreamingService {

    private static final StreamingPlatform MAX = StreamingPlatform.builder()
            .code("MAX")
            .name("HBO Max")
            // 1899 = Max / HBO Max standalone subscription (excludes Amazon Prime Channel add-on 1825)
            .tmdbProviderIds("1899")
            .monetizationModel("flatrate")
            .referenceMonthlyPrice(new BigDecimal("44.90"))
            .lastPriceUpdate(LocalDate.of(2026, 12, 2))
            .build();

    public MaxStreamingService(TmdbClient tmdbClient) {
        super(tmdbClient);
    }

    @Autowired
    public MaxStreamingService(TmdbClient tmdbClient, StreamingCatalogCountService catalogCountService) {
        super(tmdbClient, catalogCountService);
    }

    @Override
    public StreamingPlatform getPlatform() {
        return MAX;
    }
}
