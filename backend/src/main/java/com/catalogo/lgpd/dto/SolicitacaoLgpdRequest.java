package com.catalogo.lgpd.dto;

import com.catalogo.lgpd.domain.TipoSolicitacaoLgpd;

import jakarta.validation.constraints.NotNull;

/** Pedido do cliente ao admin; detalhes = texto livre explicando o que quer (vai para as observações). */
public record SolicitacaoLgpdRequest(
        @NotNull TipoSolicitacaoLgpd tipo,
        String detalhes
) {
}
