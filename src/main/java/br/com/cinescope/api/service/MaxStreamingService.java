package br.com.cinescope.api.service;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.entity.StreamingPlatform;
import org.springframework.stereotype.Service;

@Service
public class MaxStreamingService extends AbstractTmdbStreamingService {

    private static final StreamingPlatform MAX = StreamingPlatform.builder()
            .code("MAX")
            .name("HBO Max")
            // 1899 = Max / HBO Max standalone subscription (excludes Amazon Prime Channel add-on 1825)
            .tmdbProviderIds("1899")
            .monetizationModel("flatrate")
            .build();

    public MaxStreamingService(TmdbClient tmdbClient) {
        super(tmdbClient);
    }

    @Override
    public StreamingPlatform getPlatform() {
        return MAX;
    }
}
