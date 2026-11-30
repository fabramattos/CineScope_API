package br.com.cinescope.api.service;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.entity.StreamingPlatform;
import org.springframework.stereotype.Service;

@Service
public class DisneyPlusStreamingService extends AbstractTmdbStreamingService {

    private static final StreamingPlatform DISNEY_PLUS = StreamingPlatform.builder()
            .code("DISNEY_PLUS")
            .name("Disney+")
            // 337 = Disney+ (in Brazil includes legacy Star+ / Hulu hub catalog)
            .tmdbProviderIds("337")
            .monetizationModel("flatrate")
            .build();

    public DisneyPlusStreamingService(TmdbClient tmdbClient) {
        super(tmdbClient);
    }

    @Override
    public StreamingPlatform getPlatform() {
        return DISNEY_PLUS;
    }
}
