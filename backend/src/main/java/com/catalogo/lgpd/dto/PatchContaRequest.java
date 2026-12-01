package com.catalogo.lgpd.dto;

/**
 * Alteração da conta. Campo nulo = não altera; telefone ou e-mail alternativo em branco = limpa.
 * novaSenha só é aceita com senhaAtual correta.
 */
public record PatchContaRequest(
        String telefone,
        String emailAlternativo,
        String nomeCompleto,
        Short idade,
        String senhaAtual,
        String novaSenha
) {
}
