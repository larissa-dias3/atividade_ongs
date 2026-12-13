package br.com.ongs.atividadeongs;

import br.com.ongs.atividadeongs.repository.AnimalFotoRepository;
import br.com.ongs.atividadeongs.repository.AnimalRepository;
import br.com.ongs.atividadeongs.repository.OngRepository;
import br.com.ongs.atividadeongs.repository.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class AnimalFotoItemAtualizacaoTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private AnimalRepository animalRepository;

    @Autowired
    private AnimalFotoRepository animalFotoRepository;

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
            animalFotoRepository.findById(animalId).ifPresent(animalFotoRepository::delete);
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
    void deveExecutarCrudAnimalFotoByteaOwnershipItensEAtualizacoes() throws Exception {
        String regProtetorA = registrarUsuario("prot-a", "ONG Alfa", "PROTETOR");
        String tokenA = JsonPath.read(regProtetorA, "$.accessToken");

        String regProtetorB = registrarUsuario("prot-b", "ONG Beta", "PROTETOR");
        String tokenB = JsonPath.read(regProtetorB, "$.accessToken");

        String regDoador = registrarUsuario("doador", "João Doador", "DOADOR");
        String tokenDoador = JsonPath.read(regDoador, "$.accessToken");
        Integer doadorIdInt = JsonPath.read(regDoador, "$.usuario.id");
        Long doadorId = doadorIdInt.longValue();

        // 1. Protetor A cria animal completo
        MvcResult criadoRes = mockMvc.perform(post("/api/animais")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Thor",
                                  "especie": "Cachorro",
                                  "genero": "Macho",
                                  "idade": "2 anos",
                                  "descricao": "Resgatado precisando de cirurgia.",
                                  "meta": 1500.00,
                                  "mensalidadeSugerida": 75.00,
                                  "urgente": true,
                                  "necessidades": ["Ração", "Antibiótico"],
                                  "itens": [
                                    {"nome": "Ração 15kg"},
                                    {"nome": "Cobertor"}
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Thor"))
                .andExpect(jsonPath("$.genero").value("Macho"))
                .andExpect(jsonPath("$.urgente").value(true))
                .andExpect(jsonPath("$.ongNome").value("ONG Alfa"))
                .andExpect(jsonPath("$.publicadoEm").isNotEmpty())
                .andExpect(jsonPath("$.itens.length()").value(2))
                .andReturn();

        String criadoJson = criadoRes.getResponse().getContentAsString();
        Long animalId = ((Number) JsonPath.read(criadoJson, "$.id")).longValue();
        Long primeiroItemId = ((Number) JsonPath.read(criadoJson, "$.itens[0].id")).longValue();
        animaisCriados.add(animalId);

        // GET /api/animais/meus isola por ONG
        mockMvc.perform(get("/api/animais/meus")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(animalId));

        mockMvc.perform(get("/api/animais/meus")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // 2. Upload de foto BYTEA (rejeita tipo inválido, aceita JPEG e serve publicamente)
        MockMultipartFile arquivoInvalido = new MockMultipartFile(
                "arquivo", "nota.txt", MediaType.TEXT_PLAIN_VALUE, "texto".getBytes());
        mockMvc.perform(multipart("/api/animais/{id}/foto", animalId)
                        .file(arquivoInvalido)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isBadRequest());

        byte[] jpegSimulado = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2, 3, 4};
        MockMultipartFile fotoValida = new MockMultipartFile(
                "arquivo", "thor.jpg", MediaType.IMAGE_JPEG_VALUE, jpegSimulado);

        mockMvc.perform(multipart("/api/animais/{id}/foto", animalId)
                        .file(fotoValida)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fotoUrl", containsString("/api/animais/" + animalId + "/foto?v=")));

        MvcResult fotoGet = mockMvc.perform(get("/api/animais/{id}/foto", animalId))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(header().string("Cache-Control", containsString("max-age=86400")))
                .andReturn();
        assertThat(fotoGet.getResponse().getContentAsByteArray()).isEqualTo(jpegSimulado);

        // 3. Ownership: Protetor B não pode editar nem inativar o animal do Protetor A
        mockMvc.perform(put("/api/animais/{id}", animalId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Hackeado",
                                  "especie": "Cachorro",
                                  "descricao": "Tentativa",
                                  "meta": 100
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/animais/{id}/status", animalId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INATIVO\"}"))
                .andExpect(status().isForbidden());

        // 4. Doador doa item físico e tenta repetir (409)
        mockMvc.perform(post("/api/animais/{id}/itens/doar", animalId)
                        .header("Authorization", "Bearer " + tokenDoador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemIds\": [" + primeiroItemId + "]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].status").value("DOADO"))
                .andExpect(jsonPath("$.itens[0].doadorNome").value("João Doador"));

        mockMvc.perform(post("/api/animais/{id}/itens/doar", animalId)
                        .header("Authorization", "Bearer " + tokenDoador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemIds\": [" + primeiroItemId + "]}"))
                .andExpect(status().isConflict());

        // 5. Protetor A edita animal (PUT) e o item já DOADO continua preservado
        mockMvc.perform(put("/api/animais/{id}", animalId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Thor Recuperado",
                                  "especie": "Cachorro",
                                  "genero": "Macho",
                                  "idade": "2 anos",
                                  "descricao": "Em recuperação pós-cirurgia.",
                                  "meta": 1600.00,
                                  "urgente": false,
                                  "necessidades": ["Ração especial"],
                                  "itens": [{"nome": "Coleira nova"}]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Thor Recuperado"))
                .andExpect(jsonPath("$.urgente").value(false))
                .andExpect(jsonPath("$.itens.length()").value(2));

        // 6. Atualizações do tratamento (publicar e remover)
        MvcResult attRes = mockMvc.perform(post("/api/animais/{id}/atualizacoes", animalId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"texto\": \"Cirurgia concluída com sucesso!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.atualizacoes.length()").value(1))
                .andExpect(jsonPath("$.atualizacoes[0].texto").value("Cirurgia concluída com sucesso!"))
                .andReturn();

        Long atualizacaoId = ((Number) JsonPath.read(
                attRes.getResponse().getContentAsString(), "$.atualizacoes[0].id")).longValue();

        mockMvc.perform(delete("/api/animais/{id}/atualizacoes/{attId}", animalId, atualizacaoId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.atualizacoes.length()").value(0));

        // 7. Doador comum pode apadrinhar e cancelar o próprio vínculo (sem exigir ROLE_ADM nem perfil PADRINHO)
        mockMvc.perform(post("/api/animais/{id}/padrinhos", animalId)
                        .header("Authorization", "Bearer " + tokenDoador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\": " + doadorId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.padrinhoIds[0]").value(doadorId));

        mockMvc.perform(delete("/api/animais/{id}/padrinhos/{uid}", animalId, doadorId)
                        .header("Authorization", "Bearer " + tokenDoador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.padrinhoIds.length()").value(0));

        // 8. Inativação permitida antes de atingir a meta + reativação
        mockMvc.perform(patch("/api/animais/{id}/status", animalId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INATIVO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INATIVO"));

        mockMvc.perform(patch("/api/animais/{id}/status", animalId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ATIVO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ATIVO"));
    }
}
