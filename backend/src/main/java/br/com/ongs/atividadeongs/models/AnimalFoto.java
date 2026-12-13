package br.com.ongs.atividadeongs.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Armazena os bytes da foto do animal em tabela separada (BYTEA no PostgreSQL)
 * para manter GET /api/animais leve e servir imagens com cache HTTP via GET /api/animais/{id}/foto.
 */
@Entity
@Table(name = "animal_fotos")
public class AnimalFoto {

    @Id
    @Column(name = "animal_id")
    private Long animalId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "animal_id")
    private Animal animal;

    @Column(name = "dados", nullable = false, columnDefinition = "bytea")
    private byte[] dados;

    @Column(name = "content_type", nullable = false, length = 50)
    private String contentType;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    public AnimalFoto() {
    }

    public Long getAnimalId() {
        return animalId;
    }

    public void setAnimalId(Long animalId) {
        this.animalId = animalId;
    }

    public Animal getAnimal() {
        return animal;
    }

    public void setAnimal(Animal animal) {
        this.animal = animal;
    }

    public byte[] getDados() {
        return dados;
    }

    public void setDados(byte[] dados) {
        this.dados = dados;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public void setAtualizadoEm(Instant atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
    }
}
