package br.com.ongs.atividadeongs.dto;

import java.math.BigDecimal;

public record AssinaturaRequest(
        Long animalId,
        BigDecimal valor
) {
}
