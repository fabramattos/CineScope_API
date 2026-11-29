package br.com.cinescope.api.infra.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    PARAMETRO_CATEGORIA_INVALIDO(
            "CS_001",
            HttpStatus.BAD_REQUEST,
            "Parâmetro 'categorias' inválido ou não informado!"
    ),
    PARAMETRO_REGIAO_INVALIDO(
            "CS_002",
            HttpStatus.BAD_REQUEST,
            "Parâmetro 'regiao' com valor inválido!"
    ),
    PARAMETRO_TIPO_MIDIA_INVALIDO(
            "CS_003",
            HttpStatus.BAD_REQUEST,
            "Parâmetro 'tipo' com valor inválido!"
    ),
    PARAMETRO_OBRIGATORIO_AUSENTE(
            "CS_004",
            HttpStatus.BAD_REQUEST,
            "Parâmetro obrigatório não informado!"
    ),
    ERRO_AUTENTICACAO_API_EXTERNA(
            "CS_005",
            HttpStatus.BAD_GATEWAY,
            "Falha de autenticação ao consultar serviço externo de streaming."
    ),
    LIMITE_REQUISICOES_API_EXTERNA(
            "CS_006",
            HttpStatus.TOO_MANY_REQUESTS,
            "Limite de requisições atingido no provedor externo de dados."
    ),
    ERRO_COMUNICACAO_API_EXTERNA(
            "CS_007",
            HttpStatus.BAD_GATEWAY,
            "Falha na comunicação com o provedor externo de dados."
    ),
    ERRO_INTERNO_SERVIDOR(
            "CS_999",
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Erro interno inesperado na API CineScope."
    );

    private final String codigo;
    private final HttpStatus httpStatus;
    private final String mensagemPadrao;
}
