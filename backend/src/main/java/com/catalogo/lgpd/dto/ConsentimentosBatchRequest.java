package com.catalogo.lgpd.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

/** Um ou mais consentimentos salvos de uma vez (lista não vazia). */
public record ConsentimentosBatchRequest(
        @NotEmpty @Valid List<ConsentimentoItemRequest> consentimentos
) {
}
