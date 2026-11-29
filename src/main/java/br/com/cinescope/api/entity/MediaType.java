package br.com.cinescope.api.entity;

import br.com.cinescope.api.util.StringUtils;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Optional;

@Getter
@RequiredArgsConstructor
public enum MediaType {

    MOVIE("Filme", "FILME"),
    SERIES("Série", "SERIE"),
    ALL("Todos", "TODOS");

    private final String displayName;
    private final String portugueseAlias;

    public static Optional<MediaType> fromParam(String value) {
        String normalized = StringUtils.normalizeText(value);
        return Arrays.stream(values())
                .filter(type -> type.name().equals(normalized)
                        || StringUtils.normalizeText(type.displayName).equals(normalized)
                        || type.portugueseAlias.equals(normalized))
                .findFirst();
    }
}
