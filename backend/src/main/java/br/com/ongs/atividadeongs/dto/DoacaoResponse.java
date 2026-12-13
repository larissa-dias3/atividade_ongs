package br.com.ongs.atividadeongs.dto;

import br.com.ongs.atividadeongs.models.FormaPagamento;
import br.com.ongs.atividadeongs.models.ModalidadeDoacao;
import br.com.ongs.atividadeongs.models.PerfilUsuario;
import br.com.ongs.atividadeongs.models.StatusDoacao;

import java.math.BigDecimal;
import java.time.Instant;

public record DoacaoResponse(
        Long id,
        Long animalId,
        Long doadorId,
        PerfilUsuario perfil,
        Long padrinhoId,
        Long assinaturaId,
        String doadorNome,
        BigDecimal valor,
        Instant data,
        Instant pagoEm,
        StatusDoacao status,
        ModalidadeDoacao modalidade,
        FormaPagamento formaPagamento,
        Integer parcelas,
        String gatewayProvider,
        String invoiceUrl
) {
}
