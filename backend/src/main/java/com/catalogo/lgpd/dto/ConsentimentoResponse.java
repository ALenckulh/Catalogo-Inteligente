package com.catalogo.lgpd.dto;

import java.time.OffsetDateTime;

import com.catalogo.auth.domain.TipoConsentimento;
import com.catalogo.auth.entity.ConsentimentoLgpd;

/** Um consentimento como a tela /conta mostra: tipo, decisão, versão do texto e quando. */
public record ConsentimentoResponse(
        TipoConsentimento tipo,
        boolean aceito,
        String versaoTermos,
        OffsetDateTime aceitoEm
) {
    public static ConsentimentoResponse from(ConsentimentoLgpd c) {
        return new ConsentimentoResponse(c.getTipo(), c.isAceito(), c.getVersaoTermos(), c.getAceitoEm());
    }
}
