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
import java.math.BigDecimal;
import java.math.RoundingMode;

import java.util.Objects;

/**
 * Combo vendido em um pedido, com a cópia do nome, do preço, dos pontos e da composição da compra.
 */
@Entity
@Table(name = "pedido_combo")
public class PedidoCombo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pedido_combo")
    private Integer idPedidoCombo;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "fk_pedido", nullable = false)
    private Pedido pedido;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "fk_combo", nullable = false)
    private Combo combo;

    @Column(name = "nome", nullable = false, length = 100)
    private String nome;

    @Column(name = "quantidade", nullable = false)
    private Integer quantidade;

    @Column(name = "preco_unitario", nullable = false, precision = 10, scale = 2)
    private BigDecimal precoUnitario;

    @Column(name = "pontos_unitario", nullable = false)
    private Integer pontosUnitario;

    @OneToMany(mappedBy = "pedidoCombo", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("idPedidoComboProduto ASC")
    @BatchSize(size = 100)
    private List<PedidoComboProduto> produtos = new ArrayList<>();

    public PedidoCombo() {
    }

    public void adicionarProduto(PedidoComboProduto item) {
        item.setPedidoCombo(this);
        produtos.add(item);
    }

    /** Preço unitário × quantidade, com 2 casas. Não é gravado em coluna. */
    public BigDecimal calcularValorTotal() {
        return precoUnitario.multiply(BigDecimal.valueOf(quantidade)).setScale(2, RoundingMode.HALF_UP);
    }

    /** Pontos unitários × quantidade. Não é gravado em coluna. */
    public int calcularPontos() {
        return pontosUnitario * quantidade;
    }

    public Integer getIdPedidoCombo() {
        return idPedidoCombo;
    }

    public void setIdPedidoCombo(Integer idPedidoCombo) {
        this.idPedidoCombo = idPedidoCombo;
    }

    public Pedido getPedido() {
        return pedido;
    }

    public void setPedido(Pedido pedido) {
        this.pedido = pedido;
    }

    public Combo getCombo() {
        return combo;
    }

    public void setCombo(Combo combo) {
        this.combo = combo;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public Integer getQuantidade() {
        return quantidade;
    }

    public void setQuantidade(Integer quantidade) {
        this.quantidade = quantidade;
    }

    public BigDecimal getPrecoUnitario() {
        return precoUnitario;
    }

    public void setPrecoUnitario(BigDecimal precoUnitario) {
        this.precoUnitario = precoUnitario;
    }

    public Integer getPontosUnitario() {
        return pontosUnitario;
    }

    public void setPontosUnitario(Integer pontosUnitario) {
        this.pontosUnitario = pontosUnitario;
    }

    public List<PedidoComboProduto> getProdutos() {
        return produtos;
    }

    public void setProdutos(List<PedidoComboProduto> produtos) {
        this.produtos = produtos;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PedidoCombo other)) return false;
        return idPedidoCombo != null && Objects.equals(idPedidoCombo, other.idPedidoCombo);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
