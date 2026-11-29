package br.com.cinescope.api.service;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.entity.StreamingPlatform;
import org.springframework.stereotype.Service;

@Service
public class NetflixStreamingService extends AbstractTmdbStreamingService {

    private static final StreamingPlatform NETFLIX = StreamingPlatform.builder()
            .code("NETFLIX")
            .name("Netflix")
            // 8 = Netflix standard | 1796 = Netflix Standard with Ads
            .tmdbProviderIds("8|1796")
            .monetizationModel("flatrate")
            .build();

    public NetflixStreamingService(TmdbClient tmdbClient) {
        super(tmdbClient);
    }

    @Override
    public StreamingPlatform getPlatform() {
        return NETFLIX;
    }
}
