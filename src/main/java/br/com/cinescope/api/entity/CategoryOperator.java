package br.com.cinescope.api.entity;

import br.com.cinescope.api.util.StringUtils;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Optional;

@Getter
@RequiredArgsConstructor
public enum CategoryOperator {

    OR("OU", "|"),
    AND("E", ",");

    private final String portugueseAlias;
    private final String tmdbSeparator;

    public static Optional<CategoryOperator> fromParam(String value) {
        String normalized = StringUtils.normalizeText(value);
        return Arrays.stream(values())
                .filter(operator -> operator.name().equals(normalized)
                        || operator.portugueseAlias.equals(normalized))
                .findFirst();
    }
}
