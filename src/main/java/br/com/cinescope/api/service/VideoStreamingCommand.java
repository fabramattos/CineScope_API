package br.com.cinescope.api.service;

import br.com.cinescope.api.dto.request.SearchRequestParams;
import br.com.cinescope.api.dto.response.ItemResponse;
import br.com.cinescope.api.entity.StreamingPlatform;

/**
 * Command contract for video streaming providers.
 */
public interface VideoStreamingCommand {

    StreamingPlatform getPlatform();

    ItemResponse searchByCategories(SearchRequestParams requestParams);
}
