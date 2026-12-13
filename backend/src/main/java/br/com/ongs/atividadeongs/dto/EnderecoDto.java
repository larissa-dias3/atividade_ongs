package br.com.ongs.atividadeongs.dto;

import br.com.ongs.atividadeongs.models.Ong;
import br.com.ongs.atividadeongs.models.Usuario;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public record EnderecoDto(
        @Size(max = 12, message = "O CEP deve ter até 12 caracteres.")
        String cep,

        @Size(max = 160, message = "A rua deve ter até 160 caracteres.")
        String rua,

        @Size(max = 20, message = "O número deve ter até 20 caracteres.")
        String numero,

        @Size(max = 120, message = "O complemento deve ter até 120 caracteres.")
        String complemento,

        @Size(max = 100, message = "A cidade deve ter até 100 caracteres.")
        String cidade,

        @Size(max = 2, message = "A UF deve ter até 2 caracteres.")
        String uf
) {

    public static EnderecoDto fromUsuario(Usuario usuario) {
        if (usuario == null) {
            return vazio();
        }
        return new EnderecoDto(
                usuario.getCep(),
                usuario.getRua(),
                usuario.getNumero(),
                usuario.getComplemento(),
                usuario.getCidade(),
                usuario.getUf()
        );
    }

    public static EnderecoDto fromOng(Ong ong) {
        if (ong == null) {
            return vazio();
        }
        return new EnderecoDto(
                ong.getCep(),
                ong.getRua(),
                ong.getNumero(),
                ong.getComplemento(),
                ong.getCidade(),
                ong.getUf()
        );
    }

    public static EnderecoDto vazio() {
        return new EnderecoDto(null, null, null, null, null, null);
    }

    public boolean estaVazio() {
        return limpar(cep) == null
                && limpar(rua) == null
                && limpar(numero) == null
                && limpar(complemento) == null
                && limpar(cidade) == null
                && limpar(uf) == null;
    }

    public String formatarTexto() {
        List<String> partes = new ArrayList<>();
        String ruaLimpa = limpar(rua);
        String numeroLimpo = limpar(numero);
        String complementoLimpo = limpar(complemento);
        String cidadeLimpa = limpar(cidade);
        String ufLimpa = limparUf(uf);
        String cepLimpo = limpar(cep);

        if (ruaLimpa != null) {
            partes.add(numeroLimpo != null ? ruaLimpa + ", " + numeroLimpo : ruaLimpa);
        }
        if (complementoLimpo != null) {
            partes.add(complementoLimpo);
        }
        if (cidadeLimpa != null) {
            partes.add(ufLimpa != null ? cidadeLimpa + "/" + ufLimpa : cidadeLimpa);
        } else if (ufLimpa != null) {
            partes.add(ufLimpa);
        }
        if (cepLimpo != null) {
            partes.add("CEP " + cepLimpo);
        }

        if (partes.isEmpty()) {
            return null;
        }
        String texto = String.join(" - ", partes);
        return texto.length() > 255 ? texto.substring(0, 255) : texto;
    }

    public static String limpar(String valor) {
        if (valor == null) {
            return null;
        }
        String texto = valor.trim();
        return texto.isEmpty() ? null : texto;
    }

    public static String limparUf(String valor) {
        String texto = limpar(valor);
        return texto == null ? null : texto.toUpperCase(Locale.ROOT);
    }
}
