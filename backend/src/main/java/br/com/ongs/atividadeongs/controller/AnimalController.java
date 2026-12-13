package br.com.ongs.atividadeongs.controller;

import br.com.ongs.atividadeongs.dto.AnimalRequest;
import br.com.ongs.atividadeongs.dto.AnimalResponse;
import br.com.ongs.atividadeongs.dto.AnimalStatusRequest;
import br.com.ongs.atividadeongs.dto.AtualizacaoAnimalRequest;
import br.com.ongs.atividadeongs.dto.DoarItensRequest;
import br.com.ongs.atividadeongs.dto.PadrinhoRequest;
import br.com.ongs.atividadeongs.models.AnimalFoto;
import br.com.ongs.atividadeongs.service.AnimalService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/animais")
public class AnimalController {

    private final AnimalService service;

    public AnimalController(AnimalService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<AnimalResponse>> listar() {
        return ResponseEntity.ok(service.listar());
    }

    @GetMapping("/meus")
    @PreAuthorize("hasAnyRole('ADM', 'PROTETOR')")
    public ResponseEntity<List<AnimalResponse>> listarMeus(Authentication authentication) {
        return ResponseEntity.ok(service.listarMeus(authentication.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AnimalResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscar(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADM', 'PROTETOR')")
    public ResponseEntity<AnimalResponse> criar(@RequestBody AnimalRequest dados,
                                                Authentication authentication) {
        AnimalResponse criado = service.criar(dados, authentication.getName());
        return ResponseEntity.created(URI.create("/api/animais/" + criado.id())).body(criado);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADM', 'PROTETOR')")
    public ResponseEntity<AnimalResponse> atualizar(@PathVariable Long id,
                                                    @RequestBody AnimalRequest dados,
                                                    Authentication authentication) {
        return ResponseEntity.ok(service.atualizar(id, dados, authentication.getName()));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADM', 'PROTETOR')")
    public ResponseEntity<AnimalResponse> alterarStatus(@PathVariable Long id,
                                                        @RequestBody AnimalStatusRequest dados,
                                                        Authentication authentication) {
        return ResponseEntity.ok(service.atualizarStatus(id, dados.status(), authentication.getName()));
    }

    @GetMapping("/{id}/foto")
    public ResponseEntity<byte[]> obterFoto(@PathVariable Long id) {
        AnimalFoto foto = service.buscarFoto(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(foto.getContentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
                .body(foto.getDados());
    }

    @PostMapping(value = "/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADM', 'PROTETOR')")
    public ResponseEntity<AnimalResponse> salvarFoto(@PathVariable Long id,
                                                     @RequestParam("arquivo") MultipartFile arquivo,
                                                     Authentication authentication) {
        return ResponseEntity.ok(service.salvarFoto(id, arquivo, authentication.getName()));
    }

    @DeleteMapping("/{id}/foto")
    @PreAuthorize("hasAnyRole('ADM', 'PROTETOR')")
    public ResponseEntity<AnimalResponse> removerFoto(@PathVariable Long id,
                                                      Authentication authentication) {
        return ResponseEntity.ok(service.removerFoto(id, authentication.getName()));
    }

    @PostMapping("/{id}/itens/doar")
    public ResponseEntity<AnimalResponse> doarItens(@PathVariable Long id,
                                                    @Valid @RequestBody DoarItensRequest dados,
                                                    Authentication authentication) {
        return ResponseEntity.ok(service.doarItens(id, dados.itemIds(), authentication.getName()));
    }

    @PostMapping("/{id}/atualizacoes")
    @PreAuthorize("hasAnyRole('ADM', 'PROTETOR')")
    public ResponseEntity<AnimalResponse> adicionarAtualizacao(
            @PathVariable Long id,
            @Valid @RequestBody AtualizacaoAnimalRequest dados,
            Authentication authentication
    ) {
        return ResponseEntity.ok(service.adicionarAtualizacao(id, dados.texto(), authentication.getName()));
    }

    @DeleteMapping("/{id}/atualizacoes/{atualizacaoId}")
    @PreAuthorize("hasAnyRole('ADM', 'PROTETOR')")
    public ResponseEntity<AnimalResponse> removerAtualizacao(
            @PathVariable Long id,
            @PathVariable Long atualizacaoId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(service.removerAtualizacao(id, atualizacaoId, authentication.getName()));
    }

    @PostMapping("/{id}/padrinhos")
    public ResponseEntity<AnimalResponse> adicionarPadrinho(
            @PathVariable Long id,
            @RequestBody(required = false) PadrinhoRequest dados,
            Authentication authentication
    ) {
        Long usuarioId = dados == null ? null : dados.usuarioId();
        return ResponseEntity.ok(service.adicionarPadrinho(id, usuarioId, authentication.getName()));
    }

    @DeleteMapping("/{id}/padrinhos/{usuarioId}")
    public ResponseEntity<AnimalResponse> removerPadrinho(
            @PathVariable Long id,
            @PathVariable Long usuarioId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(service.removerPadrinho(id, usuarioId, authentication.getName()));
    }
}
