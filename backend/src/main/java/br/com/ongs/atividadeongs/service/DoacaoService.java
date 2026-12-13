package br.com.ongs.atividadeongs.service;

import br.com.ongs.atividadeongs.dto.DoacaoRequest;
import br.com.ongs.atividadeongs.dto.DoacaoResponse;
import br.com.ongs.atividadeongs.exception.CredenciaisInvalidasException;
import br.com.ongs.atividadeongs.exception.RecursoNaoEncontradoException;
import br.com.ongs.atividadeongs.exception.RegraNegocioException;
import br.com.ongs.atividadeongs.models.Animal;
import br.com.ongs.atividadeongs.models.Doacao;
import br.com.ongs.atividadeongs.models.PerfilUsuario;
import br.com.ongs.atividadeongs.models.StatusAnimal;
import br.com.ongs.atividadeongs.models.StatusDoacao;
import br.com.ongs.atividadeongs.models.Usuario;
import br.com.ongs.atividadeongs.repository.AnimalRepository;
import br.com.ongs.atividadeongs.repository.DoacaoRepository;
import br.com.ongs.atividadeongs.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
public class DoacaoService {

    private final DoacaoRepository doacaoRepository;
    private final AnimalRepository animalRepository;
    private final UsuarioRepository usuarioRepository;

    public DoacaoService(
            DoacaoRepository doacaoRepository,
            AnimalRepository animalRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.doacaoRepository = doacaoRepository;
        this.animalRepository = animalRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<DoacaoResponse> listar() {
        return doacaoRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DoacaoResponse> listarMinhas(String email) {
        Usuario doador = buscarUsuario(email);
        return doacaoRepository.findByDoadorIdOrderByDataDesc(doador.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public DoacaoResponse criar(DoacaoRequest dados, String email) {
        if (dados.animalId() == null) {
            throw new IllegalArgumentException("Informe o animal da doação.");
        }

        BigDecimal valor = dados.valor();

        if (valor == null || valor.signum() <= 0) {
            throw new IllegalArgumentException("O valor deve ser maior que zero.");
        }

        if (valor.stripTrailingZeros().scale() > 2
                || valor.compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new IllegalArgumentException("Informe um valor válido com até duas casas decimais.");
        }

        Animal animal = animalRepository.findById(dados.animalId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Animal não encontrado."));

        if (animal.getStatus() != StatusAnimal.ATIVO) {
            throw new RegraNegocioException("O animal está inativo.");
        }

        Usuario doador = buscarUsuario(email);

        Doacao doacao = new Doacao();
        doacao.setAnimal(animal);
        doacao.setDoador(doador);
        doacao.setPerfil(doador.getPerfil());
        doacao.setDoadorNome(doador.getNome());
        doacao.setValor(valor);
        doacao.setData(Instant.now());
        doacao.setStatus(StatusDoacao.DOADO);

        // Uma doação feita por padrinho também consolida o apadrinhamento.
        if (doador.getPerfil() == PerfilUsuario.PADRINHO) {
            doacao.setPadrinho(doador);

            boolean jaVinculado = animal.getPadrinhos().stream()
                    .anyMatch(p -> Objects.equals(p.getId(), doador.getId()));
            if (!jaVinculado) {
                animal.getPadrinhos().add(doador);
                animalRepository.save(animal);
            }
        }

        return toResponse(doacaoRepository.save(doacao));
    }

    private Usuario buscarUsuario(String email) {
        return usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new CredenciaisInvalidasException("Usuário não encontrado."));
    }

    private DoacaoResponse toResponse(Doacao doacao) {
        Long doadorId = doacao.getDoador() == null ? null : doacao.getDoador().getId();
        Long padrinhoId = doacao.getPadrinho() == null ? null : doacao.getPadrinho().getId();

        return new DoacaoResponse(
                doacao.getId(),
                doacao.getAnimal().getId(),
                doadorId,
                doacao.getPerfil(),
                padrinhoId,
                doacao.getDoadorNome(),
                doacao.getValor(),
                doacao.getData(),
                doacao.getStatus()
        );
    }
}
