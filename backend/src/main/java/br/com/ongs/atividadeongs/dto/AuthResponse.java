package br.com.ongs.atividadeongs.dto;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiraEm,
        UsuarioResponse usuario
) {
}
