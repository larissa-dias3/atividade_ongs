package br.com.ongs.atividadeongs.dto;

import br.com.ongs.atividadeongs.models.PerfilUsuario;
import br.com.ongs.atividadeongs.models.Usuario;

import java.time.Instant;

public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        String telefone,
        String documento,
        EnderecoDto endereco,
        PerfilUsuario perfil,
        boolean padrinho,
        boolean ativo,
        Long ongId,
        Instant criadoEm
) {

    public static UsuarioResponse from(Usuario usuario) {
        return from(usuario, null);
    }

    public static UsuarioResponse from(Usuario usuario, Long ongId) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getTelefone(),
                usuario.getDocumento(),
                EnderecoDto.fromUsuario(usuario),
                usuario.getPerfil(),
                usuario.getPerfil() == PerfilUsuario.PADRINHO,
                usuario.estaAtivo(),
                ongId,
                usuario.getCriadoEm()
        );
    }
}
