package br.com.ongs.atividadeongs.exception;

public class MuitasTentativasException extends RuntimeException {

    public MuitasTentativasException() {
        super("Muitas tentativas de login. Tente novamente mais tarde.");
    }
}
