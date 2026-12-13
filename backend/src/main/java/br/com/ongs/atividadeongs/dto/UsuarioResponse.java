package br.com.ongs.atividadeongs.dto;

import br.com.ongs.atividadeongs.models.PerfilUsuario;
import br.com.ongs.atividadeongs.models.Usuario;

import java.time.Instant;

public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        String telefone,
        PerfilUsuario perfil,
        boolean padrinho,
        boolean ativo,
        Instant criadoEm
) {

    public static UsuarioResponse from(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getTelefone(),
                usuario.getPerfil(),
                usuario.getPerfil() == PerfilUsuario.PADRINHO,
                usuario.estaAtivo(),
                usuario.getCriadoEm()
        );
    }
}
