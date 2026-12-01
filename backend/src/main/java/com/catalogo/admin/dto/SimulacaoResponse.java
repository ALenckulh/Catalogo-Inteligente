package com.catalogo.admin.dto;

import java.time.OffsetDateTime;
import java.util.List;

import com.catalogo.admin.domain.NivelInteresse;

/**
 * Resultado da simulação de parâmetros de score: impacto nos clientes atuais e precisão
 * medida em backtest no histórico real. Percentuais são frações (0–1); null = indefinido.
 */
public record SimulacaoResponse(Impacto impacto, Precisao precisao) {

    /** Quantos clientes ficam em cada nível. */
    public record NivelContagem(NivelInteresse nivel, long quantidade) {
    }

    /** Cliente que muda de nível com os ajustes, com a nota antes e depois. */
    public record MudancaCliente(
            Long usuarioId,
            String nome,
            NivelInteresse nivelAtual,
            NivelInteresse nivelProposto,
            Double notaAtual,
            Double notaProposta
    ) {
    }

    /** Quantos clientes têm a categoria como favorita (maior nota de categoria). */
    public record CategoriaContagem(Long categoriaId, String nome, long quantidade) {
    }

    /** Categoria favorita do cliente hoje e com os ajustes; null = nenhuma. */
    public record MudancaCategoria(Long usuarioId, String nome, String categoriaAtual, String categoriaProposta) {
    }

    /**
     * Efeito dos ajustes nos clientes de hoje: distribuição de níveis, nota média, quem muda de nível
     * e quem muda de categoria favorita (atual × proposta).
     */
    public record Impacto(
            int clientesAnalisados,
            List<NivelContagem> atual,
            List<NivelContagem> proposta,
            Double notaMediaAtual,
            Double notaMediaProposta,
            int mudamDeNivel,
            List<MudancaCliente> mudancas,
            int mudamDeCategoria,
            List<CategoriaContagem> categoriasAtual,
            List<CategoriaContagem> categoriasProposta,
            List<MudancaCategoria> mudancasCategoria
    ) {
    }

    /** Quanto confiar no backtest, pelo nº de clientes que converteram depois do corte: < 10, < 30, 30 ou mais. */
    public enum Confianca { BAIXA, MEDIA, ALTA }

    /**
     * Qualidade da previsão no backtest.
     *
     * @param precisaoQuentes dos marcados Quentes, quantos converteram de fato
     * @param recallQuentes   dos que converteram, quantos estavam marcados Quentes
     * @param auc             chance de quem converteu ter nota maior que quem não converteu (0,5 = chute)
     * @param acertoTop3      das conversões em produto, quantas foram num dos 3 produtos de maior nota
     * @param quentes         quantos clientes ficaram Quentes
     */
    public record Metricas(
            Double precisaoQuentes,
            Double recallQuentes,
            Double auc,
            Double acertoTop3,
            int quentes
    ) {
    }

    /** {@code corte} null quando não há histórico suficiente para o backtest. */
    public record Precisao(
            OffsetDateTime corte,
            int amostras,
            int conversoes,
            Confianca confianca,
            Metricas atual,
            Metricas proposta
    ) {
    }
}
