package br.com.ongs.atividadeongs.controller;

import br.com.ongs.atividadeongs.dto.AssinaturaRequest;
import br.com.ongs.atividadeongs.dto.AssinaturaResponse;
import br.com.ongs.atividadeongs.service.AssinaturaService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/assinaturas")
public class AssinaturaController {

    private final AssinaturaService assinaturaService;

    public AssinaturaController(AssinaturaService assinaturaService) {
        this.assinaturaService = assinaturaService;
    }

    @GetMapping("/minhas")
    public ResponseEntity<List<AssinaturaResponse>> listarMinhas(Authentication authentication) {
        return ResponseEntity.ok(assinaturaService.listarMinhas(authentication.getName()));
    }

    @PostMapping
    public ResponseEntity<AssinaturaResponse> criar(@RequestBody AssinaturaRequest dados,
                                                    Authentication authentication) {
        AssinaturaResponse criada = assinaturaService.criar(dados, authentication.getName());
        return ResponseEntity
                .created(URI.create("/api/assinaturas/" + criada.id()))
                .body(criada);
    }

    @PostMapping("/{id}/sincronizar")
    public ResponseEntity<AssinaturaResponse> sincronizar(@PathVariable Long id,
                                                          Authentication authentication) {
        return ResponseEntity.ok(assinaturaService.sincronizar(id, authentication.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<AssinaturaResponse> cancelar(@PathVariable Long id,
                                                       Authentication authentication) {
        return ResponseEntity.ok(assinaturaService.cancelar(id, authentication.getName()));
    }
}
