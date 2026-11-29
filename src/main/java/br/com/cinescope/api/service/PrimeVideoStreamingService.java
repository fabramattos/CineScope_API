package br.com.cinescope.api.service;

import br.com.cinescope.api.client.api.TmdbClient;
import br.com.cinescope.api.entity.StreamingPlataforma;
import org.springframework.stereotype.Service;

@Service
public class PrimeVideoStreamingService extends AbstractTmdbStreamingService {

    private static final StreamingPlataforma PRIME_VIDEO = StreamingPlataforma.builder()
            .codigo("PRIME_VIDEO")
            .nome("Amazon Prime Video")
            // 119 = Amazon Prime Video assinatura (flatrate exclui títulos apenas de aluguel/compra da loja id=10)
            .tmdbProviderIds("119")
            .modeloMonetizacao("flatrate")
            .build();

    public PrimeVideoStreamingService(TmdbClient tmdbClient) {
        super(tmdbClient);
    }

    @Override
    public StreamingPlataforma getPlataforma() {
        return PRIME_VIDEO;
    }
}
