package br.com.ongs.atividadeongs.dto;

import java.math.BigDecimal;

/**
 * Doação financeira. A identidade do doador vem do token JWT,
 * nunca do corpo da requisição.
 */
public record DoacaoRequest(
        Long animalId,
        BigDecimal valor
) {
}
