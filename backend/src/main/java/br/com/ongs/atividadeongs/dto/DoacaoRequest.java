package br.com.ongs.atividadeongs.dto;

import br.com.ongs.atividadeongs.models.FormaPagamento;
import br.com.ongs.atividadeongs.models.ModalidadeDoacao;

import java.math.BigDecimal;

/**
 * Doação financeira. A identidade do doador vem sempre do token JWT.
 * Dados sensíveis de cartão nunca são recebidos ou armazenados pelo servidor.
 */
public record DoacaoRequest(
        Long animalId,
        BigDecimal valor,
        ModalidadeDoacao modalidade,
        FormaPagamento formaPagamento,
        Integer parcelas
) {
}
