package br.com.ongs.atividadeongs.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

public record AtualizarUsuarioRequest(
        @Size(max = 120, message = "O nome deve ter até 120 caracteres.")
        String nome,

        @Size(max = 30, message = "O telefone deve ter até 30 caracteres.")
        String telefone,

        @Size(max = 30, message = "O CPF/CNPJ deve ter até 30 caracteres.")
        String documento,

        @Valid
        EnderecoDto endereco
) {
}
