package br.com.ongs.atividadeongs.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;


@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @JsonIgnore
    @Column(name = "senha_hash", length = 100)
    private String senhaHash;

    @Column(length = 30)
    private String telefone;

    @Column(length = 30)
    private String documento;

    @Column(name = "asaas_customer_id", length = 64)
    private String asaasCustomerId;

    @Column(length = 12)
    private String cep;

    @Column(length = 160)
    private String rua;

    @Column(length = 20)
    private String numero;

    @Column(length = 120)
    private String complemento;

    @Column(length = 100)
    private String cidade;

    @Column(length = 2)
    private String uf;

    @Column
    private Boolean ativo = Boolean.TRUE;

    @Column(name = "criado_em")
    private Instant criadoEm;

    @Column(name = "ultimo_login_em")
    private Instant ultimoLoginEm;

    /**
     * Versão dos tokens emitidos para o usuário. Incrementada no logout e na
     * troca de senha para invalidar tokens antigos (revogação stateless).
     */
    @Column(name = "token_version")
    private Integer tokenVersion = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PerfilUsuario perfil = PerfilUsuario.USUARIO;

    @JsonIgnore
    @ManyToMany(mappedBy = "padrinhos")
    private Set<Animal> afilhados = new LinkedHashSet<>();

    @JsonIgnore
    @OneToMany(mappedBy = "padrinho")
    private List<Doacao> doacoes = new ArrayList<>();

    @PrePersist
    void preencherPadroes() {
        if (criadoEm == null) {
            criadoEm = Instant.now();
        }
        if (ativo == null) {
            ativo = Boolean.TRUE;
        }
        if (tokenVersion == null) {
            tokenVersion = 0;
        }
    }

    public Usuario() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public void setSenhaHash(String senhaHash) {
        this.senhaHash = senhaHash;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public String getDocumento() {
        return documento;
    }

    public void setDocumento(String documento) {
        this.documento = documento;
    }

    public String getAsaasCustomerId() {
        return asaasCustomerId;
    }

    public void setAsaasCustomerId(String asaasCustomerId) {
        this.asaasCustomerId = asaasCustomerId;
    }

    public String getCep() {
        return cep;
    }

    public void setCep(String cep) {
        this.cep = cep;
    }

    public String getRua() {
        return rua;
    }

    public void setRua(String rua) {
        this.rua = rua;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public String getComplemento() {
        return complemento;
    }

    public void setComplemento(String complemento) {
        this.complemento = complemento;
    }

    public String getCidade() {
        return cidade;
    }

    public void setCidade(String cidade) {
        this.cidade = cidade;
    }

    public String getUf() {
        return uf;
    }

    public void setUf(String uf) {
        this.uf = uf;
    }

    public Boolean getAtivo() {
        return ativo;
    }

    public void setAtivo(Boolean ativo) {
        this.ativo = ativo;
    }

    public boolean estaAtivo() {
        return ativo == null || ativo;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public void setCriadoEm(Instant criadoEm) {
        this.criadoEm = criadoEm;
    }

    public Instant getUltimoLoginEm() {
        return ultimoLoginEm;
    }

    public void setUltimoLoginEm(Instant ultimoLoginEm) {
        this.ultimoLoginEm = ultimoLoginEm;
    }

    public int getTokenVersion() {
        return tokenVersion == null ? 0 : tokenVersion;
    }

    public void setTokenVersion(Integer tokenVersion) {
        this.tokenVersion = tokenVersion;
    }

    public void incrementarTokenVersion() {
        this.tokenVersion = getTokenVersion() + 1;
    }

    public PerfilUsuario getPerfil() {
        return perfil;
    }

    public void setPerfil(PerfilUsuario perfil) {
        this.perfil = perfil;
    }

    public Set<Animal> getAfilhados() {
        return afilhados;
    }

    public void setAfilhados(Set<Animal> afilhados) {
        this.afilhados = afilhados;
    }

    public List<Doacao> getDoacoes() {
        return doacoes;
    }

    public void setDoacoes(List<Doacao> doacoes) {
        this.doacoes = doacoes;
    }
}
