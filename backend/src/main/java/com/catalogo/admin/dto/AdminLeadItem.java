package com.catalogo.admin.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.catalogo.auth.domain.TipoUsuario;

/**
 * Linha da tabela "leads mais quentes" do dashboard (só quem consentiu contato e cookies).
 *
 * @param scoreMaxProduto  nota do cliente = maior nota de produto
 * @param topCategoria     categoria favorita (maior nota de categoria)
 * @param ultimaAtividade  último evento registrado
 * @param proximaCompra    produto ativo de maior nota que ele não comprou nos últimos 30 dias
 */
public record AdminLeadItem(
        Long usuarioId,
        String nome,
        TipoUsuario tipo,
        String email,
        String telefone,
        BigDecimal scoreMaxProduto,
        String topCategoria,
        OffsetDateTime ultimaAtividade,
        String proximaCompra
) {
}
