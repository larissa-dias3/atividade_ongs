package br.com.ongs.atividadeongs.controller;

import br.com.ongs.atividadeongs.dto.AuthResponse;
import br.com.ongs.atividadeongs.dto.LoginRequest;
import br.com.ongs.atividadeongs.dto.RegistroRequest;
import br.com.ongs.atividadeongs.dto.UsuarioResponse;
import br.com.ongs.atividadeongs.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/registrar")
    public ResponseEntity<AuthResponse> registrar(@Valid @RequestBody RegistroRequest dados) {
        AuthResponse resposta = authService.registrar(dados);
        return ResponseEntity
                .created(URI.create("/api/usuarios/" + resposta.usuario().id()))
                .body(resposta);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest dados,
                                              HttpServletRequest request) {
        return ResponseEntity.ok(authService.login(dados, request.getRemoteAddr()));
    }

    @GetMapping("/me")
    public ResponseEntity<UsuarioResponse> me(Authentication authentication) {
        return ResponseEntity.ok(authService.me(authentication.getName()));
    }

    /**
     * Revoga os tokens do usuário (incrementa a versão do token).
     * O cliente também deve descartar o token localmente.
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(Authentication authentication) {
        authService.logout(authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
