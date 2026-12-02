package br.com.cinescope.api.dto.request;

import br.com.cinescope.api.entity.CategoryOperator;
import br.com.cinescope.api.entity.MediaType;
import br.com.cinescope.api.entity.SortOption;
import br.com.cinescope.api.entity.StreamingPlatform;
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
    private final SortOption sortBy;
    private final Integer yearFrom;
    private final Integer yearTo;

    public SearchRequestParams(List<VideoCategory> categories, SearchRegion region, MediaType mediaType) {
        this(categories, region, mediaType, CategoryOperator.OR, SortOption.POPULARIDADE, null, null);
    }

    public SearchRequestParams(
            List<VideoCategory> categories,
            SearchRegion region,
            MediaType mediaType,
            CategoryOperator operator
    ) {
        this(categories, region, mediaType, operator, SortOption.POPULARIDADE, null, null);
    }

    public SearchRequestParams(
            List<VideoCategory> categories,
            SearchRegion region,
            MediaType mediaType,
            CategoryOperator operator,
            SortOption sortBy,
            Integer yearFrom,
            Integer yearTo
    ) {
        this.id = generateId();
        this.categories = categories;
        this.region = region;
        this.mediaType = mediaType;
        this.operator = operator != null ? operator : CategoryOperator.OR;
        this.sortBy = sortBy != null ? sortBy : SortOption.POPULARIDADE;
        this.yearFrom = yearFrom;
        this.yearTo = yearTo;
    }

    public String buildCacheKey() {
        return "%s:%s:%s:%s:%s:%s:%s".formatted(
                region.getValue(),
                mediaType.name(),
                operator.name(),
                sortBy.name(),
                formatYearPart(yearFrom),
                formatYearPart(yearTo),
                formatSortedCategories()
        );
    }

    public String buildCatalogCountCacheKey(StreamingPlatform platform) {
        return "%s:%s:%s:%s:%s:%s:%s".formatted(
                platform.getCode(),
                region.getValue(),
                mediaType.name(),
                operator.name(),
                formatYearPart(yearFrom),
                formatYearPart(yearTo),
                formatSortedCategories()
        );
    }

    private String formatSortedCategories() {
        return categories.stream()
                .map(Enum::name)
                .distinct()
                .sorted(Comparator.naturalOrder())
                .collect(Collectors.joining("_"));
    }

    private String formatYearPart(Integer year) {
        return year != null ? String.valueOf(year) : "ALL";
    }

    private static int generateId() {
        return COUNTER.updateAndGet(current -> current >= MAX_ID ? 1 : current + 1);
    }
}
