package com.catalogo.lgpd.domain;

/** Andamento de uma solicitação do titular, decidido pelo admin. */
public enum StatusSolicitacaoLgpd {
    /** Recém-criada pelo cliente; ninguém olhou ainda. */
    PENDENTE,
    /** O admin está tratando (ou reabriu): ainda sem data de atendimento. */
    EM_PROCESSAMENTO,
    /** Feito. Exclusão e revogação executam a ação ao chegar aqui. */
    ATENDIDA,
    /** Recusada (ex.: pedido sem fundamento); o motivo vai nas observações. */
    REJEITADA
}
