package br.com.ongs.atividadeongs.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Controle simples de tentativas de login (em memória).
 *
 * Adequado para o MVP de uma instância única. Em produção distribuída,
 * trocar por um armazenamento compartilhado (Redis) ou um rate limiter
 * no gateway.
 */
@Service
public class LoginAttemptService {

    private final int maxTentativas;
    private final Duration bloqueio;
    private final Map<String, Registro> registros = new ConcurrentHashMap<>();

    public LoginAttemptService(
            @Value("${app.security.login.max-tentativas:5}") int maxTentativas,
            @Value("${app.security.login.bloqueio-minutos:15}") long bloqueioMinutos
    ) {
        this.maxTentativas = Math.max(1, maxTentativas);
        this.bloqueio = Duration.ofMinutes(Math.max(1, bloqueioMinutos));
    }

    public boolean estaBloqueado(String chave) {
        Registro registro = registros.get(chave);

        if (registro == null || registro.bloqueadoAte() == null) {
            return false;
        }
        if (Instant.now().isAfter(registro.bloqueadoAte())) {
            registros.remove(chave);
            return false;
        }
        return true;
    }

    public void registrarFalha(String chave) {
        Instant agora = Instant.now();

        registros.compute(chave, (k, atual) -> {
            int tentativas = 0;

            if (atual != null) {
                boolean expirou = atual.bloqueadoAte() != null && agora.isAfter(atual.bloqueadoAte());
                tentativas = expirou ? 0 : atual.tentativas();
            }

            tentativas++;
            Instant bloqueadoAte = tentativas >= maxTentativas ? agora.plus(bloqueio) : null;

            return new Registro(tentativas, bloqueadoAte);
        });
    }

    public void limpar(String chave) {
        registros.remove(chave);
    }

    private record Registro(int tentativas, Instant bloqueadoAte) {
    }
}
