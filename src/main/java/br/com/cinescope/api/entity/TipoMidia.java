package br.com.cinescope.api.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TipoMidia {

    FILME("Filme"),
    SERIE("Série"),
    TODOS("Todos");

    private final String descricao;
}
