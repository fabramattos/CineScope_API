package br.com.cinescope.api.dto.request;

import br.com.cinescope.api.entity.CategoryOperator;
import br.com.cinescope.api.entity.MediaType;
import br.com.cinescope.api.entity.SortOption;
import br.com.cinescope.api.entity.VideoCategory;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.Year;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchStreamingsRequestTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    @Test
    void shouldAcceptNullYearsAndApplyDefaults() {
        SearchStreamingsRequest request = SearchStreamingsRequest.of(
                List.of(VideoCategory.HORROR), null, null
        );

        Set<ConstraintViolation<SearchStreamingsRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty());

        SearchRequestParams params = request.toParams();
        assertEquals(List.of(VideoCategory.HORROR), params.getCategories());
        assertEquals(SearchRegion.BR, params.getRegion());
        assertEquals(MediaType.ALL, params.getMediaType());
        assertEquals(CategoryOperator.OR, params.getOperator());
        assertEquals(SortOption.POPULARIDADE, params.getSortBy());
        assertNull(params.getYearFrom());
        assertNull(params.getYearTo());
    }

    @Test
    void shouldDeduplicateSortCategoriesAndAcceptValidYearBoundsIncludingNextYear() {
        int nextYear = Year.now().getValue() + 1;
        SearchStreamingsRequest request = SearchStreamingsRequest.of(
                List.of(VideoCategory.THRILLER, VideoCategory.ACTION, VideoCategory.THRILLER),
                SearchRegion.US,
                MediaType.MOVIE,
                CategoryOperator.AND,
                SortOption.NOTA,
                1900,
                nextYear
        );

        Set<ConstraintViolation<SearchStreamingsRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty());

        SearchRequestParams params = request.toParams();
        assertEquals(List.of(VideoCategory.ACTION, VideoCategory.THRILLER), params.getCategories());
        assertEquals(SearchRegion.US, params.getRegion());
        assertEquals(MediaType.MOVIE, params.getMediaType());
        assertEquals(CategoryOperator.AND, params.getOperator());
        assertEquals(SortOption.NOTA, params.getSortBy());
        assertEquals(1900, params.getYearFrom());
        assertEquals(nextYear, params.getYearTo());
    }

    @Test
    void shouldFailValidationWhenCategoriesIsNullOrEmpty() {
        SearchStreamingsRequest nullCategories = SearchStreamingsRequest.of(null, null, null);
        Set<ConstraintViolation<SearchStreamingsRequest>> nullViolations = validator.validate(nullCategories);
        assertFalse(nullViolations.isEmpty());
        assertTrue(nullViolations.stream().anyMatch(v -> "categories".equals(v.getPropertyPath().toString())));

        SearchStreamingsRequest emptyCategories = SearchStreamingsRequest.of(List.of(), null, null);
        Set<ConstraintViolation<SearchStreamingsRequest>> emptyViolations = validator.validate(emptyCategories);
        assertFalse(emptyViolations.isEmpty());
        assertTrue(emptyViolations.stream().anyMatch(v -> "categories".equals(v.getPropertyPath().toString())));
    }

    @Test
    void shouldFailYearValidationForMinStaticMaxHorizonAndInvertedRange() {
        SearchStreamingsRequest belowMin = SearchStreamingsRequest.of(
                List.of(VideoCategory.HORROR), null, null, null, null, 1899, null
        );
        Set<ConstraintViolation<SearchStreamingsRequest>> minViolations = validator.validate(belowMin);
        assertTrue(minViolations.stream().anyMatch(v -> "yearFrom".equals(v.getPropertyPath().toString())));

        SearchStreamingsRequest aboveStaticMax = SearchStreamingsRequest.of(
                List.of(VideoCategory.HORROR), null, null, null, null, null, 2101
        );
        Set<ConstraintViolation<SearchStreamingsRequest>> maxViolations = validator.validate(aboveStaticMax);
        assertTrue(maxViolations.stream().anyMatch(v -> "yearTo".equals(v.getPropertyPath().toString())));

        int futureYear = Year.now().getValue() + 2;
        SearchStreamingsRequest aboveHorizon = SearchStreamingsRequest.of(
                List.of(VideoCategory.HORROR), null, null, null, null, null, futureYear
        );
        Set<ConstraintViolation<SearchStreamingsRequest>> horizonViolations = validator.validate(aboveHorizon);
        assertTrue(horizonViolations.stream().anyMatch(v -> "yearWithinCurrentHorizon".equals(v.getPropertyPath().toString())));

        SearchStreamingsRequest invertedRange = SearchStreamingsRequest.of(
                List.of(VideoCategory.HORROR), null, null, null, null, 1995, 1985
        );
        Set<ConstraintViolation<SearchStreamingsRequest>> rangeViolations = validator.validate(invertedRange);
        assertTrue(rangeViolations.stream().anyMatch(v -> "yearRangeValid".equals(v.getPropertyPath().toString())));
    }
}
