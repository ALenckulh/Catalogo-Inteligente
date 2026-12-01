package com.catalogo.admin.dto;

import java.math.BigDecimal;

/** Nota de um produto na ficha do cliente. */
public record ScoreProdutoRow(Long produtoId, String produtoNome, BigDecimal valor) {
}
