package kl.club.service.Model.Entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.CascadeType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import org.hibernate.annotations.BatchSize;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.PrePersist;
import java.math.BigDecimal;

import java.util.Objects;

/**
 * Pacote de produtos com preço e pontos próprios, definidos pelo admin.
 */
@Entity
@Table(name = "combo")
public class Combo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_combo")
    private Integer idCombo;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "fk_categoria", nullable = false)
    private Categoria categoria;

    @Column(name = "nome", nullable = false, unique = true, length = 100)
    private String nome;

    @Column(name = "descricao", columnDefinition = "TEXT")
    private String descricao;

    @Column(name = "imagem", length = 500)
    private String imagem;

    @Column(name = "preco", nullable = false, precision = 10, scale = 2)
    private BigDecimal preco;

    @Column(name = "pontuacao", nullable = false)
    private Integer pontuacao;

    @Column(name = "ativo", nullable = false, columnDefinition = "TINYINT")
    private Boolean ativo;

    @OneToMany(mappedBy = "combo", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("idComboProduto ASC")
    @BatchSize(size = 100)
    private List<ComboProduto> produtos = new ArrayList<>();

    public Combo() {
    }

    @PrePersist
    void prePersist() {
        if (ativo == null) {
            ativo = true;
        }
    }

    public void adicionarProduto(ComboProduto item) {
        item.setCombo(this);
        produtos.add(item);
    }

    /** Vendável: o combo está ativo e todos os produtos dele estão disponíveis. */
    public boolean estaDisponivel() {
        return Boolean.TRUE.equals(ativo)
                && produtos.stream().allMatch(item -> Boolean.TRUE.equals(item.getProduto().getDisponibilidade()));
    }

    public Integer getIdCombo() {
        return idCombo;
    }

    public void setIdCombo(Integer idCombo) {
        this.idCombo = idCombo;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public String getImagem() {
        return imagem;
    }

    public void setImagem(String imagem) {
        this.imagem = imagem;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public void setPreco(BigDecimal preco) {
        this.preco = preco;
    }

    public Integer getPontuacao() {
        return pontuacao;
    }

    public void setPontuacao(Integer pontuacao) {
        this.pontuacao = pontuacao;
    }

    public Boolean getAtivo() {
        return ativo;
    }

    public void setAtivo(Boolean ativo) {
        this.ativo = ativo;
    }

    public List<ComboProduto> getProdutos() {
        return produtos;
    }

    public void setProdutos(List<ComboProduto> produtos) {
        this.produtos = produtos;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Combo other)) return false;
        return idCombo != null && Objects.equals(idCombo, other.idCombo);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
