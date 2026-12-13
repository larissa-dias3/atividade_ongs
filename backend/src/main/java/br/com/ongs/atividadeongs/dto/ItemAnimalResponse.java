package br.com.ongs.atividadeongs.dto;

import br.com.ongs.atividadeongs.models.ItemAnimal;
import br.com.ongs.atividadeongs.models.StatusItem;

import java.time.Instant;

public record ItemAnimalResponse(
        Long id,
        String nome,
        StatusItem status,
        String doadorNome,
        Instant doadoEm
) {

    public static ItemAnimalResponse from(ItemAnimal item) {
        return new ItemAnimalResponse(
                item.getId(),
                item.getNome(),
                item.getStatus(),
                item.getDoador() == null ? null : item.getDoador().getNome(),
                item.getDoadoEm()
        );
    }
}
