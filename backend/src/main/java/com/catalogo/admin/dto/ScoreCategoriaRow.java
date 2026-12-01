package com.catalogo.admin.dto;

import java.math.BigDecimal;

/** Nota de uma categoria na ficha do cliente. */
public record ScoreCategoriaRow(Long categoriaId, String categoriaNome, BigDecimal valor) {
}
