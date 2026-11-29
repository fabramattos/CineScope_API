package br.com.cinescope.api.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Entidade de domínio representando uma plataforma de streaming.
 * Estruturada para receber futuramente dados persistidos em banco próprio
 * (ex.: histórico de preços de assinatura e data da última atualização).
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StreamingPlataforma {

    private String codigo;
    private String nome;
    private String tmdbProviderIds;
    private String modeloMonetizacao;
    private BigDecimal precoMensalReferencia;
    private LocalDate ultimaAtualizacaoPreco;
}
