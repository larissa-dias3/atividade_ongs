package br.com.ongs.atividadeongs.repository;

import br.com.ongs.atividadeongs.models.AnimalFoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AnimalFotoRepository extends JpaRepository<AnimalFoto, Long> {
}
