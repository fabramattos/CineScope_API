package br.com.cinescope.api.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CategoryOperator {

    OR("|"),
    AND(",");

    private final String tmdbSeparator;
}
