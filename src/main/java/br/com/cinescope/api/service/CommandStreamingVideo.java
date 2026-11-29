package br.com.cinescope.api.service;

import br.com.cinescope.api.dto.request.RequestParams;
import br.com.cinescope.api.dto.response.ItemResponse;
import br.com.cinescope.api.entity.StreamingPlataforma;

/**
 * Contrato Command para provedores de streaming de vídeo (equivalente ao CommandStreamingMusic do Arpeggio).
 */
public interface CommandStreamingVideo {

    StreamingPlataforma getPlataforma();

    ItemResponse buscarPorCategorias(RequestParams requestParams);
}
