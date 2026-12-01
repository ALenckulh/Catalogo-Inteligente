package com.catalogo.lgpd.dto;

import java.time.OffsetDateTime;

import com.catalogo.eventos.domain.TipoEvento;

/** Evento na exportação: o que o cliente fez, quando e em qual produto (nulo em filtro por categoria). */
public record ExportEventoItem(
        TipoEvento tipo,
        OffsetDateTime ocorridoEm,
        Long produtoId
) {
}
