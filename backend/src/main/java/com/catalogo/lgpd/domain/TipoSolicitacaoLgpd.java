package com.catalogo.lgpd.domain;

/** Direitos do titular (LGPD art. 18) que viram uma solicitação registrada. */
public enum TipoSolicitacaoLgpd {
    /** Cópia dos dados. Atendida na hora (GET /api/conta/exportar); fica só o registro. */
    EXPORTACAO,
    /** Apagar a conta. Pelo DELETE /api/conta é na hora; pedida ao admin, ao ser ATENDIDA. */
    EXCLUSAO,
    /** Retirar os consentimentos opcionais (rastreamento e contato). */
    REVOGACAO_CONSENTIMENTO,
    /** Corrigir um dado que o cliente não edita sozinho (ex.: e-mail, CPF). O admin corrige à mão. */
    CORRECAO
}
