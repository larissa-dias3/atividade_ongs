package br.com.ongs.atividadeongs;

import br.com.ongs.atividadeongs.repository.AnimalRepository;
import br.com.ongs.atividadeongs.repository.AssinaturaRepository;
import br.com.ongs.atividadeongs.repository.DoacaoRepository;
import br.com.ongs.atividadeongs.repository.OngRepository;
import br.com.ongs.atividadeongs.repository.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class DoacaoAssinaturaWebhookTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private DoacaoRepository doacaoRepository;

    @Autowired
    private AssinaturaRepository assinaturaRepository;

    @Autowired
    private AnimalRepository animalRepository;

    @Autowired
    private OngRepository ongRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    private MockMvc mockMvc;
    private final List<Long> animaisCriados = new ArrayList<>();
    private final List<String> emailsCriados = new ArrayList<>();

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @AfterEach
    void limparRegistros() {
        for (Long animalId : animaisCriados) {
            doacaoRepository.findByAnimalIdOrderByDataDesc(animalId).forEach(doacaoRepository::delete);
        }
        for (String email : emailsCriados) {
            usuarioRepository.findByEmailIgnoreCase(email).ifPresent(usuario ->
                    assinaturaRepository.findByUsuarioIdOrderByIdDesc(usuario.getId())
                            .forEach(assinaturaRepository::delete));
        }
        for (Long animalId : animaisCriados) {
            animalRepository.findById(animalId).ifPresent(animalRepository::delete);
        }
        animaisCriados.clear();

        for (String email : emailsCriados) {
            usuarioRepository.findByEmailIgnoreCase(email).ifPresent(usuario -> {
                ongRepository.findByResponsavelId(usuario.getId()).ifPresent(ongRepository::delete);
                usuarioRepository.delete(usuario);
            });
        }
        emailsCriados.clear();
    }

    private String registrarUsuario(String prefixo, String nome, String perfil) throws Exception {
        String email = prefixo + "-" + UUID.randomUUID() + "@teste.ongs.local";
        emailsCriados.add(email);

        String extraPix = "PROTETOR".equals(perfil)
                ? ", \"tipoChavePix\": \"E-mail\", \"chavePix\": \"" + email + "\""
                : "";

        MvcResult res = mockMvc.perform(post("/api/auth/registrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "%s",
                                  "email": "%s",
                                  "senha": "senhaSegura123",
                                  "perfil": "%s"%s
                                }
                                """.formatted(nome, email, perfil, extraPix)))
                .andExpect(status().isCreated())
                .andReturn();

        return res.getResponse().getContentAsString();
    }

    @Test
    void deveExecutarFluxoPagamentoPendenteWebhookAsaasAssinaturaEEscopoOng() throws Exception {
        String regProtA = registrarUsuario("ong-a", "ONG Alfa Pagamentos", "PROTETOR");
        String tokenProtA = JsonPath.read(regProtA, "$.accessToken");

        String regProtB = registrarUsuario("ong-b", "ONG Beta Pagamentos", "PROTETOR");
        String tokenProtB = JsonPath.read(regProtB, "$.accessToken");

        String regDoador1 = registrarUsuario("doador-1", "Lucas Doador", "DOADOR");
        String tokenDoador1 = JsonPath.read(regDoador1, "$.accessToken");
        Long doador1Id = ((Number) JsonPath.read(regDoador1, "$.usuario.id")).longValue();

        String regDoador2 = registrarUsuario("doador-2", "Ana Doadora", "DOADOR");
        String tokenDoador2 = JsonPath.read(regDoador2, "$.accessToken");

        // Cria animal na ONG Alfa com meta 500
        MvcResult animalRes = mockMvc.perform(post("/api/animais")
                        .header("Authorization", "Bearer " + tokenProtA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Luna",
                                  "especie": "Gato",
                                  "genero": "Fêmea",
                                  "descricao": "Precisa de vacinas e exames.",
                                  "meta": 500.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        Long animalId = ((Number) JsonPath.read(animalRes.getResponse().getContentAsString(), "$.id")).longValue();
        animaisCriados.add(animalId);

        // 1. Doação avulsa no Cartão (3x) nasce PENDENTE e NÃO soma na meta
        MvcResult doacaoAvulsaRes = mockMvc.perform(post("/api/doacoes")
                        .header("Authorization", "Bearer " + tokenDoador1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "animalId": %d,
                                  "valor": 150.00,
                                  "modalidade": "AVULSA",
                                  "formaPagamento": "CARTAO",
                                  "parcelas": 3
                                }
                                """.formatted(animalId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.modalidade").value("AVULSA"))
                .andExpect(jsonPath("$.formaPagamento").value("CARTAO"))
                .andExpect(jsonPath("$.parcelas").value(3))
                .andExpect(jsonPath("$.invoiceUrl").isNotEmpty())
                .andReturn();

        Long doacaoAvulsaId = ((Number) JsonPath.read(
                doacaoAvulsaRes.getResponse().getContentAsString(), "$.id")).longValue();

        // Meta continua zerada enquanto PENDENTE
        mockMvc.perform(get("/api/animais/{id}", animalId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.arrecadado").value(0));

        // 2. Webhook sem token ou com token inválido -> 401
        String webhookAvulsaBody = """
                {
                  "event": "PAYMENT_CONFIRMED",
                  "payment": {
                    "id": "sim_pay_%d",
                    "externalReference": "doacao:%d",
                    "value": 150.00,
                    "status": "CONFIRMED"
                  }
                }
                """.formatted(doacaoAvulsaId, doacaoAvulsaId);

        mockMvc.perform(post("/api/webhooks/asaas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(webhookAvulsaBody))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/webhooks/asaas")
                        .header("asaas-access-token", "token-errado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(webhookAvulsaBody))
                .andExpect(status().isUnauthorized());

        // Webhook válido confirma e soma na meta (idempotente em reenvio)
        mockMvc.perform(post("/api/webhooks/asaas")
                        .header("asaas-access-token", "test-webhook-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(webhookAvulsaBody))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/webhooks/asaas")
                        .header("asaas-access-token", "test-webhook-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(webhookAvulsaBody))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/animais/{id}", animalId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.arrecadado").value(150.0));

        // 3. Apadrinhamento com PIX é rejeitado (400); com CARTAO cria assinatura PENDENTE
        mockMvc.perform(post("/api/doacoes")
                        .header("Authorization", "Bearer " + tokenDoador1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "animalId": %d,
                                  "valor": 80.00,
                                  "modalidade": "PADRINHO",
                                  "formaPagamento": "PIX"
                                }
                                """.formatted(animalId)))
                .andExpect(status().isBadRequest());

        MvcResult doacaoPadrinhoRes = mockMvc.perform(post("/api/doacoes")
                        .header("Authorization", "Bearer " + tokenDoador1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "animalId": %d,
                                  "valor": 80.00,
                                  "modalidade": "PADRINHO",
                                  "formaPagamento": "CARTAO"
                                }
                                """.formatted(animalId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.assinaturaId").isNumber())
                .andReturn();

        String dpJson = doacaoPadrinhoRes.getResponse().getContentAsString();
        Long doacaoPadrinhoId = ((Number) JsonPath.read(dpJson, "$.id")).longValue();
        Long assinaturaId = ((Number) JsonPath.read(dpJson, "$.assinaturaId")).longValue();

        // Confirmação via endpoint simulado ativa assinatura e vincula padrinho
        mockMvc.perform(post("/api/pagamentos/simulado/doacoes/{id}/confirmar", doacaoPadrinhoId)
                        .header("Authorization", "Bearer " + tokenDoador1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DOADO"));

        mockMvc.perform(get("/api/animais/{id}", animalId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.arrecadado").value(230.0))
                .andExpect(jsonPath("$.padrinhoIds[0]").value(doador1Id));

        mockMvc.perform(get("/api/assinaturas/minhas")
                        .header("Authorization", "Bearer " + tokenDoador1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(assinaturaId))
                .andExpect(jsonPath("$[0].valor").value(80.0))
                .andExpect(jsonPath("$[0].status").value("ATIVA"));

        // Renovação mensal via Webhook cria nova doação confirmada (150 + 80 + 80 = 310)
        String renovacaoId = "asaas_pay_ren_" + UUID.randomUUID();
        mockMvc.perform(post("/api/webhooks/asaas")
                        .header("asaas-access-token", "test-webhook-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "event": "PAYMENT_RECEIVED",
                                  "payment": {
                                    "id": "%s",
                                    "subscription": "sim_sub_%d",
                                    "value": 80.00,
                                    "status": "RECEIVED"
                                  }
                                }
                                """.formatted(renovacaoId, assinaturaId)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/animais/{id}", animalId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.arrecadado").value(310.0));

        // 4. Outro usuário não pode cancelar a assinatura (403); o dono cancela normalmente
        mockMvc.perform(delete("/api/assinaturas/{id}", assinaturaId)
                        .header("Authorization", "Bearer " + tokenDoador2))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/assinaturas/{id}", assinaturaId)
                        .header("Authorization", "Bearer " + tokenDoador1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"))
                .andExpect(jsonPath("$.canceladoEm").isNotEmpty());

        mockMvc.perform(get("/api/animais/{id}", animalId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.padrinhoIds.length()").value(0));

        // 5. Escopo Multi-ONG em GET /api/doacoes: Protetor A vê as 3 doações; Protetor B vê 0
        mockMvc.perform(get("/api/doacoes")
                        .header("Authorization", "Bearer " + tokenProtA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));

        mockMvc.perform(get("/api/doacoes")
                        .header("Authorization", "Bearer " + tokenProtB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
