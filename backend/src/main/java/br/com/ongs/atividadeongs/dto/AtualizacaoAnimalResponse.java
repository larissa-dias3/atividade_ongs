package br.com.ongs.atividadeongs.dto;

import br.com.ongs.atividadeongs.models.AtualizacaoAnimal;

import java.time.Instant;

public record AtualizacaoAnimalResponse(
        Long id,
        String texto,
        Instant data
) {

    public static AtualizacaoAnimalResponse from(AtualizacaoAnimal atualizacao) {
        return new AtualizacaoAnimalResponse(
                atualizacao.getId(),
                atualizacao.getTexto(),
                atualizacao.getData()
        );
    }
}
