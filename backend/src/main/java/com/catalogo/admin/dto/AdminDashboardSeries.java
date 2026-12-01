package com.catalogo.admin.dto;

import java.util.List;

/** Dados dos três gráficos: clientes por nível, contatos por dia (14 dias) e leads por categoria. */
public record AdminDashboardSeries(
        List<ScoreFaixaItem> distribuicaoScores,
        List<ContatoPorDiaItem> contatosPorDia,
        List<LeadsPorCategoriaItem> leadsPorCategoria
) {
}
