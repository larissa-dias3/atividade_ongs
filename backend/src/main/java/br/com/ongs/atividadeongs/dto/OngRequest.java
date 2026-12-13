package br.com.ongs.atividadeongs.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

/**
 * Corpo aceito por PUT /api/ong.
 * Campos nulos são ignorados (atualização parcial); os campos obrigatórios
 * são validados no controller.
 */
public record OngRequest(
        @Size(max = 120, message = "O nome da ONG deve ter até 120 caracteres.")
        String nome,

        @Size(max = 4000, message = "A descrição deve ter até 4000 caracteres.")
        String descricao,

        @Size(max = 8000, message = "A história de vida deve ter até 8000 caracteres.")
        String historia,

        @Size(max = 160, message = "A chave PIX deve ter até 160 caracteres.")
        String chavePix,

        @Size(max = 30, message = "O tipo da chave PIX deve ter até 30 caracteres.")
        String tipoChavePix,

        @Size(max = 30, message = "O telefone deve ter até 30 caracteres.")
        String telefone,

        @Size(max = 255, message = "O endereço deve ter até 255 caracteres.")
        String endereco,

        @Valid
        EnderecoDto enderecoDetalhes
) {
}
