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

import java.util.Objects;

@Entity
@Table(name = "pedido_combo_produto")
public class PedidoComboProduto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pedido_combo_produto")
    private Integer idPedidoComboProduto;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "fk_pedido_combo", nullable = false)
    private PedidoCombo pedidoCombo;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "fk_produto", nullable = false)
    private Produto produto;

    @Column(name = "quantidade", nullable = false)
    private Integer quantidade;

    public PedidoComboProduto() {
    }

    public Integer getIdPedidoComboProduto() {
        return idPedidoComboProduto;
    }

    public void setIdPedidoComboProduto(Integer idPedidoComboProduto) {
        this.idPedidoComboProduto = idPedidoComboProduto;
    }

    public PedidoCombo getPedidoCombo() {
        return pedidoCombo;
    }

    public void setPedidoCombo(PedidoCombo pedidoCombo) {
        this.pedidoCombo = pedidoCombo;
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PedidoComboProduto other)) return false;
        return idPedidoComboProduto != null && Objects.equals(idPedidoComboProduto, other.idPedidoComboProduto);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
