package br.com.cinescope.api.dto.request;

import br.com.cinescope.api.entity.MediaType;
import br.com.cinescope.api.entity.VideoCategory;
import lombok.Getter;
import lombok.ToString;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Getter
@ToString
public class SearchRequestParams {

    private static final AtomicInteger COUNTER = new AtomicInteger(0);
    private static final int MAX_ID = 1000;

    private final int id;
    private final List<VideoCategory> categories;
    private final SearchRegion region;
    private final MediaType mediaType;

    public SearchRequestParams(List<VideoCategory> categories, SearchRegion region, MediaType mediaType) {
        this.id = generateId();
        this.categories = categories;
        this.region = region;
        this.mediaType = mediaType;
    }

    private static int generateId() {
        return COUNTER.updateAndGet(current -> current >= MAX_ID ? 1 : current + 1);
    }
}
