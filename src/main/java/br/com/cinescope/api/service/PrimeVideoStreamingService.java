package br.com.cinescope.api.service;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.entity.StreamingPlatform;
import org.springframework.stereotype.Service;

@Service
public class PrimeVideoStreamingService extends AbstractTmdbStreamingService {

    private static final StreamingPlatform PRIME_VIDEO = StreamingPlatform.builder()
            .code("PRIME_VIDEO")
            .name("Amazon Prime Video")
            // 119 = Amazon Prime Video subscription (flatrate excludes rent/buy titles from store id=10)
            .tmdbProviderIds("119")
            .monetizationModel("flatrate")
            .build();

    public PrimeVideoStreamingService(TmdbClient tmdbClient) {
        super(tmdbClient);
    }

    @Override
    public StreamingPlatform getPlatform() {
        return PRIME_VIDEO;
    }
}
