package br.com.ongs.atividadeongs.controller;

import br.com.ongs.atividadeongs.dto.DoacaoRequest;
import br.com.ongs.atividadeongs.dto.DoacaoResponse;
import br.com.ongs.atividadeongs.service.DoacaoService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/doacoes")
public class DoacaoController {

    private final DoacaoService doacaoService;

    public DoacaoController(DoacaoService doacaoService) {
        this.doacaoService = doacaoService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADM', 'PROTETOR')")
    public ResponseEntity<List<DoacaoResponse>> listar(Authentication authentication) {
        return ResponseEntity.ok(doacaoService.listar(authentication.getName()));
    }

    @GetMapping("/minhas")
    public ResponseEntity<List<DoacaoResponse>> listarMinhas(Authentication authentication) {
        return ResponseEntity.ok(doacaoService.listarMinhas(authentication.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DoacaoResponse> buscarPorId(@PathVariable Long id,
                                                      Authentication authentication) {
        return ResponseEntity.ok(doacaoService.buscarPorId(id, authentication.getName()));
    }

    @PostMapping
    public ResponseEntity<DoacaoResponse> criar(
            @RequestBody DoacaoRequest dados,
            Authentication authentication
    ) {
        DoacaoResponse criada = doacaoService.criar(dados, authentication.getName());

        return ResponseEntity
                .created(URI.create("/api/doacoes/" + criada.id()))
                .body(criada);
    }

    @PostMapping("/{id}/sincronizar")
    public ResponseEntity<DoacaoResponse> sincronizar(@PathVariable Long id,
                                                      Authentication authentication) {
        return ResponseEntity.ok(doacaoService.sincronizar(id, authentication.getName()));
    }
}
