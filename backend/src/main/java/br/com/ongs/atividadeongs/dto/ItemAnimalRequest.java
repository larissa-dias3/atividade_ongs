package br.com.ongs.atividadeongs.dto;

import br.com.ongs.atividadeongs.models.StatusItem;

public record ItemAnimalRequest(
        Long id,
        String nome,
        StatusItem status
) {
}
