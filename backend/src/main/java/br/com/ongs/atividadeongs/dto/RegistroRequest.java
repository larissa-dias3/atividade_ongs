package br.com.ongs.atividadeongs.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistroRequest(
        @NotBlank(message = "O nome é obrigatório.")
        @Size(max = 120, message = "O nome deve ter até 120 caracteres.")
        String nome,

        @NotBlank(message = "O e-mail é obrigatório.")
        @Email(message = "Informe um e-mail válido.")
        @Size(max = 160, message = "O e-mail deve ter até 160 caracteres.")
        String email,

        @NotBlank(message = "A senha é obrigatória.")
        @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres.")
        String senha,

        @Size(max = 30, message = "O telefone deve ter até 30 caracteres.")
        String telefone,

        @Size(max = 20, message = "O perfil informado é inválido.")
        String perfil,

        @Size(max = 30, message = "O CPF/CNPJ deve ter até 30 caracteres.")
        String documento,

        @Valid
        EnderecoDto endereco,

        @Size(max = 30, message = "O tipo da chave PIX deve ter até 30 caracteres.")
        String tipoChavePix,

        @Size(max = 160, message = "A chave PIX deve ter até 160 caracteres.")
        String chavePix
) {
}
