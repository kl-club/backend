package kl.club.service.Model.Entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

@Entity
@Table(name = "item_pedido")
public class ItemPedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_item_pedido")
    private Integer idItemPedido;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fk_pedido", nullable = false)
    private Pedido pedido;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "fk_produto", nullable = false)
    private Produto produto;

    @Column(name = "quantidade", nullable = false)
    private Integer quantidade;

    @Column(name = "preco_unitario", nullable = false, precision = 10, scale = 2)
    private BigDecimal precoUnitario;

    @Column(name = "pontos_unitario", nullable = false)
    private Integer pontosUnitario;

    // Preenchida só nos itens trocados por pontos. A coluna eh_recompensa do banco é gerada a partir dela
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fk_recompensa")
    private Recompensa recompensa;

    public ItemPedido() {
    }

    public ItemPedido(Integer idItemPedido, Pedido pedido, Produto produto, Integer quantidade,
                      BigDecimal precoUnitario, Integer pontosUnitario) {
        this.idItemPedido = idItemPedido;
        this.pedido = pedido;
        this.produto = produto;
        this.quantidade = quantidade;
        this.precoUnitario = precoUnitario;
        this.pontosUnitario = pontosUnitario;
    }

    /** Valor do item: preço unitário × quantidade, com 2 casas. Não é gravado em coluna. */
    public BigDecimal calcularValorTotal() {
        return precoUnitario.multiply(BigDecimal.valueOf(quantidade)).setScale(2, RoundingMode.HALF_UP);
    }

    /** Pontos do item: pontos unitários × quantidade. Não é gravado em coluna. */
    public int calcularPontos() {
        return pontosUnitario * quantidade;
    }

    /** Verdadeiro nos itens trocados por pontos (preço e pontos unitários são 0). */
    public boolean ehRecompensa() {
        return recompensa != null;
    }

    public Integer getIdItemPedido() {
        return idItemPedido;
    }

    public void setIdItemPedido(Integer idItemPedido) {
        this.idItemPedido = idItemPedido;
    }

    public Pedido getPedido() {
        return pedido;
    }

    public void setPedido(Pedido pedido) {
        this.pedido = pedido;
    }

    public Produto getProduto() {
        return produto;
    }

    public void setProduto(Produto produto) {
        this.produto = produto;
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

    public Recompensa getRecompensa() {
        return recompensa;
    }

    public void setRecompensa(Recompensa recompensa) {
        this.recompensa = recompensa;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ItemPedido other)) return false;
        return idItemPedido != null && Objects.equals(idItemPedido, other.idItemPedido);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "ItemPedido{idItemPedido=" + idItemPedido + ", quantidade=" + quantidade
                + ", precoUnitario=" + precoUnitario + ", pontosUnitario=" + pontosUnitario + "}";
    }
}
