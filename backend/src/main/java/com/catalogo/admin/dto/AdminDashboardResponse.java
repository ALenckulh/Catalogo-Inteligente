package com.catalogo.admin.dto;

import java.util.List;

/** Resposta do dashboard: cartões do topo, tabela de leads e dados dos gráficos. */
public record AdminDashboardResponse(
        AdminKpis kpis,
        List<AdminLeadItem> leads,
        AdminDashboardSeries series
) {
}
