package br.com.ongs.atividadeongs.service;

import br.com.ongs.atividadeongs.dto.AssinaturaRequest;
import br.com.ongs.atividadeongs.dto.AssinaturaResponse;
import br.com.ongs.atividadeongs.dto.DoacaoRequest;
import br.com.ongs.atividadeongs.dto.DoacaoResponse;
import br.com.ongs.atividadeongs.exception.CredenciaisInvalidasException;
import br.com.ongs.atividadeongs.exception.RecursoNaoEncontradoException;
import br.com.ongs.atividadeongs.models.Animal;
import br.com.ongs.atividadeongs.models.Assinatura;
import br.com.ongs.atividadeongs.models.Doacao;
import br.com.ongs.atividadeongs.models.FormaPagamento;
import br.com.ongs.atividadeongs.models.ModalidadeDoacao;
import br.com.ongs.atividadeongs.models.PerfilUsuario;
import br.com.ongs.atividadeongs.models.StatusAssinatura;
import br.com.ongs.atividadeongs.models.StatusDoacao;
import br.com.ongs.atividadeongs.models.Usuario;
import br.com.ongs.atividadeongs.payment.PaymentGateway;
import br.com.ongs.atividadeongs.repository.AnimalRepository;
import br.com.ongs.atividadeongs.repository.AssinaturaRepository;
import br.com.ongs.atividadeongs.repository.DoacaoRepository;
import br.com.ongs.atividadeongs.repository.UsuarioRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Service
public class AssinaturaService {

    private final AssinaturaRepository assinaturaRepository;
    private final AnimalRepository animalRepository;
    private final UsuarioRepository usuarioRepository;
    private final DoacaoRepository doacaoRepository;
    private final DoacaoService doacaoService;
    private final PaymentGateway paymentGateway;

    public AssinaturaService(
            AssinaturaRepository assinaturaRepository,
            AnimalRepository animalRepository,
            UsuarioRepository usuarioRepository,
            DoacaoRepository doacaoRepository,
            DoacaoService doacaoService,
            PaymentGateway paymentGateway
    ) {
        this.assinaturaRepository = assinaturaRepository;
        this.animalRepository = animalRepository;
        this.usuarioRepository = usuarioRepository;
        this.doacaoRepository = doacaoRepository;
        this.doacaoService = doacaoService;
        this.paymentGateway = paymentGateway;
    }

    @Transactional(readOnly = true)
    public List<AssinaturaResponse> listarMinhas(String email) {
        Usuario usuario = buscarUsuario(email);
        return assinaturaRepository.findByUsuarioIdOrderByIdDesc(usuario.getId())
                .stream()
                .map(AssinaturaResponse::from)
                .toList();
    }

    @Transactional
    public AssinaturaResponse criar(AssinaturaRequest dados, String email) {
        DoacaoResponse doacao = doacaoService.criar(
                new DoacaoRequest(dados.animalId(), dados.valor(), ModalidadeDoacao.PADRINHO, FormaPagamento.CARTAO, null),
                email
        );
        Assinatura assinatura = assinaturaRepository.findById(doacao.assinaturaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Assinatura não encontrada."));
        return AssinaturaResponse.from(assinatura);
    }

    @Transactional
    public AssinaturaResponse sincronizar(Long id, String email) {
        Usuario usuario = buscarUsuario(email);
        Assinatura assinatura = assinaturaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Assinatura não encontrada."));

        if (usuario.getPerfil() != PerfilUsuario.ADM
                && !Objects.equals(assinatura.getUsuario().getId(), usuario.getId())) {
            throw new AccessDeniedException("Você só pode sincronizar suas próprias assinaturas.");
        }

        if (assinatura.getStatus() == StatusAssinatura.PENDENTE) {
            doacaoRepository.findByAssinaturaIdOrderByDataDesc(assinatura.getId())
                    .stream()
                    .filter(d -> d.getStatus() == StatusDoacao.PENDENTE)
                    .findFirst()
                    .ifPresent(d -> doacaoService.sincronizar(d.getId(), email));
        }

        Assinatura atualizada = assinaturaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Assinatura não encontrada."));
        return AssinaturaResponse.from(atualizada);
    }

    @Transactional
    public AssinaturaResponse cancelar(Long id, String email) {
        Usuario usuario = buscarUsuario(email);
        Assinatura assinatura = assinaturaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Assinatura não encontrada."));

        if (usuario.getPerfil() != PerfilUsuario.ADM
                && !Objects.equals(assinatura.getUsuario().getId(), usuario.getId())) {
            throw new AccessDeniedException("Você só pode cancelar suas próprias assinaturas.");
        }

        if (assinatura.getStatus() != StatusAssinatura.CANCELADA) {
            if (assinatura.getGatewaySubscriptionId() != null) {
                paymentGateway.cancelarAssinatura(assinatura.getGatewaySubscriptionId());
            }
            assinatura.setStatus(StatusAssinatura.CANCELADA);
            assinatura.setCanceladoEm(Instant.now());
            assinaturaRepository.save(assinatura);
        }

        Animal animal = assinatura.getAnimal();
        boolean temOutraAtiva = assinaturaRepository.existsByUsuarioIdAndAnimalIdAndStatus(
                assinatura.getUsuario().getId(), animal.getId(), StatusAssinatura.ATIVA);
        if (!temOutraAtiva) {
            boolean removido = animal.getPadrinhos()
                    .removeIf(p -> Objects.equals(p.getId(), assinatura.getUsuario().getId()));
            if (removido) {
                animalRepository.save(animal);
            }
        }

        return AssinaturaResponse.from(assinatura);
    }

    private Usuario buscarUsuario(String email) {
        return usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new CredenciaisInvalidasException("Usuário não encontrado."));
    }
}
