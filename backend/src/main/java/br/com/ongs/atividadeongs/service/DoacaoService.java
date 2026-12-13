package br.com.ongs.atividadeongs.service;

import br.com.ongs.atividadeongs.dto.AsaasWebhookPayload;
import br.com.ongs.atividadeongs.dto.DoacaoRequest;
import br.com.ongs.atividadeongs.dto.DoacaoResponse;
import br.com.ongs.atividadeongs.exception.CredenciaisInvalidasException;
import br.com.ongs.atividadeongs.exception.RecursoNaoEncontradoException;
import br.com.ongs.atividadeongs.exception.RegraNegocioException;
import br.com.ongs.atividadeongs.models.Animal;
import br.com.ongs.atividadeongs.models.Assinatura;
import br.com.ongs.atividadeongs.models.Doacao;
import br.com.ongs.atividadeongs.models.FormaPagamento;
import br.com.ongs.atividadeongs.models.ModalidadeDoacao;
import br.com.ongs.atividadeongs.models.Ong;
import br.com.ongs.atividadeongs.models.PerfilUsuario;
import br.com.ongs.atividadeongs.models.StatusAnimal;
import br.com.ongs.atividadeongs.models.StatusAssinatura;
import br.com.ongs.atividadeongs.models.StatusDoacao;
import br.com.ongs.atividadeongs.models.Usuario;
import br.com.ongs.atividadeongs.payment.CobrancaGateway;
import br.com.ongs.atividadeongs.payment.PaymentGateway;
import br.com.ongs.atividadeongs.payment.StatusPagamentoGateway;
import br.com.ongs.atividadeongs.repository.AnimalRepository;
import br.com.ongs.atividadeongs.repository.AssinaturaRepository;
import br.com.ongs.atividadeongs.repository.DoacaoRepository;
import br.com.ongs.atividadeongs.repository.OngRepository;
import br.com.ongs.atividadeongs.repository.UsuarioRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class DoacaoService {

    private final DoacaoRepository doacaoRepository;
    private final AnimalRepository animalRepository;
    private final UsuarioRepository usuarioRepository;
    private final OngRepository ongRepository;
    private final AssinaturaRepository assinaturaRepository;
    private final PaymentGateway paymentGateway;

    public DoacaoService(
            DoacaoRepository doacaoRepository,
            AnimalRepository animalRepository,
            UsuarioRepository usuarioRepository,
            OngRepository ongRepository,
            AssinaturaRepository assinaturaRepository,
            PaymentGateway paymentGateway
    ) {
        this.doacaoRepository = doacaoRepository;
        this.animalRepository = animalRepository;
        this.usuarioRepository = usuarioRepository;
        this.ongRepository = ongRepository;
        this.assinaturaRepository = assinaturaRepository;
        this.paymentGateway = paymentGateway;
    }

    @Transactional(readOnly = true)
    public List<DoacaoResponse> listar(String email) {
        Usuario usuario = buscarUsuario(email);
        if (usuario.getPerfil() == PerfilUsuario.ADM) {
            return doacaoRepository.findAllByOrderByDataDesc()
                    .stream()
                    .map(this::toResponse)
                    .toList();
        }
        Ong ong = ongRepository.findByResponsavelId(usuario.getId()).orElse(null);
        if (ong == null) {
            return List.of();
        }
        return doacaoRepository.findByAnimalOngIdOrderByDataDesc(ong.getId())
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

    @Transactional(readOnly = true)
    public DoacaoResponse buscarPorId(Long id, String email) {
        Usuario usuario = buscarUsuario(email);
        Doacao doacao = buscarEntidade(id);
        verificarPermissaoDoadorOuAdm(doacao, usuario);
        return toResponse(doacao);
    }

    @Transactional
    public DoacaoResponse criar(DoacaoRequest dados, String email) {
        if (dados.animalId() == null) {
            throw new IllegalArgumentException("Informe o animal da doação.");
        }

        BigDecimal valor = validarValor(dados.valor());
        ModalidadeDoacao modalidade = dados.modalidade() == null ? ModalidadeDoacao.AVULSA : dados.modalidade();
        FormaPagamento formaPagamento = dados.formaPagamento() == null
                ? (modalidade == ModalidadeDoacao.PADRINHO ? FormaPagamento.CARTAO : FormaPagamento.PIX)
                : dados.formaPagamento();

        if (modalidade == ModalidadeDoacao.PADRINHO && formaPagamento != FormaPagamento.CARTAO) {
            throw new IllegalArgumentException("Apadrinhamento mensal exige pagamento com cartão de crédito.");
        }

        Integer parcelas = null;
        if (modalidade == ModalidadeDoacao.AVULSA && formaPagamento == FormaPagamento.CARTAO) {
            int p = dados.parcelas() == null ? 1 : dados.parcelas();
            if (p < 1 || p > 12) {
                throw new IllegalArgumentException("O número de parcelas deve estar entre 1 e 12.");
            }
            parcelas = p;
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
        doacao.setStatus(StatusDoacao.PENDENTE);
        doacao.setModalidade(modalidade);
        doacao.setFormaPagamento(formaPagamento);
        doacao.setParcelas(parcelas);

        if (modalidade == ModalidadeDoacao.PADRINHO) {
            Assinatura assinatura = new Assinatura();
            assinatura.setAnimal(animal);
            assinatura.setUsuario(doador);
            assinatura.setValor(valor);
            assinatura.setInicio(LocalDate.now());
            assinatura.setStatus(StatusAssinatura.PENDENTE);
            assinatura = assinaturaRepository.save(assinatura);

            doacao.setAssinatura(assinatura);
            doacao.setPadrinho(doador);
            doacao = doacaoRepository.save(doacao);

            CobrancaGateway cobranca = paymentGateway.criarAssinaturaMensal(assinatura, doacao, doador, animal);
            assinatura.setGatewayProvider(cobranca.provider());
            assinatura.setGatewaySubscriptionId(cobranca.externalId());
            assinatura.setInvoiceUrl(cobranca.invoiceUrl());
            assinaturaRepository.save(assinatura);

            doacao.setGatewayProvider(cobranca.provider());
            doacao.setGatewayPaymentId(cobranca.externalId() + "_init_" + doacao.getId());
            doacao.setInvoiceUrl(cobranca.invoiceUrl());
            doacao = doacaoRepository.save(doacao);
        } else {
            doacao = doacaoRepository.save(doacao);

            CobrancaGateway cobranca = paymentGateway.criarCobrancaAvulsa(doacao, doador, animal);
            doacao.setGatewayProvider(cobranca.provider());
            doacao.setGatewayPaymentId(cobranca.externalId());
            doacao.setInvoiceUrl(cobranca.invoiceUrl());
            doacao = doacaoRepository.save(doacao);
        }

        return toResponse(doacao);
    }

    @Transactional
    public DoacaoResponse confirmarDoacaoPorUsuarioSimulado(Long doacaoId, String email) {
        if (!"SIMULADO".equalsIgnoreCase(paymentGateway.providerName())) {
            throw new RegraNegocioException("A confirmação simulada só está disponível quando provider=simulado.");
        }
        Usuario usuario = buscarUsuario(email);
        Doacao doacao = buscarEntidade(doacaoId);
        verificarPermissaoDoadorOuAdm(doacao, usuario);
        return confirmarDoacao(doacaoId);
    }

    @Transactional
    public DoacaoResponse cancelarDoacaoPorUsuarioSimulado(Long doacaoId, String email) {
        if (!"SIMULADO".equalsIgnoreCase(paymentGateway.providerName())) {
            throw new RegraNegocioException("O cancelamento simulado só está disponível quando provider=simulado.");
        }
        Usuario usuario = buscarUsuario(email);
        Doacao doacao = buscarEntidade(doacaoId);
        verificarPermissaoDoadorOuAdm(doacao, usuario);
        return cancelarDoacao(doacaoId);
    }

    @Transactional
    public DoacaoResponse sincronizar(Long doacaoId, String email) {
        Usuario usuario = buscarUsuario(email);
        Doacao doacao = buscarEntidade(doacaoId);
        verificarPermissaoDoadorOuAdm(doacao, usuario);

        if (doacao.getStatus() != StatusDoacao.PENDENTE) {
            return toResponse(doacao);
        }

        StatusPagamentoGateway statusGateway;
        if (doacao.getAssinatura() != null && doacao.getAssinatura().getGatewaySubscriptionId() != null) {
            statusGateway = paymentGateway.consultarAssinatura(doacao.getAssinatura().getGatewaySubscriptionId());
        } else {
            statusGateway = paymentGateway.consultarCobranca(doacao.getGatewayPaymentId());
        }

        if (statusGateway == StatusPagamentoGateway.PAGO) {
            return confirmarDoacao(doacao.getId());
        }
        if (statusGateway == StatusPagamentoGateway.CANCELADO) {
            return cancelarDoacao(doacao.getId());
        }
        return toResponse(doacao);
    }

    @Transactional
    public DoacaoResponse confirmarDoacao(Long doacaoId) {
        Doacao doacao = buscarEntidade(doacaoId);
        if (doacao.getStatus() == StatusDoacao.DOADO) {
            return toResponse(doacao);
        }
        if (doacao.getStatus() == StatusDoacao.CANCELADA) {
            throw new RegraNegocioException("Não é possível confirmar uma doação já cancelada.");
        }

        doacao.setStatus(StatusDoacao.DOADO);
        doacao.setPagoEm(Instant.now());

        Assinatura assinatura = doacao.getAssinatura();
        if (assinatura != null) {
            if (assinatura.getStatus() == StatusAssinatura.PENDENTE) {
                assinatura.setStatus(StatusAssinatura.ATIVA);
                assinaturaRepository.save(assinatura);
            }
            vincularPadrinhoNoAnimal(doacao.getAnimal(), doacao.getDoador());
        }

        Doacao salva = doacaoRepository.saveAndFlush(doacao);
        verificarEInativarSeMetaAtingida(salva.getAnimal());

        return toResponse(salva);
    }

    @Transactional
    public DoacaoResponse cancelarDoacao(Long doacaoId) {
        Doacao doacao = buscarEntidade(doacaoId);
        if (doacao.getStatus() == StatusDoacao.CANCELADA) {
            return toResponse(doacao);
        }

        doacao.setStatus(StatusDoacao.CANCELADA);
        Assinatura assinatura = doacao.getAssinatura();
        if (assinatura != null && assinatura.getStatus() == StatusAssinatura.PENDENTE) {
            assinatura.setStatus(StatusAssinatura.CANCELADA);
            assinatura.setCanceladoEm(Instant.now());
            assinaturaRepository.save(assinatura);
        }

        return toResponse(doacaoRepository.save(doacao));
    }

    /**
     * Processa eventos recebidos via Webhook do Asaas de forma idempotente.
     */
    @Transactional
    public void processarWebhookAsaas(AsaasWebhookPayload payload) {
        if (payload == null || payload.event() == null) {
            return;
        }
        String evento = payload.event().trim().toUpperCase();

        switch (evento) {
            case "PAYMENT_CONFIRMED", "PAYMENT_RECEIVED" -> tratarPagamentoConfirmado(payload.payment());
            case "PAYMENT_REFUNDED", "PAYMENT_DELETED", "PAYMENT_OVERDUE" ->
                    tratarPagamentoCancelado(payload.payment());
            case "SUBSCRIPTION_DELETED", "SUBSCRIPTION_INACTIVATED" ->
                    tratarAssinaturaCancelada(payload.subscription());
            default -> {
                // Outros eventos informativos são ignorados com 200 OK.
            }
        }
    }

    private void tratarPagamentoConfirmado(AsaasWebhookPayload.PaymentData payment) {
        if (payment == null) {
            return;
        }

        // 1. Tenta localizar doação diretamente por gatewayPaymentId ou externalReference "doacao:<id>"
        Optional<Doacao> doacaoOpt = localizarDoacaoPorWebhook(payment);
        if (doacaoOpt.isPresent()) {
            confirmarDoacao(doacaoOpt.get().getId());
            return;
        }

        // 2. Se for pagamento vinculado a uma assinatura (1ª parcela ou renovação mensal)
        Optional<Assinatura> assinaturaOpt = localizarAssinaturaPorWebhook(payment.subscription(), payment.externalReference());
        if (assinaturaOpt.isEmpty()) {
            return;
        }
        Assinatura assinatura = assinaturaOpt.get();

        // Se ainda existe a doação inicial PENDENTE dessa assinatura, confirma-a
        Optional<Doacao> pendenteInicial = doacaoRepository.findByAssinaturaIdOrderByDataDesc(assinatura.getId())
                .stream()
                .filter(d -> d.getStatus() == StatusDoacao.PENDENTE)
                .findFirst();

        if (pendenteInicial.isPresent()) {
            Doacao d = pendenteInicial.get();
            if (payment.id() != null && !payment.id().isBlank()) {
                d.setGatewayPaymentId(payment.id());
                doacaoRepository.save(d);
            }
            confirmarDoacao(d.getId());
            return;
        }

        // Renovação mensal: cria nova Doacao confirmada (idempotente pelo payment.id)
        if (payment.id() != null && doacaoRepository.findByGatewayPaymentId(payment.id()).isPresent()) {
            return;
        }

        Doacao renovacao = new Doacao();
        renovacao.setAnimal(assinatura.getAnimal());
        renovacao.setDoador(assinatura.getUsuario());
        renovacao.setPadrinho(assinatura.getUsuario());
        renovacao.setPerfil(assinatura.getUsuario().getPerfil());
        renovacao.setDoadorNome(assinatura.getUsuario().getNome());
        renovacao.setAssinatura(assinatura);
        renovacao.setValor(payment.value() != null ? payment.value() : assinatura.getValor());
        renovacao.setData(Instant.now());
        renovacao.setPagoEm(Instant.now());
        renovacao.setStatus(StatusDoacao.DOADO);
        renovacao.setModalidade(ModalidadeDoacao.PADRINHO);
        renovacao.setFormaPagamento(FormaPagamento.CARTAO);
        renovacao.setGatewayProvider("ASAAS");
        renovacao.setGatewayPaymentId(payment.id());
        renovacao.setInvoiceUrl(payment.invoiceUrl());
        doacaoRepository.saveAndFlush(renovacao);

        if (assinatura.getStatus() == StatusAssinatura.PENDENTE) {
            assinatura.setStatus(StatusAssinatura.ATIVA);
            assinaturaRepository.save(assinatura);
        }
        vincularPadrinhoNoAnimal(assinatura.getAnimal(), assinatura.getUsuario());
        verificarEInativarSeMetaAtingida(assinatura.getAnimal());
    }

    private void tratarPagamentoCancelado(AsaasWebhookPayload.PaymentData payment) {
        if (payment == null) {
            return;
        }
        localizarDoacaoPorWebhook(payment).ifPresent(d -> cancelarDoacao(d.getId()));
    }

    private void tratarAssinaturaCancelada(AsaasWebhookPayload.SubscriptionData sub) {
        if (sub == null) {
            return;
        }
        localizarAssinaturaPorWebhook(sub.id(), sub.externalReference()).ifPresent(assinatura -> {
            if (assinatura.getStatus() != StatusAssinatura.CANCELADA) {
                assinatura.setStatus(StatusAssinatura.CANCELADA);
                assinatura.setCanceladoEm(Instant.now());
                assinaturaRepository.save(assinatura);
            }
            desvincularPadrinhoSeSemAssinaturaAtiva(assinatura.getAnimal(), assinatura.getUsuario());
        });
    }

    private Optional<Doacao> localizarDoacaoPorWebhook(AsaasWebhookPayload.PaymentData payment) {
        if (payment.id() != null && !payment.id().isBlank()) {
            Optional<Doacao> porGateway = doacaoRepository.findByGatewayPaymentId(payment.id());
            if (porGateway.isPresent()) {
                return porGateway;
            }
        }
        Long idPorRef = extrairIdReferencia(payment.externalReference(), "doacao:");
        return idPorRef == null ? Optional.empty() : doacaoRepository.findById(idPorRef);
    }

    private Optional<Assinatura> localizarAssinaturaPorWebhook(String subscriptionId, String externalReference) {
        if (subscriptionId != null && !subscriptionId.isBlank()) {
            Optional<Assinatura> porGateway = assinaturaRepository.findByGatewaySubscriptionId(subscriptionId);
            if (porGateway.isPresent()) {
                return porGateway;
            }
        }
        Long idPorRef = extrairIdReferencia(externalReference, "assinatura:");
        return idPorRef == null ? Optional.empty() : assinaturaRepository.findById(idPorRef);
    }

    private Long extrairIdReferencia(String ref, String prefixo) {
        if (ref == null || !ref.startsWith(prefixo)) {
            return null;
        }
        try {
            return Long.parseLong(ref.substring(prefixo.length()).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void verificarEInativarSeMetaAtingida(Animal animal) {
        if (animal == null || animal.getStatus() != StatusAnimal.ATIVO) {
            return;
        }
        BigDecimal meta = animal.getMeta();
        if (meta == null || meta.signum() <= 0) {
            return;
        }
        BigDecimal arrecadado = doacaoRepository.somarValorPorAnimal(animal.getId(), StatusDoacao.DOADO);
        if (arrecadado != null && arrecadado.compareTo(meta) >= 0) {
            animal.setStatus(StatusAnimal.INATIVO);
            animalRepository.save(animal);
        }
    }

    private void vincularPadrinhoNoAnimal(Animal animal, Usuario usuario) {
        if (animal == null || usuario == null) {
            return;
        }
        boolean jaVinculado = animal.getPadrinhos().stream()
                .anyMatch(p -> Objects.equals(p.getId(), usuario.getId()));
        if (!jaVinculado) {
            animal.getPadrinhos().add(usuario);
            animalRepository.save(animal);
        }
    }

    private void desvincularPadrinhoSeSemAssinaturaAtiva(Animal animal, Usuario usuario) {
        if (animal == null || usuario == null) {
            return;
        }
        boolean temOutraAtiva = assinaturaRepository.existsByUsuarioIdAndAnimalIdAndStatus(
                usuario.getId(), animal.getId(), StatusAssinatura.ATIVA);
        if (!temOutraAtiva) {
            boolean removido = animal.getPadrinhos().removeIf(p -> Objects.equals(p.getId(), usuario.getId()));
            if (removido) {
                animalRepository.save(animal);
            }
        }
    }

    private void verificarPermissaoDoadorOuAdm(Doacao doacao, Usuario usuario) {
        if (usuario.getPerfil() == PerfilUsuario.ADM) {
            return;
        }
        if (doacao.getDoador() != null && Objects.equals(doacao.getDoador().getId(), usuario.getId())) {
            return;
        }
        throw new AccessDeniedException("Você não tem permissão para acessar esta doação.");
    }

    private BigDecimal validarValor(BigDecimal valor) {
        if (valor == null || valor.signum() <= 0) {
            throw new IllegalArgumentException("O valor deve ser maior que zero.");
        }
        if (valor.stripTrailingZeros().scale() > 2
                || valor.compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new IllegalArgumentException("Informe um valor válido com até duas casas decimais.");
        }
        return valor;
    }

    private Doacao buscarEntidade(Long id) {
        return doacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Doação não encontrada."));
    }

    private Usuario buscarUsuario(String email) {
        return usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new CredenciaisInvalidasException("Usuário não encontrado."));
    }

    private DoacaoResponse toResponse(Doacao doacao) {
        Long doadorId = doacao.getDoador() == null ? null : doacao.getDoador().getId();
        Long padrinhoId = doacao.getPadrinho() == null ? null : doacao.getPadrinho().getId();
        Long assinaturaId = doacao.getAssinatura() == null ? null : doacao.getAssinatura().getId();

        return new DoacaoResponse(
                doacao.getId(),
                doacao.getAnimal().getId(),
                doadorId,
                doacao.getPerfil(),
                padrinhoId,
                assinaturaId,
                doacao.getDoadorNome(),
                doacao.getValor(),
                doacao.getData(),
                doacao.getPagoEm(),
                doacao.getStatus(),
                doacao.getModalidade(),
                doacao.getFormaPagamento(),
                doacao.getParcelas(),
                doacao.getGatewayProvider(),
                doacao.getInvoiceUrl()
        );
    }
}
