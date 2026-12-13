package br.com.ongs.atividadeongs.config;

import br.com.ongs.atividadeongs.models.Animal;
import br.com.ongs.atividadeongs.models.Ong;
import br.com.ongs.atividadeongs.models.PerfilUsuario;
import br.com.ongs.atividadeongs.models.TipoChavePix;
import br.com.ongs.atividadeongs.models.Usuario;
import br.com.ongs.atividadeongs.repository.AnimalRepository;
import br.com.ongs.atividadeongs.repository.OngRepository;
import br.com.ongs.atividadeongs.repository.UsuarioRepository;
import br.com.ongs.atividadeongs.service.AnimalService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

/**
 * Garante o mínimo necessário para o MVP funcionar em um banco vazio:
 * um administrador, uma ONG padrão vinculada a ele e um padrinho de demonstração.
 */
@Component
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final OngRepository ongRepository;
    private final AnimalRepository animalRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminSenha;
    private final String padrinhoEmail;
    private final String padrinhoSenha;

    public DataInitializer(
            OngRepository ongRepository,
            AnimalRepository animalRepository,
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.seed.admin.email}") String adminEmail,
            @Value("${app.seed.admin.senha}") String adminSenha,
            @Value("${app.seed.padrinho.email}") String padrinhoEmail,
            @Value("${app.seed.padrinho.senha}") String padrinhoSenha
    ) {
        this.ongRepository = ongRepository;
        this.animalRepository = animalRepository;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = normalizarEmail(adminEmail);
        this.adminSenha = adminSenha;
        this.padrinhoEmail = normalizarEmail(padrinhoEmail);
        this.padrinhoSenha = padrinhoSenha;
    }

    private static final String HISTORIA_ONG_PADRAO =
            "A Patas Felizes nasceu em 2019 a partir da união de voluntários apaixonados pelo bem-estar animal. "
                    + "Começamos resgatando cães e gatos em situação de vulnerabilidade nas ruas da cidade, oferecendo "
                    + "atendimento veterinário, castração, recuperação emocional e lares seguros.\n\n"
                    + "Hoje mantemos abrigos temporários e parcerias com clínicas locais graças à transparência de "
                    + "cada campanha e ao apoio contínuo de doadores e padrinhos.";

    @Override
    @Transactional
    public void run(String... args) {
        Usuario admin = criarAdminPadraoSeNecessario();
        Ong ongPadrao = criarOuVincularOngPadrao(admin);
        vincularAnimaisSemOng(ongPadrao);
        normalizarEspeciesExistentes();
        criarPadrinhoPadraoSeNecessario();
    }

    private Usuario criarAdminPadraoSeNecessario() {
        Optional<Usuario> existente = usuarioRepository.findByEmailIgnoreCase(adminEmail);
        if (existente.isPresent()) {
            return existente.get();
        }

        Usuario admin = new Usuario();
        admin.setNome("Administrador");
        admin.setEmail(adminEmail);
        admin.setSenhaHash(passwordEncoder.encode(adminSenha));
        admin.setPerfil(PerfilUsuario.ADM);
        admin.setAtivo(Boolean.TRUE);
        Usuario salvo = usuarioRepository.save(admin);

        log.info("Administrador padrão criado: {}", adminEmail);
        return salvo;
    }

    private Ong criarOuVincularOngPadrao(Usuario admin) {
        Optional<Ong> existente = ongRepository.findFirstByOrderByIdAsc();
        if (existente.isPresent()) {
            Ong ong = existente.get();
            boolean alterada = false;
            if (ong.getResponsavel() == null && admin != null
                    && ongRepository.findByResponsavelId(admin.getId()).isEmpty()) {
                ong.setResponsavel(admin);
                alterada = true;
                log.info("ONG padrão vinculada ao administrador: {}", adminEmail);
            }
            if (ong.getHistoria() == null || ong.getHistoria().isBlank()) {
                ong.setHistoria(HISTORIA_ONG_PADRAO);
                alterada = true;
            }
            if (alterada) {
                ong = ongRepository.save(ong);
            }
            return ong;
        }

        Ong ong = new Ong();
        ong.setResponsavel(admin);
        ong.setNome("Patas Felizes");
        ong.setDescricao("ONG dedicada ao resgate, tratamento e adoção de animais abandonados.");
        ong.setHistoria(HISTORIA_ONG_PADRAO);
        ong.setChavePix("contato@patasfelizes.org.br");
        ong.setTipoChavePix(TipoChavePix.EMAIL);
        ong.setTelefone("(11) 99999-0000");
        ong.setEndereco("Rua dos Bichinhos, 120 - São Paulo/SP");
        ong.setRua("Rua dos Bichinhos");
        ong.setNumero("120");
        ong.setCidade("São Paulo");
        ong.setUf("SP");
        Ong salva = ongRepository.save(ong);

        log.info("ONG padrão criada para o MVP.");
        return salva;
    }

    private void vincularAnimaisSemOng(Ong ongPadrao) {
        if (ongPadrao == null) {
            return;
        }
        var orfaos = animalRepository.findByOngIsNull();
        if (orfaos.isEmpty()) {
            return;
        }
        for (Animal animal : orfaos) {
            animal.setOng(ongPadrao);
        }
        animalRepository.saveAll(orfaos);
        log.info("{} animal(is) legado(s) vinculado(s) à ONG padrão.", orfaos.size());
    }

    private void normalizarEspeciesExistentes() {
        var todos = animalRepository.findAll();
        var alterados = new java.util.ArrayList<Animal>();
        for (Animal animal : todos) {
            String normalizada = AnimalService.normalizarEspecie(animal.getEspecie());
            if (normalizada != null && !normalizada.equals(animal.getEspecie())) {
                animal.setEspecie(normalizada);
                alterados.add(animal);
            }
        }
        if (!alterados.isEmpty()) {
            animalRepository.saveAll(alterados);
            log.info("{} animal(is) com espécie normalizada.", alterados.size());
        }
    }

    private void criarPadrinhoPadraoSeNecessario() {
        Optional<Usuario> existente = usuarioRepository.findByEmailIgnoreCase(padrinhoEmail);

        if (existente.isPresent()) {
            Usuario padrinho = existente.get();

            if (padrinho.getPerfil() != PerfilUsuario.PADRINHO) {
                log.warn("Seed do padrinho ignorado: e-mail {} já pertence ao perfil {}.",
                        padrinhoEmail, padrinho.getPerfil());
                return;
            }

            boolean alterado = false;
            if (padrinho.getSenhaHash() == null || padrinho.getSenhaHash().isBlank()) {
                padrinho.setSenhaHash(passwordEncoder.encode(padrinhoSenha));
                alterado = true;
            }
            if (padrinho.getAtivo() == null) {
                padrinho.setAtivo(Boolean.TRUE);
                alterado = true;
            }
            if (alterado) {
                usuarioRepository.save(padrinho);
                log.info("Senha do padrinho padrão definida: {}", padrinhoEmail);
            }
            return;
        }

        if (!usuarioRepository.findByPerfil(PerfilUsuario.PADRINHO).isEmpty()) {
            return;
        }

        Usuario padrinho = new Usuario();
        padrinho.setNome("Carlos Andrade");
        padrinho.setEmail(padrinhoEmail);
        padrinho.setSenhaHash(passwordEncoder.encode(padrinhoSenha));
        padrinho.setPerfil(PerfilUsuario.PADRINHO);
        padrinho.setAtivo(Boolean.TRUE);
        usuarioRepository.save(padrinho);

        log.info("Padrinho padrão criado: {}", padrinhoEmail);
    }

    private String normalizarEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
