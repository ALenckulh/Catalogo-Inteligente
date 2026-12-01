package com.catalogo.admin.dto;

import java.math.BigDecimal;

import com.catalogo.scoring.entity.FaixaPrecoUsuario;

/**
 * Faixa de preço do cliente na ficha do admin.
 *
 * @param medianaComConversao preço típico do que ele contatou ou comprou (o que paga de fato)
 * @param medianaSemConversao preço típico do que ele só olhou
 * @param gapPreco            sem − com: positivo = olha produtos mais caros do que compra
 */
public record FaixaPrecoRow(
        BigDecimal medianaComConversao,
        BigDecimal medianaSemConversao,
        BigDecimal gapPreco
) {
    public static FaixaPrecoRow from(FaixaPrecoUsuario f) {
        // Sem faixa calculada (ou sem consentimento de cookies): tudo nulo, a tela mostra "—".
        if (f == null) {
            return new FaixaPrecoRow(null, null, null);
        }
        return new FaixaPrecoRow(f.getMedianaComConversao(), f.getMedianaSemConversao(), f.getGapPreco());
    }
}
