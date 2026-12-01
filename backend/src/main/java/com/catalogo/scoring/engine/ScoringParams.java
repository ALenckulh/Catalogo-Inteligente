package com.catalogo.scoring.engine;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.catalogo.eventos.domain.TipoEvento;
import com.catalogo.scoring.entity.ParametroDecay;
import com.catalogo.scoring.entity.PesoMetrica;

/**
 * Parâmetros do cálculo de score (pesos, λ, bônus e pausa), desacoplados do banco para permitir
 * recalcular com valores persistidos ({@link #from}) ou simular valores propostos ({@link #of}).
 * Record imutável: carregado uma vez e reutilizado para recalcular N sujeitos (recalcularTodos).
 *
 * <p>Os valores por categoria são opcionais: categoria sem linha própria usa o global.
 *
 * @param pesos                   peso de cada tipo de evento (tabela peso_metrica); tipo ausente vale 0
 * @param lambdaGlobal            velocidade do esfriamento (λ); meia-vida = ln 2 ÷ λ dias
 * @param boostGlobal             multiplicador da nota da categoria com conversão nos últimos 30 dias (1,0 = sem bônus)
 * @param lambdaPorCategoria      categoriaId → λ próprio
 * @param boostPorCategoria       categoriaId → boost de conversão próprio
 * @param recorrenciaGlobal       multiplicador da nota da categoria com compra em mais de uma data (1,0 = sem bônus)
 * @param recorrenciaPorCategoria categoriaId → bônus de recorrência próprio
 * @param pausaDias               dias depois de contato ou compra em que o produto não esfria (só global)
 */
public record ScoringParams(
        Map<TipoEvento, Double> pesos,
        double lambdaGlobal,
        double boostGlobal,
        Map<Long, Double> lambdaPorCategoria,
        Map<Long, Double> boostPorCategoria,
        double recorrenciaGlobal,
        Map<Long, Double> recorrenciaPorCategoria,
        int pausaDias
) {

    /** Meia-vida de 90 dias. */
    public static final double LAMBDA_PADRAO = 0.0077;
    /** Multiplicador neutro: × 1,0 não muda a nota. Padrão do boost de conversão e do bônus de recorrência. */
    public static final double BOOST_PADRAO = 1.0;

    /** Contato no WhatsApp ou compra abre uma negociação B2B que leva semanas: o interesse não esfria nesse prazo. */
    public static final short PAUSA_PADRAO = 60;

    /**
     * Eventos que somam na nota da <b>categoria</b> (ex.: filtrar por categoria), não na de produto.
     * Por isso ficam fora do divisor da nota de produto ({@link #scoreMax()}) — senão aumentar o peso
     * deles só reduziria todas as notas de produto. Ver docs/13-MUDANCAS-DE-ESCOPO.md (M2, M3).
     */
    public static final Set<TipoEvento> TIPOS_DE_CATEGORIA =
            Collections.unmodifiableSet(EnumSet.of(TipoEvento.FILTRO_APLICADO));

    /**
     * Compra e retorno somam na nota de produto sem diluir as outras métricas: mudar o peso deles não muda o das demais.
     * Também não punem quem nunca comprou ou voltou: se entrassem no divisor, essa pessoa nunca chegaria a 100.
     */
    private static final Set<TipoEvento> FORA_DO_DIVISOR = Collections.unmodifiableSet(
            EnumSet.of(TipoEvento.FILTRO_APLICADO, TipoEvento.COMPRA, TipoEvento.RETORNO_PAGINA));

    /**
     * Copia os mapas recebidos: quem montou os parâmetros não consegue alterá-los depois, então um recálculo em
     * andamento não vê os valores mudarem no meio. EnumMap nos pesos: mais leve e com ordem fixa por tipo.
     */
    public ScoringParams {
        Map<TipoEvento, Double> copia = new EnumMap<>(TipoEvento.class);
        copia.putAll(pesos);
        pesos = Collections.unmodifiableMap(copia);
        lambdaPorCategoria = Map.copyOf(lambdaPorCategoria);
        boostPorCategoria = Map.copyOf(boostPorCategoria);
        recorrenciaPorCategoria = Map.copyOf(recorrenciaPorCategoria);
    }

    /**
     * Uma linha de parametro_decay (categoriaId nulo = global); recorrência e pausa nulas valem o padrão.
     * Formato comum às duas origens: a tabela ({@link #from}) e o pedido de simulação do admin.
     */
    public record Linha(Long categoriaId, double lambda, double boost, Double recorrencia, Short pausa) {
    }

    /** Parâmetros gravados no banco: tabelas peso_metrica e parametro_decay. */
    public static ScoringParams from(List<PesoMetrica> pesos, List<ParametroDecay> decay) {
        Map<TipoEvento, Double> p = new EnumMap<>(TipoEvento.class);
        for (PesoMetrica m : pesos) {
            p.put(m.getTipoEvento(), m.getPeso().doubleValue());
        }
        // Entidade → Linha, para a montagem ficar num só lugar (of).
        return of(p, decay.stream().map(d -> new Linha(d.getCategoriaId(), d.getLambda().doubleValue(),
                d.getBoostConversao().doubleValue(), d.getBoostRecorrencia().doubleValue(), d.getPausaDias())).toList());
    }

    /**
     * Monta os parâmetros a partir dos pesos e das linhas de decaimento, venham do banco ou da simulação.
     * Sem linha global, valem os padrões (λ 0,0077, bônus 1,0, pausa 60).
     */
    public static ScoringParams of(Map<TipoEvento, Double> pesos, List<Linha> decay) {
        // Começa com os padrões; a linha global, se houver, sobrescreve.
        double lambda = LAMBDA_PADRAO;
        double boost = BOOST_PADRAO;
        double recorrencia = BOOST_PADRAO;
        int pausa = PAUSA_PADRAO;
        Map<Long, Double> lambdaCat = new HashMap<>();
        Map<Long, Double> boostCat = new HashMap<>();
        Map<Long, Double> recorrenciaCat = new HashMap<>();
        for (Linha d : decay) {
            double r = d.recorrencia() != null ? d.recorrencia() : BOOST_PADRAO;
            if (d.categoriaId() == null) {
                // Linha global: vale para toda categoria sem linha própria.
                lambda = d.lambda();
                boost = d.boost();
                recorrencia = r;
                // A pausa só existe na linha global: é uma regra do negócio, não da categoria.
                pausa = d.pausa() != null ? d.pausa() : PAUSA_PADRAO;
            } else {
                // Linha da categoria: substitui o global só para ela.
                lambdaCat.put(d.categoriaId(), d.lambda());
                boostCat.put(d.categoriaId(), d.boost());
                recorrenciaCat.put(d.categoriaId(), r);
            }
        }
        return new ScoringParams(pesos, lambda, boost, lambdaCat, boostCat, recorrencia, recorrenciaCat, pausa);
    }

    /** Peso do tipo de evento; tipo sem peso cadastrado vale 0 (não soma pontos). */
    public double peso(TipoEvento tipo) {
        return pesos.getOrDefault(tipo, 0.0);
    }

    /**
     * Divisor da normalização: soma dos pesos positivos das métricas de produto (o "tamanho do pote").
     * Ex. com os pesos padrão: 0,1 + 1,2 + 0,1 + 1,5 + 0,4 + 0,3 + 0,2 = 3,8.
     */
    public double scoreMax() {
        double max = pesos.entrySet().stream()
                .filter(e -> !FORA_DO_DIVISOR.contains(e.getKey()))
                .mapToDouble(Map.Entry::getValue)
                // Peso 0 não entra: a métrica desligada não pode encolher a nota das outras.
                .filter(v -> v > 0)
                .sum();
        // Todos os pesos zerados: divide por 1 em vez de 0 (evita NaN/infinito).
        return max > 0 ? max : 1.0;
    }

    /** λ da categoria (linha própria em parametro_decay) ou, se não houver, o global (categoria_id NULL). */
    public double lambda(Long categoriaId) {
        return categoriaId != null && lambdaPorCategoria.containsKey(categoriaId)
                ? lambdaPorCategoria.get(categoriaId)
                : lambdaGlobal;
    }

    /** Boost de conversão da categoria ou, se não houver linha própria, o global. */
    public double boost(Long categoriaId) {
        return categoriaId != null && boostPorCategoria.containsKey(categoriaId)
                ? boostPorCategoria.get(categoriaId)
                : boostGlobal;
    }

    /** Peso próprio da compra; sem ele (dado antigo), vale o do WhatsApp. */
    public double pesoCompra() {
        return pesos.getOrDefault(TipoEvento.COMPRA, pesos.getOrDefault(TipoEvento.CONTATO_WHATSAPP, 1.0));
    }

    /** Bônus da categoria com compra em mais de uma data; sem linha própria, o global. */
    public double recorrencia(Long categoriaId) {
        return categoriaId != null && recorrenciaPorCategoria.containsKey(categoriaId)
                ? recorrenciaPorCategoria.get(categoriaId)
                : recorrenciaGlobal;
    }
}
