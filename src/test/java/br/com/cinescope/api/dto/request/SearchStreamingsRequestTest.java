package br.com.cinescope.api.dto.request;

import br.com.cinescope.api.entity.CategoryOperator;
import br.com.cinescope.api.entity.MediaType;
import br.com.cinescope.api.entity.SortOption;
import br.com.cinescope.api.entity.VideoCategory;
import br.com.cinescope.api.infra.exception.ErrorCode;
import br.com.cinescope.api.infra.exception.InvalidCategoryParameterException;
import br.com.cinescope.api.infra.exception.InvalidMediaTypeParameterException;
import br.com.cinescope.api.infra.exception.InvalidOperatorParameterException;
import br.com.cinescope.api.infra.exception.InvalidRegionParameterException;
import br.com.cinescope.api.infra.exception.InvalidSortParameterException;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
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
        SearchStreamingsRequest request = SearchStreamingsRequest.of("TERROR", null, null);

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
    void shouldAcceptValidYearBoundsIncludingNextYear() {
        int nextYear = Year.now().getValue() + 1;
        SearchStreamingsRequest request = SearchStreamingsRequest.of(
                "ACAO,SUSPENSE", "US", "FILME", "E", "NOTA", 1900, nextYear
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
    void shouldFailValidationWhenCategoriesIsNullOrBlank() {
        SearchStreamingsRequest nullCategories = SearchStreamingsRequest.of(null, null, null);
        Set<ConstraintViolation<SearchStreamingsRequest>> nullViolations = validator.validate(nullCategories);
        assertFalse(nullViolations.isEmpty());
        assertTrue(nullViolations.stream().anyMatch(v -> "categories".equals(v.getPropertyPath().toString())));

        SearchStreamingsRequest blankCategories = SearchStreamingsRequest.of("   ", null, null);
        Set<ConstraintViolation<SearchStreamingsRequest>> blankViolations = validator.validate(blankCategories);
        assertFalse(blankViolations.isEmpty());
        assertTrue(blankViolations.stream().anyMatch(v -> "categories".equals(v.getPropertyPath().toString())));
    }

    @Test
    void shouldFailYearValidationForMinStaticMaxHorizonAndInvertedRange() {
        SearchStreamingsRequest belowMin = SearchStreamingsRequest.of("TERROR", null, null, null, null, 1899, null);
        Set<ConstraintViolation<SearchStreamingsRequest>> minViolations = validator.validate(belowMin);
        assertTrue(minViolations.stream().anyMatch(v -> "yearFrom".equals(v.getPropertyPath().toString())));

        SearchStreamingsRequest aboveStaticMax = SearchStreamingsRequest.of("TERROR", null, null, null, null, null, 2101);
        Set<ConstraintViolation<SearchStreamingsRequest>> maxViolations = validator.validate(aboveStaticMax);
        assertTrue(maxViolations.stream().anyMatch(v -> "yearTo".equals(v.getPropertyPath().toString())));

        int futureYear = Year.now().getValue() + 2;
        SearchStreamingsRequest aboveHorizon = SearchStreamingsRequest.of("TERROR", null, null, null, null, null, futureYear);
        Set<ConstraintViolation<SearchStreamingsRequest>> horizonViolations = validator.validate(aboveHorizon);
        assertTrue(horizonViolations.stream().anyMatch(v -> "yearWithinCurrentHorizon".equals(v.getPropertyPath().toString())));

        SearchStreamingsRequest invertedRange = SearchStreamingsRequest.of("TERROR", null, null, null, null, 1995, 1985);
        Set<ConstraintViolation<SearchStreamingsRequest>> rangeViolations = validator.validate(invertedRange);
        assertTrue(rangeViolations.stream().anyMatch(v -> "yearRangeValid".equals(v.getPropertyPath().toString())));
    }

    @Test
    void shouldThrowDomainExceptionsWhenParsingInvalidEnumParameters() {
        InvalidCategoryParameterException catEx = assertThrows(
                InvalidCategoryParameterException.class,
                () -> SearchStreamingsRequest.of("INVALID", "BR", "ALL").toParams()
        );
        assertEquals(ErrorCode.INVALID_CATEGORY_PARAMETER, catEx.getErrorCode());

        InvalidRegionParameterException regEx = assertThrows(
                InvalidRegionParameterException.class,
                () -> SearchStreamingsRequest.of("HORROR", "XX", "ALL").toParams()
        );
        assertEquals(ErrorCode.INVALID_REGION_PARAMETER, regEx.getErrorCode());

        InvalidMediaTypeParameterException typeEx = assertThrows(
                InvalidMediaTypeParameterException.class,
                () -> SearchStreamingsRequest.of("HORROR", "BR", "PODCAST").toParams()
        );
        assertEquals(ErrorCode.INVALID_MEDIA_TYPE_PARAMETER, typeEx.getErrorCode());

        InvalidOperatorParameterException opEx = assertThrows(
                InvalidOperatorParameterException.class,
                () -> SearchStreamingsRequest.of("HORROR", "BR", "ALL", "XOR").toParams()
        );
        assertEquals(ErrorCode.INVALID_OPERATOR_PARAMETER, opEx.getErrorCode());

        InvalidSortParameterException sortEx = assertThrows(
                InvalidSortParameterException.class,
                () -> SearchStreamingsRequest.of("HORROR", "BR", "ALL", "OU", "ALEATORIO", null, null).toParams()
        );
        assertEquals(ErrorCode.INVALID_SORT_PARAMETER, sortEx.getErrorCode());
    }
}
