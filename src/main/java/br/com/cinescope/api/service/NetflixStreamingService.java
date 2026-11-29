package br.com.cinescope.api.service;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.entity.StreamingPlataforma;
import org.springframework.stereotype.Service;

@Service
public class NetflixStreamingService extends AbstractTmdbStreamingService {

    private static final StreamingPlataforma NETFLIX = StreamingPlataforma.builder()
            .codigo("NETFLIX")
            .nome("Netflix")
            // 8 = Netflix padrão | 1796 = Netflix Standard with Ads
            .tmdbProviderIds("8|1796")
            .modeloMonetizacao("flatrate")
            .build();

    public NetflixStreamingService(TmdbClient tmdbClient) {
        super(tmdbClient);
    }

    @Override
    public StreamingPlataforma getPlataforma() {
        return NETFLIX;
    }
}
