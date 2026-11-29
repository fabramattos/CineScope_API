package br.com.cinescope.api.dto.request;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RequestRegiao {
    BR("BR"),
    US("US");

    private final String valor;
}
