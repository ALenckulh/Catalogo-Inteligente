package com.catalogo.admin.dto;

/** Um ponto do gráfico: quantos clientes têm esta categoria como favorita. */
public record LeadsPorCategoriaItem(String categoria, long quantidade) {
}
