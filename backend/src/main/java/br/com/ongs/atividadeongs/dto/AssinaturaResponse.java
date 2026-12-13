package br.com.ongs.atividadeongs.dto;

import br.com.ongs.atividadeongs.models.Assinatura;
import br.com.ongs.atividadeongs.models.StatusAssinatura;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record AssinaturaResponse(
        Long id,
        Long animalId,
        Long usuarioId,
        BigDecimal valor,
        LocalDate inicio,
        StatusAssinatura status,
        Instant canceladoEm,
        String gatewayProvider,
        String invoiceUrl
) {

    public static AssinaturaResponse from(Assinatura assinatura) {
        return new AssinaturaResponse(
                assinatura.getId(),
                assinatura.getAnimal().getId(),
                assinatura.getUsuario().getId(),
                assinatura.getValor(),
                assinatura.getInicio(),
                assinatura.getStatus(),
                assinatura.getCanceladoEm(),
                assinatura.getGatewayProvider(),
                assinatura.getInvoiceUrl()
        );
    }
}
