package br.com.ongs.atividadeongs.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    private final long bloqueioSegundos;

    public ApiExceptionHandler(
            @Value("${app.security.login.bloqueio-minutos:15}") long bloqueioMinutos
    ) {
        this.bloqueioSegundos = Math.max(1, bloqueioMinutos) * 60;
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<Map<String, String>> naoEncontrado(RecursoNaoEncontradoException e) {
        return ResponseEntity.status(404).body(Map.of("mensagem", e.getMessage()));
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<Map<String, String>> regraNegocio(RegraNegocioException e) {
        return ResponseEntity.status(409).body(Map.of("mensagem", e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> invalido(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("mensagem", e.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> corpoInvalido(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest()
                .body(Map.of("mensagem", "Corpo da requisição inválido."));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> dadosInvalidos(DataIntegrityViolationException e) {
        return ResponseEntity.status(409)
                .body(Map.of("mensagem", "Dados inválidos ou duplicados."));
    }

    @ExceptionHandler(CredenciaisInvalidasException.class)
    public ResponseEntity<Map<String, String>> credenciaisInvalidas(CredenciaisInvalidasException e) {
        return ResponseEntity.status(401)
                .body(Map.of("mensagem", e.getMessage()));
    }

    @ExceptionHandler(MuitasTentativasException.class)
    public ResponseEntity<Map<String, String>> muitasTentativas(MuitasTentativasException e) {
        return ResponseEntity.status(429)
                .header("Retry-After", String.valueOf(bloqueioSegundos))
                .body(Map.of("mensagem", e.getMessage()));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, String>> naoAutenticado(AuthenticationException e) {
        return ResponseEntity.status(401)
                .body(Map.of("mensagem", "E-mail ou senha inválidos."));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> acessoNegado(AccessDeniedException e) {
        return ResponseEntity.status(403)
                .body(Map.of("mensagem", "Acesso negado."));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validacao(MethodArgumentNotValidException e) {
        Map<String, String> campos = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(erro ->
                campos.putIfAbsent(erro.getField(), erro.getDefaultMessage()));

        return ResponseEntity.badRequest().body(Map.of(
                "mensagem", "Dados inválidos.",
                "campos", campos
        ));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, String>> arquivoMuitoGrande(MaxUploadSizeExceededException e) {
        return ResponseEntity.badRequest()
                .body(Map.of("mensagem", "A foto deve ter no máximo 2 MB."));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> statusHttp(ResponseStatusException e) {
        String mensagem = e.getReason() == null ? "Não foi possível processar a requisição." : e.getReason();
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("mensagem", mensagem));
    }
}
