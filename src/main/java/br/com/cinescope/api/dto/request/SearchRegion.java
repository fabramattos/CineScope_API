package br.com.cinescope.api.dto.request;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SearchRegion {
    BR("BR"),
    US("US");

    private final String value;
}
