package br.com.ongs.atividadeongs.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record DoarItensRequest(
        @NotEmpty(message = "Selecione pelo menos um item.")
        List<Long> itemIds
) {
}
