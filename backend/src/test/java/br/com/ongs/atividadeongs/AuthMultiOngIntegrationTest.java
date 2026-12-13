package br.com.ongs.atividadeongs;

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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class AuthMultiOngIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private OngRepository ongRepository;

    private MockMvc mockMvc;
    private final List<String> emailsCriados = new ArrayList<>();

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @AfterEach
    void limparRegistrosDeTeste() {
        for (String email : emailsCriados) {
            usuarioRepository.findByEmailIgnoreCase(email).ifPresent(usuario -> {
                ongRepository.findByResponsavelId(usuario.getId()).ifPresent(ongRepository::delete);
                usuarioRepository.delete(usuario);
            });
        }
        emailsCriados.clear();
    }

    private String novoEmail(String prefixo) {
        String email = prefixo + "-" + UUID.randomUUID() + "@teste.ongs.local";
        emailsCriados.add(email);
        return email;
    }

    @Test
    void deveRegistrarDoadorValidarMeEAtualizarContaESenha() throws Exception {
        String email = novoEmail("doador");
        String payload = """
                {
                  "nome": "Maria Doadora",
                  "email": "%s",
                  "senha": "senhaSegura123",
                  "telefone": "(11) 98888-1111",
                  "perfil": "DOADOR",
                  "documento": "123.456.789-00",
                  "endereco": {
                    "cep": "01001-000",
                    "rua": "Praça da Sé",
                    "numero": "10",
                    "cidade": "São Paulo",
                    "uf": "sp"
                  }
                }
                """.formatted(email);

        MvcResult regResult = mockMvc.perform(post("/api/auth/registrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.usuario.perfil").value("USUARIO"))
                .andExpect(jsonPath("$.usuario.documento").value("123.456.789-00"))
                .andExpect(jsonPath("$.usuario.endereco.uf").value("SP"))
                .andReturn();

        String tokenOriginal = JsonPath.read(regResult.getResponse().getContentAsString(), "$.accessToken");

        // Doador não pode acessar gestão de ONG nem listar todos usuários
        mockMvc.perform(get("/api/ong/minha")
                        .header("Authorization", "Bearer " + tokenOriginal))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/usuarios/todos")
                        .header("Authorization", "Bearer " + tokenOriginal))
                .andExpect(status().isForbidden());

        // Atualizar dados da própria conta
        mockMvc.perform(patch("/api/usuarios/me")
                        .header("Authorization", "Bearer " + tokenOriginal)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Maria Atualizada",
                                  "telefone": "(11) 97777-2222",
                                  "documento": "987.654.321-00",
                                  "endereco": {
                                    "cep": "01310-100",
                                    "rua": "Av Paulista",
                                    "numero": "1000",
                                    "cidade": "São Paulo",
                                    "uf": "SP"
                                  }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Maria Atualizada"))
                .andExpect(jsonPath("$.documento").value("987.654.321-00"))
                .andExpect(jsonPath("$.endereco.rua").value("Av Paulista"));

        // Alterar senha devolve novo JWT e revoga o antigo
        MvcResult senhaResult = mockMvc.perform(put("/api/usuarios/me/senha")
                        .header("Authorization", "Bearer " + tokenOriginal)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "senhaAtual": "senhaSegura123",
                                  "novaSenha": "novaSenhaSegura456"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        String novoToken = JsonPath.read(senhaResult.getResponse().getContentAsString(), "$.accessToken");
        assertThat(novoToken).isNotEqualTo(tokenOriginal);

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + tokenOriginal))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + novoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Maria Atualizada"));

        // Logout revoga também o novo token
        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + novoToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + novoToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRegistrarProtetorCriarOngPropriaEValidarEscopo() throws Exception {
        String emailA = novoEmail("protetor-a");
        String emailB = novoEmail("protetor-b");

        MvcResult resA = mockMvc.perform(post("/api/auth/registrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Abrigo Esperança",
                                  "email": "%s",
                                  "senha": "senhaProtetor123",
                                  "telefone": "(11) 91111-1111",
                                  "perfil": "PROTETOR",
                                  "documento": "12.345.678/0001-99",
                                  "endereco": {
                                    "cep": "01001-000",
                                    "rua": "Rua A",
                                    "numero": "50",
                                    "cidade": "São Paulo",
                                    "uf": "SP"
                                  },
                                  "tipoChavePix": "CNPJ",
                                  "chavePix": "12.345.678/0001-99"
                                }
                                """.formatted(emailA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario.perfil").value("PROTETOR"))
                .andExpect(jsonPath("$.usuario.ongId").isNumber())
                .andReturn();

        String tokenA = JsonPath.read(resA.getResponse().getContentAsString(), "$.accessToken");

        MvcResult resB = mockMvc.perform(post("/api/auth/registrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Resgate Feliz",
                                  "email": "%s",
                                  "senha": "senhaProtetor123",
                                  "perfil": "PROTETOR",
                                  "tipoChavePix": "E-mail",
                                  "chavePix": "pix@resgatefeliz.org"
                                }
                                """.formatted(emailB)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario.perfil").value("PROTETOR"))
                .andReturn();

        String tokenB = JsonPath.read(resB.getResponse().getContentAsString(), "$.accessToken");

        // Protetor não tem permissão de super-admin (/api/usuarios/todos)
        mockMvc.perform(get("/api/usuarios/todos")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isForbidden());

        // Cada protetor vê e edita apenas a própria ONG
        mockMvc.perform(get("/api/ong/minha")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Abrigo Esperança"))
                .andExpect(jsonPath("$.tipoChavePix").value("CPF/CNPJ"))
                .andExpect(jsonPath("$.enderecoDetalhes.rua").value("Rua A"));

        mockMvc.perform(put("/api/ong")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Abrigo Esperança Atualizado",
                                  "descricao": "Cuidando de cães e gatos"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Abrigo Esperança Atualizado"));

        // Protetor B continua com a própria ONG intacta
        mockMvc.perform(get("/api/ong/minha")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Resgate Feliz"));

        // Estouro de tamanho em PUT /api/ong retorna 400 (não 409)
        String nomeGigante = "A".repeat(130);
        mockMvc.perform(put("/api/ong")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"" + nomeGigante + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nome").exists());
    }

    @Test
    void deveBloquearCadastroComoAdmEAcionarRateLimitNoLogin() throws Exception {
        String email = novoEmail("rate-limit");

        mockMvc.perform(post("/api/auth/registrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Tentativa ADM",
                                  "email": "%s",
                                  "senha": "senhaSegura123",
                                  "perfil": "ADM"
                                }
                                """.formatted(email)))
                .andExpect(status().isBadRequest());

        String loginInvalido = """
                {
                  "email": "%s",
                  "senha": "errada123"
                }
                """.formatted(email);

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginInvalido))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginInvalido))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
    }
}
