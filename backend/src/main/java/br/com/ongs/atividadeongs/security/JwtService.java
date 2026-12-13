package br.com.ongs.atividadeongs.security;

import br.com.ongs.atividadeongs.models.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

@Service
public class JwtService {

    private static final int MIN_BYTES_PRODUCAO = 48;
    private static final String SEGREDO_PADRAO_DEV = "dev-secret-key-change-me";

    private final SecretKey chave;
    private final long expiracaoMinutos;

    public JwtService(
            @Value("${app.jwt.secret}") String segredo,
            @Value("${app.jwt.expiracao-minutos:1440}") long expiracaoMinutos,
            @Value("${app.security.require-strong-secret:false}") boolean exigirSegredoForte
    ) {
        byte[] bytes = segredo.getBytes(StandardCharsets.UTF_8);

        if (exigirSegredoForte) {
            if (bytes.length < MIN_BYTES_PRODUCAO) {
                throw new IllegalStateException(
                        "JWT_SECRET deve ter pelo menos " + MIN_BYTES_PRODUCAO + " bytes em produção.");
            }
            if (segredo.contains(SEGREDO_PADRAO_DEV)) {
                throw new IllegalStateException(
                        "JWT_SECRET padrão de desenvolvimento não pode ser usado em produção.");
            }
        }

        this.chave = Keys.hmacShaKeyFor(bytes);
        this.expiracaoMinutos = expiracaoMinutos;
    }

    public String gerarToken(Usuario usuario) {
        Instant agora = Instant.now();
        Instant expiraEm = agora.plus(expiracaoMinutos, ChronoUnit.MINUTES);

        return Jwts.builder()
                .subject(usuario.getEmail())
                .claim("uid", usuario.getId())
                .claim("nome", usuario.getNome())
                .claim("perfil", usuario.getPerfil().name())
                .claim("ver", usuario.getTokenVersion())
                .issuedAt(Date.from(agora))
                .expiration(Date.from(expiraEm))
                .signWith(chave)
                .compact();
    }

    public String extrairEmail(String token) {
        return extrairClaims(token).getSubject();
    }

    public Claims extrairClaims(String token) {
        return Jwts.parser()
                .verifyWith(chave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long expiracaoSegundos() {
        return expiracaoMinutos * 60;
    }
}
