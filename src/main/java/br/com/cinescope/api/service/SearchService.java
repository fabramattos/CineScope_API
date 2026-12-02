package br.com.cinescope.api.service;

import br.com.cinescope.api.dto.request.SearchRequestParams;
import br.com.cinescope.api.dto.response.AvailableCategoryResponse;
import br.com.cinescope.api.dto.response.ResultsResponse;
import br.com.cinescope.api.entity.VideoCategory;
import br.com.cinescope.api.infra.log.Logs;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Service
public class SearchService {

    private final StreamingSearchExecutor streamingSearchExecutor;

    public SearchService(StreamingSearchExecutor streamingSearchExecutor) {
        this.streamingSearchExecutor = streamingSearchExecutor;
    }

    public ResultsResponse searchStreamings(SearchRequestParams requestParams) {
        String cacheKey = requestParams.buildCacheKey();

        Logs.searchStarted(requestParams);
        ResultsResponse response = streamingSearchExecutor.executeSearch(cacheKey, requestParams);
        Logs.searchCompleted(requestParams);

        return response;
    }

    public List<AvailableCategoryResponse> listAvailableCategories() {
        return Arrays.stream(VideoCategory.values())
                .map(category -> AvailableCategoryResponse.builder()
                        .code(category.name())
                        .name(category.getDisplayName())
                        .supportsMovies(category.getTmdbMovieGenreId() != null)
                        .supportsSeries(category.getTmdbTvGenreId() != null)
                        .build())
                .toList();
    }
}
