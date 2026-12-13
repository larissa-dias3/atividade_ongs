package br.com.ongs.atividadeongs.dto;

import br.com.ongs.atividadeongs.models.StatusAnimal;
import br.com.ongs.atividadeongs.models.TipoChavePix;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AnimalResponse(
        Long id,
        String nome,
        String especie,
        String genero,
        String idade,
        String descricao,
        boolean urgente,
        String fotoUrl,
        Instant publicadoEm,
        StatusAnimal status,
        BigDecimal meta,
        List<String> necessidades,
        List<ItemAnimalResponse> itens,
        List<AtualizacaoAnimalResponse> atualizacoes,
        List<Long> padrinhoIds,
        BigDecimal mensalidadeSugerida,
        BigDecimal arrecadado,
        int percentual,
        boolean metaAtingida,
        Long ongId,
        String ongNome,
        String ongChavePix,
        TipoChavePix ongTipoChavePix,
        String ongTelefone,
        String ongEndereco
) {
}
