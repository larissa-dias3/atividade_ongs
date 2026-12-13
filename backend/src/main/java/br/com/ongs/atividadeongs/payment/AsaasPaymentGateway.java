package br.com.ongs.atividadeongs.payment;

import br.com.ongs.atividadeongs.exception.RegraNegocioException;
import br.com.ongs.atividadeongs.models.Animal;
import br.com.ongs.atividadeongs.models.Assinatura;
import br.com.ongs.atividadeongs.models.Doacao;
import br.com.ongs.atividadeongs.models.FormaPagamento;
import br.com.ongs.atividadeongs.models.Usuario;
import br.com.ongs.atividadeongs.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Integração real com a API v3 do Asaas (Sandbox ou Produção) usando RestClient nativo do Spring.
 * Utiliza Checkout Hospedado (invoiceUrl), evitando coleta ou armazenamento de dados de cartão.
 */
@Service
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "asaas")
public class AsaasPaymentGateway implements PaymentGateway {

    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;
    private final UsuarioRepository usuarioRepository;

    public AsaasPaymentGateway(
            @Value("${app.payment.asaas.base-url:https://api-sandbox.asaas.com/v3}") String baseUrl,
            @Value("${app.payment.asaas.api-key}") String apiKey,
            UsuarioRepository usuarioRepository
    ) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "ASAAS_API_KEY é obrigatória quando app.payment.provider=asaas.");
        }
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("access_token", apiKey)
                .defaultHeader("User-Agent", "CentralPets/1.0")
                .build();
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public String providerName() {
        return "ASAAS";
    }

    @Override
    public CobrancaGateway criarCobrancaAvulsa(Doacao doacao, Usuario doador, Animal animal) {
        String customerId = garantirCliente(doador);
        String billingType = doacao.getFormaPagamento() == FormaPagamento.CARTAO ? "CREDIT_CARD" : "PIX";

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("customer", customerId);
        body.put("billingType", billingType);
        body.put("dueDate", LocalDate.now().plusDays(1).toString());
        body.put("description", "Doação para " + animal.getNome());
        body.put("externalReference", "doacao:" + doacao.getId());

        if (doacao.getFormaPagamento() == FormaPagamento.CARTAO
                && doacao.getParcelas() != null
                && doacao.getParcelas() > 1) {
            body.put("installmentCount", doacao.getParcelas());
            body.put("totalValue", doacao.getValor());
        } else {
            body.put("value", doacao.getValor());
        }

        Map<String, Object> resposta = post("/payments", body);
        String id = texto(resposta.get("id"));
        String invoiceUrl = texto(resposta.get("invoiceUrl"));
        String status = texto(resposta.get("status"));

        return new CobrancaGateway(providerName(), id, invoiceUrl, status);
    }

    @Override
    public CobrancaGateway criarAssinaturaMensal(Assinatura assinatura,
                                                 Doacao doacaoInicial,
                                                 Usuario doador,
                                                 Animal animal) {
        String customerId = garantirCliente(doador);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("customer", customerId);
        body.put("billingType", "CREDIT_CARD");
        body.put("cycle", "MONTHLY");
        body.put("value", assinatura.getValor());
        body.put("nextDueDate", LocalDate.now().toString());
        body.put("description", "Apadrinhamento mensal — " + animal.getNome());
        body.put("externalReference", "assinatura:" + assinatura.getId());

        Map<String, Object> resposta = post("/subscriptions", body);
        String subId = texto(resposta.get("id"));
        String status = texto(resposta.get("status"));
        String invoiceUrl = buscarInvoiceUrlAssinatura(subId);

        return new CobrancaGateway(providerName(), subId, invoiceUrl, status);
    }

    @Override
    public StatusPagamentoGateway consultarCobranca(String gatewayPaymentId) {
        if (gatewayPaymentId == null || gatewayPaymentId.isBlank()) {
            return StatusPagamentoGateway.PENDENTE;
        }
        Map<String, Object> resposta = get("/payments/" + gatewayPaymentId);
        return mapearStatus(texto(resposta.get("status")));
    }

    @Override
    public StatusPagamentoGateway consultarAssinatura(String gatewaySubscriptionId) {
        if (gatewaySubscriptionId == null || gatewaySubscriptionId.isBlank()) {
            return StatusPagamentoGateway.PENDENTE;
        }
        Map<String, Object> lista = get("/subscriptions/" + gatewaySubscriptionId + "/payments?limit=1");
        Map<String, Object> primeiro = primeiroItem(lista);
        if (primeiro == null) {
            return StatusPagamentoGateway.PENDENTE;
        }
        return mapearStatus(texto(primeiro.get("status")));
    }

    @Override
    public void cancelarAssinatura(String gatewaySubscriptionId) {
        if (gatewaySubscriptionId == null || gatewaySubscriptionId.isBlank()) {
            return;
        }
        try {
            restClient.delete()
                    .uri("/subscriptions/{id}", gatewaySubscriptionId)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException e) {
            throw new RegraNegocioException(extrairErroAsaas("Não foi possível cancelar a assinatura no Asaas", e));
        } catch (RestClientException e) {
            throw new RegraNegocioException("Não foi possível cancelar a assinatura no Asaas: " + e.getMessage());
        }
    }

    private String garantirCliente(Usuario doador) {
        if (doador.getAsaasCustomerId() != null && !doador.getAsaasCustomerId().isBlank()) {
            return doador.getAsaasCustomerId();
        }

        String cpfCnpj = limparDigitos(doador.getDocumento());
        if (cpfCnpj.length() != 11 && cpfCnpj.length() != 14) {
            throw new IllegalArgumentException(
                    "Informe um CPF ou CNPJ válido antes de prosseguir para o pagamento no Asaas.");
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", doador.getNome());
        body.put("email", doador.getEmail());
        body.put("cpfCnpj", cpfCnpj);
        String telefone = limparDigitos(doador.getTelefone());
        if (telefone.length() >= 10) {
            body.put("mobilePhone", telefone);
        }

        Map<String, Object> resposta = post("/customers", body);
        String customerId = texto(resposta.get("id"));
        if (customerId == null || customerId.isBlank()) {
            throw new RegraNegocioException("Asaas não retornou o identificador do cliente.");
        }
        doador.setAsaasCustomerId(customerId);
        usuarioRepository.save(doador);
        return customerId;
    }

    private String buscarInvoiceUrlAssinatura(String subscriptionId) {
        if (subscriptionId == null || subscriptionId.isBlank()) {
            return null;
        }
        try {
            Map<String, Object> lista = get("/subscriptions/" + subscriptionId + "/payments?limit=1");
            Map<String, Object> primeiro = primeiroItem(lista);
            return primeiro == null ? null : texto(primeiro.get("invoiceUrl"));
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private Map<String, Object> post(String uri, Map<String, Object> body) {
        try {
            Map<String, Object> resposta = restClient.post()
                    .uri(uri)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(MAP_TYPE);
            return resposta == null ? Map.of() : resposta;
        } catch (RestClientResponseException e) {
            throw new RegraNegocioException(extrairErroAsaas("Erro no pagamento Asaas", e));
        } catch (RestClientException e) {
            throw new RegraNegocioException("Erro ao comunicar com o Asaas: " + e.getMessage());
        }
    }

    private Map<String, Object> get(String uri) {
        try {
            Map<String, Object> resposta = restClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(MAP_TYPE);
            return resposta == null ? Map.of() : resposta;
        } catch (RestClientResponseException e) {
            throw new RegraNegocioException(extrairErroAsaas("Erro ao consultar pagamento no Asaas", e));
        } catch (RestClientException e) {
            throw new RegraNegocioException("Erro ao consultar o Asaas: " + e.getMessage());
        }
    }

    private String extrairErroAsaas(String prefixo, RestClientResponseException e) {
        try {
            Map<String, Object> corpo = e.getResponseBodyAs(MAP_TYPE);
            if (corpo != null && corpo.get("errors") instanceof List<?> erros && !erros.isEmpty()) {
                Object primeiro = erros.get(0);
                if (primeiro instanceof Map<?, ?> mapa && mapa.get("description") != null) {
                    return prefixo + ": " + mapa.get("description");
                }
            }
        } catch (RuntimeException ignored) {
            // fallback abaixo
        }
        return prefixo + " (HTTP " + e.getStatusCode().value() + ").";
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> primeiroItem(Map<String, Object> lista) {
        Object dataObj = lista.get("data");
        if (dataObj instanceof List<?> itens && !itens.isEmpty() && itens.get(0) instanceof Map<?, ?> mapa) {
            return (Map<String, Object>) mapa;
        }
        return null;
    }

    private StatusPagamentoGateway mapearStatus(String status) {
        if (status == null) {
            return StatusPagamentoGateway.PENDENTE;
        }
        return switch (status.toUpperCase()) {
            case "CONFIRMED", "RECEIVED", "RECEIVED_IN_CASH" -> StatusPagamentoGateway.PAGO;
            case "REFUNDED", "DELETED", "OVERDUE", "CHARGEBACK_REQUESTED", "CHARGEBACK_DISPUTE" ->
                    StatusPagamentoGateway.CANCELADO;
            default -> StatusPagamentoGateway.PENDENTE;
        };
    }

    private String limparDigitos(String valor) {
        return valor == null ? "" : valor.replaceAll("\\D", "");
    }

    private String texto(Object valor) {
        return valor == null ? null : String.valueOf(valor);
    }
}
