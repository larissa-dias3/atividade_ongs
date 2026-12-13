package br.com.ongs.atividadeongs.controller;

import br.com.ongs.atividadeongs.dto.AsaasWebhookPayload;
import br.com.ongs.atividadeongs.dto.DoacaoResponse;
import br.com.ongs.atividadeongs.service.DoacaoService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

@RestController
public class PagamentoWebhookController {

    private final DoacaoService doacaoService;
    private final String webhookToken;

    public PagamentoWebhookController(
            DoacaoService doacaoService,
            @Value("${app.payment.asaas.webhook-token:}") String webhookToken
    ) {
        this.doacaoService = doacaoService;
        this.webhookToken = webhookToken == null ? "" : webhookToken.trim();
    }

    @PostMapping("/api/webhooks/asaas")
    public ResponseEntity<Map<String, String>> receberWebhookAsaas(
            @RequestHeader(value = "asaas-access-token", required = false) String tokenRecebido,
            @RequestBody AsaasWebhookPayload payload
    ) {
        if (!tokenValido(tokenRecebido)) {
            return ResponseEntity.status(401).body(Map.of("mensagem", "Token de webhook inválido."));
        }
        doacaoService.processarWebhookAsaas(payload);
        return ResponseEntity.ok(Map.of("status", "ok"));
    }

    @PostMapping("/api/pagamentos/simulado/doacoes/{id}/confirmar")
    public ResponseEntity<DoacaoResponse> confirmarSimulado(@PathVariable Long id,
                                                            Authentication authentication) {
        return ResponseEntity.ok(doacaoService.confirmarDoacaoPorUsuarioSimulado(id, authentication.getName()));
    }

    @PostMapping("/api/pagamentos/simulado/doacoes/{id}/cancelar")
    public ResponseEntity<DoacaoResponse> cancelarSimulado(@PathVariable Long id,
                                                           Authentication authentication) {
        return ResponseEntity.ok(doacaoService.cancelarDoacaoPorUsuarioSimulado(id, authentication.getName()));
    }

    private boolean tokenValido(String recebido) {
        if (webhookToken.isEmpty() || recebido == null || recebido.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                webhookToken.getBytes(StandardCharsets.UTF_8),
                recebido.trim().getBytes(StandardCharsets.UTF_8)
        );
    }
}
