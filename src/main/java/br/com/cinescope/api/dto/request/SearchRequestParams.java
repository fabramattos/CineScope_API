package br.com.cinescope.api.dto.request;

import br.com.cinescope.api.entity.CategoryOperator;
import br.com.cinescope.api.entity.MediaType;
import br.com.cinescope.api.entity.VideoCategory;
import lombok.Getter;
import lombok.ToString;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Getter
@ToString
public class SearchRequestParams {

    private static final AtomicInteger COUNTER = new AtomicInteger(0);
    private static final int MAX_ID = 1000;

    private final int id;
    private final List<VideoCategory> categories;
    private final SearchRegion region;
    private final MediaType mediaType;
    private final CategoryOperator operator;

    public SearchRequestParams(List<VideoCategory> categories, SearchRegion region, MediaType mediaType) {
        this(categories, region, mediaType, CategoryOperator.OR);
    }

    public SearchRequestParams(
            List<VideoCategory> categories,
            SearchRegion region,
            MediaType mediaType,
            CategoryOperator operator
    ) {
        this.id = generateId();
        this.categories = categories;
        this.region = region;
        this.mediaType = mediaType;
        this.operator = operator != null ? operator : CategoryOperator.OR;
    }

    public String buildCacheKey() {
        String sortedCategories = categories.stream()
                .map(Enum::name)
                .distinct()
                .sorted(Comparator.naturalOrder())
                .collect(Collectors.joining("_"));

        return "%s:%s:%s:%s".formatted(region.getValue(), mediaType.name(), operator.name(), sortedCategories);
    }

    private static int generateId() {
        return COUNTER.updateAndGet(current -> current >= MAX_ID ? 1 : current + 1);
    }
}
