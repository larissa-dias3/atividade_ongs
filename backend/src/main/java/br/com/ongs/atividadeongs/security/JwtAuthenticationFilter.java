package br.com.ongs.atividadeongs.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIXO_BEARER = "Bearer ";

    private final JwtService jwtService;
    private final UsuarioUserDetailsService usuarioUserDetailsService;

    public JwtAuthenticationFilter(JwtService jwtService,
                                   UsuarioUserDetailsService usuarioUserDetailsService) {
        this.jwtService = jwtService;
        this.usuarioUserDetailsService = usuarioUserDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");

        if (header == null || !header.startsWith(PREFIXO_BEARER)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(PREFIXO_BEARER.length()).trim();

        try {
            Claims claims = jwtService.extrairClaims(token);
            String email = claims.getSubject();
            Object versaoClaim = claims.get("ver");

            if (email != null && versaoClaim != null
                    && SecurityContextHolder.getContext().getAuthentication() == null) {
                UsuarioUserDetails usuario = usuarioUserDetailsService.carregarPorEmail(email);
                int versaoToken = ((Number) versaoClaim).intValue();

                // Token revogado (logout/troca de senha) ou de outra geração.
                if (versaoToken == usuario.getTokenVersion()) {
                    UsernamePasswordAuthenticationToken autenticacao =
                            new UsernamePasswordAuthenticationToken(
                                    usuario,
                                    null,
                                    usuario.getAuthorities()
                            );
                    autenticacao.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(autenticacao);
                }
            }
        } catch (JwtException | IllegalArgumentException | AuthenticationException ignored) {
            // Token inválido/expirado/revogado: segue sem autenticação.
            // As rotas protegidas retornam 401 pelo RestAuthenticationEntryPoint.
        }

        filterChain.doFilter(request, response);
    }
}
