package kl.club.service.Model.Entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import kl.club.service.Model.enums.FormaPagamento;
import org.hibernate.annotations.BatchSize;
import kl.club.service.Model.enums.Modalidade;
import kl.club.service.Model.enums.StatusPedido;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "pedido")
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pedido")
    private Integer idPedido;

    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora;

    @Enumerated(EnumType.STRING)
    @Column(name = "modalidade", nullable = false)
    private Modalidade modalidade;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_pedido", nullable = false)
    private StatusPedido statusPedido;

    @Enumerated(EnumType.STRING)
    @Column(name = "forma_pagamento", nullable = false)
    private FormaPagamento formaPagamento;

    @Column(name = "valor_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorTotal;

    @Column(name = "pontos_gerados", nullable = false)
    private Integer pontosGerados;

    // Pontos gastos em recompensas. O saldo do cliente é pontos ganhos - pontos gastos
    @Column(name = "pontos_gastos", nullable = false)
    private Integer pontosGastos = 0;

    @Column(name = "observacoes", length = 500)
    private String observacoes;

    @ManyToOne()
    @JoinColumn(name = "fk_usuario")
    private Usuario usuario;

    // Itens sempre na ordem em que foram informados na criação
    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("idItemPedido ASC")
    private List<ItemPedido> itens = new ArrayList<>();

    // Carregados em lote: fazer JOIN FETCH de itens e combos na mesma consulta não é possível
    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("idPedidoCombo ASC")
    @BatchSize(size = 100)
    private List<PedidoCombo> combos = new ArrayList<>();

    public Pedido() {
    }

    public Pedido(Integer idPedido, LocalDateTime dataHora, Modalidade modalidade, StatusPedido statusPedido,
                  FormaPagamento formaPagamento, BigDecimal valorTotal, Integer pontosGerados,
                  String observacoes, Usuario usuario) {
        this.idPedido = idPedido;
        this.dataHora = dataHora;
        this.modalidade = modalidade;
        this.statusPedido = statusPedido;
        this.formaPagamento = formaPagamento;
        this.valorTotal = valorTotal;
        this.pontosGerados = pontosGerados;
        this.observacoes = observacoes;
        this.usuario = usuario;
    }

    @PrePersist
    void prePersist() {
        if (dataHora == null) {
            dataHora = LocalDateTime.now();
        }
    }

    public Integer getIdPedido() {
        return idPedido;
    }

    public void setIdPedido(Integer idPedido) {
        this.idPedido = idPedido;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public void setDataHora(LocalDateTime dataHora) {
        this.dataHora = dataHora;
    }

    public Modalidade getModalidade() {
        return modalidade;
    }

    public void setModalidade(Modalidade modalidade) {
        this.modalidade = modalidade;
    }

    public StatusPedido getStatusPedido() {
        return statusPedido;
    }

    public void setStatusPedido(StatusPedido statusPedido) {
        this.statusPedido = statusPedido;
    }

    public FormaPagamento getFormaPagamento() {
        return formaPagamento;
    }

    public void setFormaPagamento(FormaPagamento formaPagamento) {
        this.formaPagamento = formaPagamento;
    }

    public BigDecimal getValorTotal() {
        return valorTotal;
    }

    public void setValorTotal(BigDecimal valorTotal) {
        this.valorTotal = valorTotal;
    }

    public Integer getPontosGerados() {
        return pontosGerados;
    }

    public void setPontosGerados(Integer pontosGerados) {
        this.pontosGerados = pontosGerados;
    }

    public void adicionarCombo(PedidoCombo combo) {
        combo.setPedido(this);
        combos.add(combo);
    }

    public List<PedidoCombo> getCombos() {
        return combos;
    }

    public void setCombos(List<PedidoCombo> combos) {
        this.combos = combos;
    }

    public Integer getPontosGastos() {
        return pontosGastos;
    }

    public void setPontosGastos(Integer pontosGastos) {
        this.pontosGastos = pontosGastos;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public List<ItemPedido> getItens() {
        return itens;
    }

    public void setItens(List<ItemPedido> itens) {
        this.itens = itens;
    }

    /**
     * Acrescenta um item ao pedido, mantendo os dois lados da relação iguais antes do save.
     * Usado só na criação: os itens não mudam depois que o pedido é salvo.
     */
    public void adicionarItem(ItemPedido item) {
        item.setPedido(this);
        itens.add(item);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Pedido other)) return false;
        return idPedido != null && Objects.equals(idPedido, other.idPedido);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "Pedido{idPedido=" + idPedido + ", dataHora=" + dataHora + ", modalidade=" + modalidade
                + ", statusPedido=" + statusPedido + ", formaPagamento=" + formaPagamento
                + ", valorTotal=" + valorTotal + ", pontosGerados=" + pontosGerados
                + ", observacoes='" + observacoes + "'}";
    }
}
