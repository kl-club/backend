package kl.club.service.Model.Entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.util.Objects;

/**
 * Produto que o cliente pode levar de graça gastando pontos. Cada produto tem no máximo uma recompensa.
 */
@Entity
@Table(name = "recompensa")
public class Recompensa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_recompensa")
    private Integer idRecompensa;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "fk_produto", nullable = false, unique = true)
    private Produto produto;

    @Column(name = "pontos_necessarios", nullable = false)
    private Integer pontosNecessarios;

    @Column(name = "ativo", nullable = false, columnDefinition = "TINYINT")
    private Boolean ativo;

    public Recompensa() {
    }

    public Recompensa(Integer idRecompensa, Produto produto, Integer pontosNecessarios, Boolean ativo) {
        this.idRecompensa = idRecompensa;
        this.produto = produto;
        this.pontosNecessarios = pontosNecessarios;
        this.ativo = ativo;
    }

    @PrePersist
    void prePersist() {
        if (ativo == null) {
            ativo = true;
        }
    }

    public Integer getIdRecompensa() {
        return idRecompensa;
    }

    public void setIdRecompensa(Integer idRecompensa) {
        this.idRecompensa = idRecompensa;
    }

    public Produto getProduto() {
        return produto;
    }

    public void setProduto(Produto produto) {
        this.produto = produto;
    }

    public Integer getPontosNecessarios() {
        return pontosNecessarios;
    }

    public void setPontosNecessarios(Integer pontosNecessarios) {
        this.pontosNecessarios = pontosNecessarios;
    }

    public Boolean getAtivo() {
        return ativo;
    }

    public void setAtivo(Boolean ativo) {
        this.ativo = ativo;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Recompensa other)) return false;
        return idRecompensa != null && Objects.equals(idRecompensa, other.idRecompensa);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "Recompensa{idRecompensa=" + idRecompensa + ", pontosNecessarios=" + pontosNecessarios
                + ", ativo=" + ativo + "}";
    }
}
