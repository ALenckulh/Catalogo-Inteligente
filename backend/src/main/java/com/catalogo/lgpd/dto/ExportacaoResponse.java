package com.catalogo.lgpd.dto;

import java.util.List;

import com.catalogo.auth.dto.UsuarioResponse;

/**
 * Tudo o que o sistema guarda sobre o titular (portabilidade). As notas de score não entram:
 * são derivadas dos eventos exportados, que são o dado de origem.
 */
public record ExportacaoResponse(
        UsuarioResponse usuario,
        List<ConsentimentoResponse> consentimentos,
        List<Long> favoritosProdutoIds,
        List<ExportEventoItem> eventos,
        List<ExportCompraItem> compras,
        List<SolicitacaoLgpdResponse> solicitacoes
) {
}
