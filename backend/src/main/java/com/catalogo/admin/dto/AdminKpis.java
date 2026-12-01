package com.catalogo.admin.dto;

/**
 * Cartões do topo do dashboard.
 *
 * @param usuariosAtivos clientes PF/PJ com conta não excluída
 * @param produtosAtivos produtos visíveis no catálogo
 * @param contatos7d     cliques em "chamar no WhatsApp" nos últimos 7 dias
 * @param leadsScoreAlto clientes Quentes (nota máxima ≥ 70) que permitem ver o interesse
 */
public record AdminKpis(
        long usuariosAtivos,
        long produtosAtivos,
        long contatos7d,
        long leadsScoreAlto
) {
}
