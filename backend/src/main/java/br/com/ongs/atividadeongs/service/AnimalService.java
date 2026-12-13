package br.com.ongs.atividadeongs.service;

import br.com.ongs.atividadeongs.dto.AnimalRequest;
import br.com.ongs.atividadeongs.dto.AnimalResponse;
import br.com.ongs.atividadeongs.dto.AtualizacaoAnimalResponse;
import br.com.ongs.atividadeongs.dto.ItemAnimalRequest;
import br.com.ongs.atividadeongs.dto.ItemAnimalResponse;
import br.com.ongs.atividadeongs.exception.CredenciaisInvalidasException;
import br.com.ongs.atividadeongs.exception.RecursoNaoEncontradoException;
import br.com.ongs.atividadeongs.exception.RegraNegocioException;
import br.com.ongs.atividadeongs.models.Animal;
import br.com.ongs.atividadeongs.models.AnimalFoto;
import br.com.ongs.atividadeongs.models.AtualizacaoAnimal;
import br.com.ongs.atividadeongs.models.ItemAnimal;
import br.com.ongs.atividadeongs.models.Ong;
import br.com.ongs.atividadeongs.models.PerfilUsuario;
import br.com.ongs.atividadeongs.models.StatusAnimal;
import br.com.ongs.atividadeongs.models.StatusDoacao;
import br.com.ongs.atividadeongs.models.StatusItem;
import br.com.ongs.atividadeongs.models.Usuario;
import br.com.ongs.atividadeongs.repository.AnimalFotoRepository;
import br.com.ongs.atividadeongs.repository.AnimalRepository;
import br.com.ongs.atividadeongs.repository.DoacaoRepository;
import br.com.ongs.atividadeongs.repository.OngRepository;
import br.com.ongs.atividadeongs.repository.UsuarioRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class AnimalService {

    private static final int TAMANHO_MAXIMO_NOME = 60;
    private static final int TAMANHO_MAXIMO_ESPECIE = 40;
    private static final int TAMANHO_MAXIMO_GENERO = 30;
    private static final int TAMANHO_MAXIMO_IDADE = 30;
    private static final int TAMANHO_MAXIMO_NECESSIDADE = 120;
    private static final int TAMANHO_MAXIMO_ITEM = 80;
    private static final int TAMANHO_MAXIMO_ATUALIZACAO = 2000;
    private static final long TAMANHO_MAXIMO_FOTO_BYTES = 2L * 1024 * 1024;
    private static final Set<String> TIPOS_FOTO_PERMITIDOS = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp"
    );

    private final AnimalRepository animalRepository;
    private final AnimalFotoRepository animalFotoRepository;
    private final DoacaoRepository doacaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final OngRepository ongRepository;

    public AnimalService(AnimalRepository animalRepository,
                         AnimalFotoRepository animalFotoRepository,
                         DoacaoRepository doacaoRepository,
                         UsuarioRepository usuarioRepository,
                         OngRepository ongRepository) {
        this.animalRepository = animalRepository;
        this.animalFotoRepository = animalFotoRepository;
        this.doacaoRepository = doacaoRepository;
        this.usuarioRepository = usuarioRepository;
        this.ongRepository = ongRepository;
    }

    @Transactional(readOnly = true)
    public List<AnimalResponse> listar() {
        return animalRepository.findAllByOrderByIdDesc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AnimalResponse> listarMeus(String email) {
        Usuario usuario = buscarUsuarioPorEmail(email);
        if (usuario.getPerfil() == PerfilUsuario.ADM) {
            return animalRepository.findAllByOrderByIdDesc().stream().map(this::toResponse).toList();
        }
        Ong ong = ongRepository.findByResponsavelId(usuario.getId()).orElse(null);
        if (ong == null) {
            return List.of();
        }
        return animalRepository.findByOngIdOrderByIdDesc(ong.getId()).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AnimalResponse buscar(Long id) {
        return toResponse(buscarEntidade(id));
    }

    @Transactional
    public AnimalResponse criar(AnimalRequest req, String email) {
        Usuario usuario = buscarUsuarioPorEmail(email);
        Ong ong = resolverOngDoUsuario(usuario);

        Animal animal = new Animal();
        animal.setOng(ong);
        aplicarDadosComuns(animal, req, true);
        animal.setPublicadoEm(Instant.now());

        if (req.status() != null) {
            animal.setStatus(req.status());
        }

        Animal salvo = animalRepository.save(animal);
        sincronizarItens(salvo, req.itens());
        return toResponse(animalRepository.save(salvo));
    }

    @Transactional
    public AnimalResponse atualizar(Long id, AnimalRequest req, String email) {
        Usuario usuario = buscarUsuarioPorEmail(email);
        Animal animal = buscarEntidade(id);
        verificarPermissaoGestao(animal, usuario);

        aplicarDadosComuns(animal, req, false);
        if (req.status() != null) {
            animal.setStatus(req.status());
        }
        if (req.itens() != null) {
            sincronizarItens(animal, req.itens());
        }

        return toResponse(animalRepository.save(animal));
    }

    @Transactional
    public AnimalResponse atualizarStatus(Long id, StatusAnimal novoStatus, String email) {
        if (novoStatus == null) {
            throw new IllegalArgumentException("O status é obrigatório.");
        }
        Usuario usuario = buscarUsuarioPorEmail(email);
        Animal animal = buscarEntidade(id);
        verificarPermissaoGestao(animal, usuario);

        animal.setStatus(novoStatus);
        return toResponse(animalRepository.save(animal));
    }

    @Transactional
    public AnimalResponse salvarFoto(Long id, MultipartFile arquivo, String email) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new IllegalArgumentException("Envie um arquivo de imagem.");
        }
        if (arquivo.getSize() > TAMANHO_MAXIMO_FOTO_BYTES) {
            throw new IllegalArgumentException("A foto deve ter no máximo 2 MB.");
        }

        String contentType = arquivo.getContentType() == null ? "" : arquivo.getContentType().trim().toLowerCase();
        if (!TIPOS_FOTO_PERMITIDOS.contains(contentType)) {
            throw new IllegalArgumentException("Formato de imagem inválido. Use JPEG, PNG ou WebP.");
        }
        if ("image/jpg".equals(contentType)) {
            contentType = "image/jpeg";
        }

        Usuario usuario = buscarUsuarioPorEmail(email);
        Animal animal = buscarEntidade(id);
        verificarPermissaoGestao(animal, usuario);

        byte[] bytes;
        try {
            bytes = arquivo.getBytes();
        } catch (IOException e) {
            throw new IllegalArgumentException("Não foi possível ler o arquivo da foto.");
        }

        Instant agora = Instant.now();
        AnimalFoto foto = animalFotoRepository.findById(animal.getId()).orElseGet(() -> {
            AnimalFoto nova = new AnimalFoto();
            nova.setAnimal(animal);
            return nova;
        });
        foto.setDados(bytes);
        foto.setContentType(contentType);
        foto.setAtualizadoEm(agora);
        animalFotoRepository.save(foto);

        animal.setFotoAtualizadaEm(agora);
        return toResponse(animalRepository.save(animal));
    }

    @Transactional(readOnly = true)
    public AnimalFoto buscarFoto(Long id) {
        return animalFotoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Foto não encontrada."));
    }

    @Transactional
    public AnimalResponse removerFoto(Long id, String email) {
        Usuario usuario = buscarUsuarioPorEmail(email);
        Animal animal = buscarEntidade(id);
        verificarPermissaoGestao(animal, usuario);

        animalFotoRepository.findById(animal.getId()).ifPresent(animalFotoRepository::delete);
        animal.setFotoAtualizadaEm(null);
        return toResponse(animalRepository.save(animal));
    }

    @Transactional
    public AnimalResponse doarItens(Long id, List<Long> itemIds, String email) {
        if (itemIds == null || itemIds.isEmpty()) {
            throw new IllegalArgumentException("Selecione pelo menos um item.");
        }

        Animal animal = buscarEntidade(id);
        if (animal.getStatus() != StatusAnimal.ATIVO) {
            throw new RegraNegocioException("Não é possível doar itens para um animal inativo.");
        }

        Usuario doador = buscarUsuarioPorEmail(email);
        Set<Long> idsUnicos = new LinkedHashSet<>(itemIds);
        Map<Long, ItemAnimal> mapaItens = new HashMap<>();
        for (ItemAnimal item : animal.getItens()) {
            mapaItens.put(item.getId(), item);
        }

        List<ItemAnimal> selecionados = new ArrayList<>();
        for (Long itemId : idsUnicos) {
            ItemAnimal item = mapaItens.get(itemId);
            if (item == null) {
                throw new RecursoNaoEncontradoException("Item não encontrado para este animal.");
            }
            if (item.getStatus() == StatusItem.DOADO) {
                throw new RegraNegocioException("O item '" + item.getNome() + "' já foi doado.");
            }
            selecionados.add(item);
        }

        Instant agora = Instant.now();
        for (ItemAnimal item : selecionados) {
            item.setStatus(StatusItem.DOADO);
            item.setDoador(doador);
            item.setDoadoEm(agora);
        }

        return toResponse(animalRepository.save(animal));
    }

    @Transactional
    public AnimalResponse adicionarAtualizacao(Long id, String texto, String email) {
        String conteudo = textoObrigatorio(texto, "texto", TAMANHO_MAXIMO_ATUALIZACAO);
        Usuario usuario = buscarUsuarioPorEmail(email);
        Animal animal = buscarEntidade(id);
        verificarPermissaoGestao(animal, usuario);

        AtualizacaoAnimal atualizacao = new AtualizacaoAnimal();
        atualizacao.setAnimal(animal);
        atualizacao.setTexto(conteudo);
        atualizacao.setData(Instant.now());
        animal.getAtualizacoes().add(0, atualizacao);

        return toResponse(animalRepository.save(animal));
    }

    @Transactional
    public AnimalResponse removerAtualizacao(Long id, Long atualizacaoId, String email) {
        Usuario usuario = buscarUsuarioPorEmail(email);
        Animal animal = buscarEntidade(id);
        verificarPermissaoGestao(animal, usuario);

        boolean removida = animal.getAtualizacoes()
                .removeIf(item -> Objects.equals(item.getId(), atualizacaoId));
        if (!removida) {
            throw new RecursoNaoEncontradoException("Atualização não encontrada.");
        }

        return toResponse(animalRepository.save(animal));
    }

    /**
     * Cria o vínculo de apadrinhamento. Qualquer usuário autenticado pode apadrinhar
     * em seu próprio nome (ou um ADM pode vincular outro usuário). Operação idempotente.
     */
    @Transactional
    public AnimalResponse adicionarPadrinho(Long animalId, Long usuarioId, String emailAutenticado) {
        Usuario autenticado = buscarUsuarioPorEmail(emailAutenticado);
        Long alvoId = usuarioId == null ? autenticado.getId() : usuarioId;

        if (autenticado.getPerfil() != PerfilUsuario.ADM && !Objects.equals(autenticado.getId(), alvoId)) {
            throw new AccessDeniedException("Você só pode gerenciar seus próprios apadrinhamentos.");
        }

        Animal animal = buscarEntidade(animalId);
        if (animal.getStatus() != StatusAnimal.ATIVO) {
            throw new RegraNegocioException("Não é possível apadrinhar um animal inativo.");
        }

        Usuario padrinho = Objects.equals(autenticado.getId(), alvoId)
                ? autenticado
                : usuarioRepository.findById(alvoId)
                        .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));

        boolean jaVinculado = animal.getPadrinhos().stream()
                .anyMatch(p -> Objects.equals(p.getId(), padrinho.getId()));

        if (!jaVinculado) {
            animal.getPadrinhos().add(padrinho);
            animalRepository.save(animal);
        }

        return toResponse(animal);
    }

    /**
     * Remove o vínculo de apadrinhamento. O próprio usuário autenticado ou um ADM pode remover.
     */
    @Transactional
    public AnimalResponse removerPadrinho(Long animalId, Long usuarioId, String emailAutenticado) {
        Usuario autenticado = buscarUsuarioPorEmail(emailAutenticado);
        if (autenticado.getPerfil() != PerfilUsuario.ADM && !Objects.equals(autenticado.getId(), usuarioId)) {
            throw new AccessDeniedException("Você só pode cancelar seus próprios apadrinhamentos.");
        }

        Animal animal = buscarEntidade(animalId);
        boolean removido = animal.getPadrinhos()
                .removeIf(p -> Objects.equals(p.getId(), usuarioId));

        if (removido) {
            animalRepository.save(animal);
        }

        return toResponse(animal);
    }

    private void aplicarDadosComuns(Animal animal, AnimalRequest req, boolean criacao) {
        String nome = textoObrigatorio(req.nome(), "nome", TAMANHO_MAXIMO_NOME);
        String especie = normalizarEspecie(textoObrigatorio(req.especie(), "espécie", TAMANHO_MAXIMO_ESPECIE));
        String descricao = textoObrigatorio(req.descricao(), "descrição", null);

        if (req.meta() == null || req.meta().signum() <= 0) {
            throw new IllegalArgumentException("A meta deve ser maior que zero.");
        }
        if (req.mensalidadeSugerida() != null && req.mensalidadeSugerida().signum() < 0) {
            throw new IllegalArgumentException("A mensalidade sugerida não pode ser negativa.");
        }

        String genero = textoOpcional(req.genero(), "gênero", TAMANHO_MAXIMO_GENERO);
        String idade = textoOpcional(req.idade(), "idade", TAMANHO_MAXIMO_IDADE);

        animal.setNome(nome);
        animal.setEspecie(especie);
        animal.setGenero(genero);
        animal.setIdade(idade);
        animal.setDescricao(descricao);
        animal.setMeta(req.meta());
        if (req.mensalidadeSugerida() != null || criacao) {
            animal.setMensalidadeSugerida(req.mensalidadeSugerida());
        }
        if (req.urgente() != null || criacao) {
            animal.setUrgente(Boolean.TRUE.equals(req.urgente()));
        }
        if (req.necessidades() != null || criacao) {
            animal.setNecessidades(validarNecessidades(req.necessidades()));
        }
    }

    private void sincronizarItens(Animal animal, List<ItemAnimalRequest> recebidos) {
        if (recebidos == null) {
            return;
        }

        Map<Long, ItemAnimal> existentesPorId = new HashMap<>();
        for (ItemAnimal existente : animal.getItens()) {
            if (existente.getId() != null) {
                existentesPorId.put(existente.getId(), existente);
            }
        }

        List<ItemAnimal> atualizados = new ArrayList<>();
        Set<Long> mantidos = new LinkedHashSet<>();

        for (ItemAnimalRequest req : recebidos) {
            if (req == null) {
                continue;
            }
            String nomeItem = req.nome() == null ? "" : req.nome().trim();
            if (nomeItem.isEmpty()) {
                continue;
            }
            if (nomeItem.length() > TAMANHO_MAXIMO_ITEM) {
                throw new IllegalArgumentException(
                        "Cada item deve ter até " + TAMANHO_MAXIMO_ITEM + " caracteres.");
            }

            ItemAnimal existente = req.id() == null ? null : existentesPorId.get(req.id());
            if (existente != null) {
                existente.setNome(nomeItem);
                atualizados.add(existente);
                mantidos.add(existente.getId());
            } else {
                ItemAnimal novo = new ItemAnimal();
                novo.setAnimal(animal);
                novo.setNome(nomeItem);
                novo.setStatus(StatusItem.DISPONIVEL);
                atualizados.add(novo);
            }
        }

        // Preserva itens já doados para manter o histórico mesmo que o formulário os omita.
        for (ItemAnimal existente : animal.getItens()) {
            if (existente.getStatus() == StatusItem.DOADO
                    && existente.getId() != null
                    && !mantidos.contains(existente.getId())) {
                atualizados.add(existente);
            }
        }

        animal.getItens().clear();
        animal.getItens().addAll(atualizados);
    }

    private void verificarPermissaoGestao(Animal animal, Usuario usuario) {
        if (usuario.getPerfil() == PerfilUsuario.ADM) {
            return;
        }
        Ong ongAnimal = animal.getOng();
        if (ongAnimal != null && ongAnimal.getResponsavel() != null
                && Objects.equals(ongAnimal.getResponsavel().getId(), usuario.getId())) {
            return;
        }
        throw new AccessDeniedException("Você não tem permissão para alterar este animal.");
    }

    private Ong resolverOngDoUsuario(Usuario usuario) {
        return ongRepository.findByResponsavelId(usuario.getId())
                .or(() -> usuario.getPerfil() == PerfilUsuario.ADM
                        ? ongRepository.findFirstByOrderByIdAsc()
                        : java.util.Optional.empty())
                .orElseThrow(() -> new RegraNegocioException(
                        "Cadastre os dados da sua ONG antes de publicar animais."));
    }

    private Usuario buscarUsuarioPorEmail(String email) {
        return usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new CredenciaisInvalidasException("Usuário não encontrado."));
    }

    private Animal buscarEntidade(Long id) {
        return animalRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Animal não encontrado."));
    }

    private BigDecimal arrecadado(Animal a) {
        return doacaoRepository.somarValorPorAnimal(a.getId(), StatusDoacao.DOADO);
    }

    public static String normalizarEspecie(String bruto) {
        if (bruto == null) {
            return null;
        }
        String limpo = bruto.trim().replaceAll("\\s+", " ");
        if (limpo.isEmpty()) {
            return limpo;
        }
        String chave = Normalizer.normalize(limpo, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);

        return switch (chave) {
            case "cachorro", "cachorros", "cao", "caes" -> "Cachorro";
            case "gato", "gatos" -> "Gato";
            case "coelho", "coelhos" -> "Coelho";
            case "cavalo", "cavalos" -> "Cavalo";
            case "ave", "aves", "passaro", "passaros" -> "Ave";
            default -> limpo.substring(0, 1).toUpperCase(Locale.ROOT) + limpo.substring(1);
        };
    }

    private String textoObrigatorio(String valor, String campo, Integer tamanhoMaximo) {
        String texto = valor == null ? "" : valor.trim();
        if (texto.isEmpty()) {
            throw new IllegalArgumentException("O campo '" + campo + "' é obrigatório.");
        }
        if (tamanhoMaximo != null && texto.length() > tamanhoMaximo) {
            throw new IllegalArgumentException(
                    "O campo '" + campo + "' deve ter até " + tamanhoMaximo + " caracteres.");
        }
        return texto;
    }

    private String textoOpcional(String valor, String campo, int tamanhoMaximo) {
        if (valor == null) {
            return null;
        }
        String texto = valor.trim();
        if (texto.isEmpty()) {
            return null;
        }
        if (texto.length() > tamanhoMaximo) {
            throw new IllegalArgumentException(
                    "O campo '" + campo + "' deve ter até " + tamanhoMaximo + " caracteres.");
        }
        return texto;
    }

    private List<String> validarNecessidades(List<String> necessidades) {
        List<String> normalizadas = new ArrayList<>();

        if (necessidades == null) {
            return normalizadas;
        }

        for (String necessidade : necessidades) {
            String texto = necessidade == null ? "" : necessidade.trim();
            if (texto.isEmpty()) {
                continue;
            }
            if (texto.length() > TAMANHO_MAXIMO_NECESSIDADE) {
                throw new IllegalArgumentException(
                        "Cada necessidade deve ter até " + TAMANHO_MAXIMO_NECESSIDADE + " caracteres.");
            }
            normalizadas.add(texto);
        }

        return normalizadas;
    }

    private AnimalResponse toResponse(Animal a) {
        BigDecimal arrecadado = arrecadado(a);
        BigDecimal meta = a.getMeta();
        boolean temMeta = meta != null && meta.signum() > 0;
        boolean atingida = temMeta && arrecadado.compareTo(meta) >= 0;
        int percentual = temMeta
                ? arrecadado.multiply(BigDecimal.valueOf(100))
                .divide(meta, 0, RoundingMode.HALF_UP)
                .min(BigDecimal.valueOf(100)).intValue()
                : 0;

        List<Long> padrinhoIds = a.getPadrinhos().stream().map(Usuario::getId).toList();
        List<ItemAnimalResponse> itens = a.getItens().stream().map(ItemAnimalResponse::from).toList();
        List<AtualizacaoAnimalResponse> atualizacoes = a.getAtualizacoes().stream()
                .map(AtualizacaoAnimalResponse::from)
                .toList();

        String fotoUrl = a.getFotoAtualizadaEm() == null
                ? null
                : "/api/animais/" + a.getId() + "/foto?v=" + a.getFotoAtualizadaEm().toEpochMilli();

        Ong ong = a.getOng();

        return new AnimalResponse(
                a.getId(),
                a.getNome(),
                a.getEspecie(),
                a.getGenero(),
                a.getIdade(),
                a.getDescricao(),
                a.ehUrgente(),
                fotoUrl,
                a.getPublicadoEm(),
                a.getStatus(),
                meta,
                new ArrayList<>(a.getNecessidades()),
                itens,
                atualizacoes,
                padrinhoIds,
                a.getMensalidadeSugerida(),
                arrecadado,
                percentual,
                atingida,
                ong == null ? null : ong.getId(),
                ong == null ? null : ong.getNome(),
                ong == null ? null : ong.getChavePix(),
                ong == null ? null : ong.getTipoChavePix(),
                ong == null ? null : ong.getTelefone(),
                ong == null ? null : ong.getEndereco()
        );
    }
}
