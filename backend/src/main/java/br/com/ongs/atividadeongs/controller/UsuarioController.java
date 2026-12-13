package br.com.ongs.atividadeongs.controller;

import br.com.ongs.atividadeongs.dto.AlterarSenhaRequest;
import br.com.ongs.atividadeongs.dto.AtualizarUsuarioRequest;
import br.com.ongs.atividadeongs.dto.AuthResponse;
import br.com.ongs.atividadeongs.dto.UsuarioResponse;
import br.com.ongs.atividadeongs.exception.RecursoNaoEncontradoException;
import br.com.ongs.atividadeongs.models.PerfilUsuario;
import br.com.ongs.atividadeongs.repository.UsuarioRepository;
import br.com.ongs.atividadeongs.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioRepository usuarioRepository;
    private final AuthService authService;

    public UsuarioController(UsuarioRepository usuarioRepository, AuthService authService) {
        this.usuarioRepository = usuarioRepository;
        this.authService = authService;
    }

    @GetMapping("/todos")
    @PreAuthorize("hasRole('ADM')")
    public ResponseEntity<List<UsuarioResponse>> listarTodos() {
        return ResponseEntity.ok(
                usuarioRepository.findAll()
                        .stream()
                        .map(UsuarioResponse::from)
                        .toList()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponse> buscarPorId(@PathVariable Long id,
                                                       Authentication authentication) {
        UsuarioResponse atual = authService.me(authentication.getName());

        if (atual.perfil() != PerfilUsuario.ADM && !atual.id().equals(id)) {
            throw new AccessDeniedException("Acesso negado.");
        }

        return usuarioRepository.findById(id)
                .map(UsuarioResponse::from)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
    }

    @PatchMapping("/me")
    public ResponseEntity<UsuarioResponse> atualizarMe(
            @Valid @RequestBody AtualizarUsuarioRequest dados,
            Authentication authentication
    ) {
        return ResponseEntity.ok(authService.atualizar(authentication.getName(), dados));
    }

    @PutMapping("/me/senha")
    public ResponseEntity<AuthResponse> alterarSenha(
            @Valid @RequestBody AlterarSenhaRequest dados,
            Authentication authentication
    ) {
        return ResponseEntity.ok(authService.alterarSenha(authentication.getName(), dados));
    }
}
