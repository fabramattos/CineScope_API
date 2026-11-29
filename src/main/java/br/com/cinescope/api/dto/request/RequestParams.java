package br.com.cinescope.api.dto.request;

import br.com.cinescope.api.entity.CategoriaVideo;
import br.com.cinescope.api.entity.TipoMidia;
import lombok.Getter;
import lombok.ToString;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Getter
@ToString
public class RequestParams {

    private static final AtomicInteger COUNTER = new AtomicInteger(0);
    private static final int MAX_ID = 1000;

    private final int id;
    private final List<CategoriaVideo> categorias;
    private final RequestRegiao regiao;
    private final TipoMidia tipoMidia;

    public RequestParams(List<CategoriaVideo> categorias, RequestRegiao regiao, TipoMidia tipoMidia) {
        this.id = generateId();
        this.categorias = categorias;
        this.regiao = regiao;
        this.tipoMidia = tipoMidia;
    }

    private static int generateId() {
        return COUNTER.updateAndGet(current -> current >= MAX_ID ? 1 : current + 1);
    }
}
