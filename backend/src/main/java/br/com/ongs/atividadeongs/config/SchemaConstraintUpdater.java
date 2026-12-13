package br.com.ongs.atividadeongs.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * O Hibernate 7 cria CHECK constraints no PostgreSQL para colunas @Enumerated(STRING),
 * mas ddl-auto=update não atualiza constraints já existentes quando novos valores
 * são adicionados ao enum. Este componente sincroniza essas constraints na subida.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SchemaConstraintUpdater implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SchemaConstraintUpdater.class);

    private final JdbcTemplate jdbcTemplate;

    public SchemaConstraintUpdater(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        atualizarCheckConstraint(
                "usuarios",
                "usuarios_perfil_check",
                "perfil IN ('ADM', 'PROTETOR', 'USUARIO', 'PADRINHO')"
        );
        atualizarCheckConstraint(
                "doacoes",
                "doacoes_perfil_check",
                "perfil IN ('ADM', 'PROTETOR', 'USUARIO', 'PADRINHO')"
        );
        atualizarCheckConstraint(
                "doacoes",
                "doacoes_status_check",
                "status IN ('PENDENTE', 'DOADO', 'CANCELADA')"
        );
    }

    private void atualizarCheckConstraint(String tabela, String constraint, String expressao) {
        try {
            jdbcTemplate.execute("ALTER TABLE " + tabela + " DROP CONSTRAINT IF EXISTS " + constraint);
            jdbcTemplate.execute("ALTER TABLE " + tabela + " ADD CONSTRAINT " + constraint
                    + " CHECK (" + expressao + ")");
        } catch (Exception e) {
            log.warn("Não foi possível atualizar constraint {} em {}: {}", constraint, tabela, e.getMessage());
        }
    }
}
