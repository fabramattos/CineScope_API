package br.com.cinescope.api.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum MediaType {

    MOVIE("Filme"),
    SERIES("Série"),
    ALL("Todos");

    private final String displayName;
}
