package br.com.ongs.atividadeongs.payment;

import br.com.ongs.atividadeongs.models.Animal;
import br.com.ongs.atividadeongs.models.Assinatura;
import br.com.ongs.atividadeongs.models.Doacao;
import br.com.ongs.atividadeongs.models.Usuario;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * Gateway local para desenvolvimento e testes automatizados sem depender de rede.
 * Gera links para a tela interna de checkout simulado, usando exatamente o mesmo
 * fluxo PENDENTE -> DOADO/ATIVA do gateway real.
 */
@Service
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "simulado", matchIfMissing = true)
public class SimuladoPaymentGateway implements PaymentGateway {

    @Override
    public String providerName() {
        return "SIMULADO";
    }

    @Override
    public CobrancaGateway criarCobrancaAvulsa(Doacao doacao, Usuario doador, Animal animal) {
        String externalId = "sim_pay_" + doacao.getId();
        String invoiceUrl = "#/checkout-simulado/doacoes/" + doacao.getId();
        return new CobrancaGateway(providerName(), externalId, invoiceUrl, "PENDING");
    }

    @Override
    public CobrancaGateway criarAssinaturaMensal(Assinatura assinatura,
                                                 Doacao doacaoInicial,
                                                 Usuario doador,
                                                 Animal animal) {
        String externalId = "sim_sub_" + assinatura.getId();
        String invoiceUrl = "#/checkout-simulado/doacoes/" + doacaoInicial.getId();
        return new CobrancaGateway(providerName(), externalId, invoiceUrl, "PENDING");
    }

    @Override
    public StatusPagamentoGateway consultarCobranca(String gatewayPaymentId) {
        return StatusPagamentoGateway.PENDENTE;
    }

    @Override
    public StatusPagamentoGateway consultarAssinatura(String gatewaySubscriptionId) {
        return StatusPagamentoGateway.PENDENTE;
    }

    @Override
    public void cancelarAssinatura(String gatewaySubscriptionId) {
        // Nenhuma chamada externa necessária no modo simulado.
    }
}
