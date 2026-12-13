package br.com.ongs.atividadeongs.payment;

public record CobrancaGateway(
        String provider,
        String externalId,
        String invoiceUrl,
        String statusInicial
) {
}
