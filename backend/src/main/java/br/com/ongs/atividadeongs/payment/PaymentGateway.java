package br.com.ongs.atividadeongs.payment;

import br.com.ongs.atividadeongs.models.Animal;
import br.com.ongs.atividadeongs.models.Assinatura;
import br.com.ongs.atividadeongs.models.Doacao;
import br.com.ongs.atividadeongs.models.Usuario;

public interface PaymentGateway {

    String providerName();

    CobrancaGateway criarCobrancaAvulsa(Doacao doacao, Usuario doador, Animal animal);

    CobrancaGateway criarAssinaturaMensal(Assinatura assinatura, Doacao doacaoInicial, Usuario doador, Animal animal);

    StatusPagamentoGateway consultarCobranca(String gatewayPaymentId);

    StatusPagamentoGateway consultarAssinatura(String gatewaySubscriptionId);

    void cancelarAssinatura(String gatewaySubscriptionId);
}
