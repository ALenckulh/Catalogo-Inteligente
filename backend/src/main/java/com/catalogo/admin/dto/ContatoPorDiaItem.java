package com.catalogo.admin.dto;

import java.time.LocalDate;

/** Um ponto do gráfico: contatos pelo WhatsApp num dia (de Brasília). */
public record ContatoPorDiaItem(LocalDate data, long quantidade) {
}
