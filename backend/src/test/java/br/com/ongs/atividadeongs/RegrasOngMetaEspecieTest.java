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

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class RegrasOngMetaEspecieTest {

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

    private String registrar(String prefixo, String nome, String perfil) throws Exception {
        String email = prefixo + "-" + UUID.randomUUID() + "@teste.ongs.local";
        emailsCriados.add(email);
        String extra = "PROTETOR".equals(perfil)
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
                                """.formatted(nome, email, perfil, extra)))
                .andExpect(status().isCreated())
                .andReturn();
        return res.getResponse().getContentAsString();
    }

    @Test
    void deveNormalizarEspeciesExporOngsComHistoriaEInativarAoAtingirMeta() throws Exception {
        String regProtetor = registrar("ong-historia", "Santuário Vida Nova", "PROTETOR");
        String tokenProtetor = JsonPath.read(regProtetor, "$.accessToken");
        Long ongId = ((Number) JsonPath.read(regProtetor, "$.usuario.ongId")).longValue();

        String regDoador = registrar("doador-meta", "Bianca Doadora", "DOADOR");
        String tokenDoador = JsonPath.read(regDoador, "$.accessToken");

        // Atualiza ONG com história de vida
        mockMvc.perform(put("/api/ong")
                        .header("Authorization", "Bearer " + tokenProtetor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "descricao": "Acolhimento de animais idosos e resgatados.",
                                  "historia": "Começamos em 2020 cuidando de 4 cães abandonados na rodovia e hoje acolhemos dezenas de vidas."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.historia").value(
                        "Começamos em 2020 cuidando de 4 cães abandonados na rodovia e hoje acolhemos dezenas de vidas."));

        // Cria 2 animais com variações de espécie ("cachorros" e "gatos")
        MvcResult a1Res = mockMvc.perform(post("/api/animais")
                        .header("Authorization", "Bearer " + tokenProtetor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Rex",
                                  "especie": "cachorros",
                                  "genero": "Macho",
                                  "descricao": "Cirurgia ortopédica urgente.",
                                  "meta": 200.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.especie").value("Cachorro"))
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andReturn();
        Long rexId = ((Number) JsonPath.read(a1Res.getResponse().getContentAsString(), "$.id")).longValue();
        animaisCriados.add(rexId);

        MvcResult a2Res = mockMvc.perform(post("/api/animais")
                        .header("Authorization", "Bearer " + tokenProtetor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Mimi",
                                  "especie": "gatos",
                                  "genero": "Fêmea",
                                  "descricao": "Vacinas e castração.",
                                  "meta": 300.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.especie").value("Gato"))
                .andReturn();
        Long mimiId = ((Number) JsonPath.read(a2Res.getResponse().getContentAsString(), "$.id")).longValue();
        animaisCriados.add(mimiId);

        // Leitura pública de ONGs (sem autenticação) traz história e contadores corretos
        mockMvc.perform(get("/api/ongs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome", hasItem("Santuário Vida Nova")));

        mockMvc.perform(get("/api/ongs/{id}", ongId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Santuário Vida Nova"))
                .andExpect(jsonPath("$.historia").isNotEmpty())
                .andExpect(jsonPath("$.animaisAtivos").value(2))
                .andExpect(jsonPath("$.totalAnimais").value(2));

        // Doação de R$ 200 (meta inteira do Rex): pendente mantém ATIVO
        MvcResult doacaoRes = mockMvc.perform(post("/api/doacoes")
                        .header("Authorization", "Bearer " + tokenDoador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "animalId": %d,
                                  "valor": 200.00,
                                  "modalidade": "AVULSA",
                                  "formaPagamento": "PIX"
                                }
                                """.formatted(rexId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andReturn();
        Long doacaoId = ((Number) JsonPath.read(doacaoRes.getResponse().getContentAsString(), "$.id")).longValue();

        mockMvc.perform(get("/api/animais/{id}", rexId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ATIVO"));

        // Ao confirmar pagamento, Rex atinge 100% da meta e é inativado automaticamente
        mockMvc.perform(post("/api/pagamentos/simulado/doacoes/{id}/confirmar", doacaoId)
                        .header("Authorization", "Bearer " + tokenDoador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DOADO"));

        mockMvc.perform(get("/api/animais/{id}", rexId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INATIVO"))
                .andExpect(jsonPath("$.metaAtingida").value(true))
                .andExpect(jsonPath("$.percentual").value(100));

        // Nova doação para animal já inativado retorna 409 Conflict
        mockMvc.perform(post("/api/doacoes")
                        .header("Authorization", "Bearer " + tokenDoador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "animalId": %d,
                                  "valor": 10.00,
                                  "modalidade": "AVULSA",
                                  "formaPagamento": "PIX"
                                }
                                """.formatted(rexId)))
                .andExpect(status().isConflict());

        // Contadores da ONG refletem 1 animal ativo e 2 no total
        mockMvc.perform(get("/api/ongs/{id}", ongId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.animaisAtivos").value(1))
                .andExpect(jsonPath("$.totalAnimais").value(2));
    }
}
