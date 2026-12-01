package com.catalogo.admin.dto;

import java.math.BigDecimal;

/** Uma linha de parametro_decay para a tela; categoriaId e categoriaNome nulos = linha global. */
public record ParametroDecayResponse(
        Long categoriaId,
        String categoriaNome,
        BigDecimal lambda,
        BigDecimal boostConversao,
        BigDecimal boostRecorrencia,
        Short pausaDias
) {
}
