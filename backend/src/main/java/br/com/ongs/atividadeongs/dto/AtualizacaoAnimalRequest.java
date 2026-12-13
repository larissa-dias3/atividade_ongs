package br.com.ongs.atividadeongs.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AtualizacaoAnimalRequest(
        @NotBlank(message = "O texto da atualização é obrigatório.")
        @Size(max = 2000, message = "A atualização deve ter até 2000 caracteres.")
        String texto
) {
}
