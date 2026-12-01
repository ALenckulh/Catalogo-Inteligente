package com.catalogo.admin.dto;

/** Um ponto do gráfico: quantos clientes estão em cada nível (QUENTE, MORNO, FRIO, SEM_SCORE). */
public record ScoreFaixaItem(String faixa, long quantidade) {
}
