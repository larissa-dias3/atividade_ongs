package br.com.ongs.atividadeongs.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AsaasWebhookPayload(
        String event,
        PaymentData payment,
        SubscriptionData subscription
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PaymentData(
            String id,
            String subscription,
            String externalReference,
            BigDecimal value,
            String status,
            String invoiceUrl
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SubscriptionData(
            String id,
            String externalReference,
            String status
    ) {
    }
}
