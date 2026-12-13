package br.com.ongs.atividadeongs.repository;

import br.com.ongs.atividadeongs.models.Assinatura;
import br.com.ongs.atividadeongs.models.StatusAssinatura;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AssinaturaRepository extends JpaRepository<Assinatura, Long> {

    List<Assinatura> findByUsuarioIdOrderByIdDesc(Long usuarioId);

    Optional<Assinatura> findByGatewaySubscriptionId(String gatewaySubscriptionId);

    Optional<Assinatura> findFirstByUsuarioIdAndAnimalIdAndStatusIn(
            Long usuarioId,
            Long animalId,
            Collection<StatusAssinatura> statuses
    );

    boolean existsByUsuarioIdAndAnimalIdAndStatus(Long usuarioId, Long animalId, StatusAssinatura status);
}
