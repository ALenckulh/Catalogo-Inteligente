package com.catalogo.admin.dto;

import com.catalogo.lgpd.domain.StatusSolicitacaoLgpd;

import jakarta.validation.constraints.NotNull;

/** Decisão do admin: novo status (não pode voltar a PENDENTE) e, opcional, a resposta ao titular. */
public record PatchSolicitacaoLgpdRequest(
        @NotNull StatusSolicitacaoLgpd status,
        String observacoes
) {
}
