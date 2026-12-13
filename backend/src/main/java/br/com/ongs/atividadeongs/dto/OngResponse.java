package br.com.ongs.atividadeongs.dto;

import br.com.ongs.atividadeongs.models.Ong;
import br.com.ongs.atividadeongs.models.TipoChavePix;

/**
 * Representação de Ong devolvida pela API.
 * O TipoChavePix continua sendo serializado como texto pelo @JsonValue do enum.
 */
public record OngResponse(
        Long id,
        String nome,
        String descricao,
        String historia,
        String chavePix,
        TipoChavePix tipoChavePix,
        String telefone,
        String endereco,
        EnderecoDto enderecoDetalhes,
        long animaisAtivos,
        long totalAnimais
) {

    public static OngResponse from(Ong ong) {
        return from(ong, 0L, 0L);
    }

    public static OngResponse from(Ong ong, long animaisAtivos, long totalAnimais) {
        return new OngResponse(
                ong.getId(),
                ong.getNome(),
                ong.getDescricao(),
                ong.getHistoria(),
                ong.getChavePix(),
                ong.getTipoChavePix(),
                ong.getTelefone(),
                ong.getEndereco(),
                EnderecoDto.fromOng(ong),
                animaisAtivos,
                totalAnimais
        );
    }

    /**
     * Representação usada quando ainda não existe ONG cadastrada.
     * Permite que o formulário de cadastro seja carregado pelo front-end.
     */
    public static OngResponse vazio() {
        return new OngResponse(null, "", "", "", "", null, "", "", EnderecoDto.vazio(), 0L, 0L);
    }
}
