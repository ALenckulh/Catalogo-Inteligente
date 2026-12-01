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
 * Parâmetros do cálculo de score (pesos, λ e boost), desacoplados do banco para permitir
 * recalcular com valores persistidos ({@link #from}) ou simular valores propostos.
 * Record imutável: carregado uma vez e reutilizado para recalcular N sujeitos (recalcularTodos).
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

    /** Compra e retorno somam na nota de produto sem diluir as outras métricas: mudar o peso deles não muda o das demais. */
    private static final Set<TipoEvento> FORA_DO_DIVISOR = Collections.unmodifiableSet(
            EnumSet.of(TipoEvento.FILTRO_APLICADO, TipoEvento.COMPRA, TipoEvento.RETORNO_PAGINA));

    public ScoringParams {
        Map<TipoEvento, Double> copia = new EnumMap<>(TipoEvento.class);
        copia.putAll(pesos);
        pesos = Collections.unmodifiableMap(copia);
        lambdaPorCategoria = Map.copyOf(lambdaPorCategoria);
        boostPorCategoria = Map.copyOf(boostPorCategoria);
        recorrenciaPorCategoria = Map.copyOf(recorrenciaPorCategoria);
    }

    /** Uma linha de parametro_decay (categoriaId nulo = global); recorrência e pausa nulas valem o padrão. */
    public record Linha(Long categoriaId, double lambda, double boost, Double recorrencia, Short pausa) {
    }

    public static ScoringParams from(List<PesoMetrica> pesos, List<ParametroDecay> decay) {
        Map<TipoEvento, Double> p = new EnumMap<>(TipoEvento.class);
        for (PesoMetrica m : pesos) {
            p.put(m.getTipoEvento(), m.getPeso().doubleValue());
        }
        return of(p, decay.stream().map(d -> new Linha(d.getCategoriaId(), d.getLambda().doubleValue(),
                d.getBoostConversao().doubleValue(), d.getBoostRecorrencia().doubleValue(), d.getPausaDias())).toList());
    }

    public static ScoringParams of(Map<TipoEvento, Double> pesos, List<Linha> decay) {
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
                lambda = d.lambda();
                boost = d.boost();
                recorrencia = r;
                pausa = d.pausa() != null ? d.pausa() : PAUSA_PADRAO;
            } else {
                lambdaCat.put(d.categoriaId(), d.lambda());
                boostCat.put(d.categoriaId(), d.boost());
                recorrenciaCat.put(d.categoriaId(), r);
            }
        }
        return new ScoringParams(pesos, lambda, boost, lambdaCat, boostCat, recorrencia, recorrenciaCat, pausa);
    }

    public double peso(TipoEvento tipo) {
        return pesos.getOrDefault(tipo, 0.0);
    }

    /** Divisor da normalização: soma dos pesos positivos das métricas de produto. */
    public double scoreMax() {
        double max = pesos.entrySet().stream()
                .filter(e -> !FORA_DO_DIVISOR.contains(e.getKey()))
                .mapToDouble(Map.Entry::getValue)
                .filter(v -> v > 0)
                .sum();
        return max > 0 ? max : 1.0;
    }

    /** λ da categoria (linha própria em parametro_decay) ou, se não houver, o global (categoria_id NULL). */
    public double lambda(Long categoriaId) {
        return categoriaId != null && lambdaPorCategoria.containsKey(categoriaId)
                ? lambdaPorCategoria.get(categoriaId)
                : lambdaGlobal;
    }

    public double boost(Long categoriaId) {
        return categoriaId != null && boostPorCategoria.containsKey(categoriaId)
                ? boostPorCategoria.get(categoriaId)
                : boostGlobal;
    }

    /** Peso próprio da compra; sem ele (dado antigo), vale o do WhatsApp. */
    public double pesoCompra() {
        return pesos.getOrDefault(TipoEvento.COMPRA, pesos.getOrDefault(TipoEvento.CONTATO_WHATSAPP, 1.0));
    }

    /** Bônus da categoria com compra em mais de uma data. */
    public double recorrencia(Long categoriaId) {
        return categoriaId != null && recorrenciaPorCategoria.containsKey(categoriaId)
                ? recorrenciaPorCategoria.get(categoriaId)
                : recorrenciaGlobal;
    }
}
