package kl.club.service.Model.Mapper;

import kl.club.service.Model.DTO.ItemPedidoResponseDTO;
import kl.club.service.Model.DTO.PedidoItemResponseDTO;
import kl.club.service.Model.DTO.PedidoItemResumoResponseDTO;
import kl.club.service.Model.Entity.ItemPedido;
import kl.club.service.Model.Entity.Produto;
import kl.club.service.Model.Entity.Recompensa;

import java.math.BigDecimal;

public final class ItemPedidoMapper {

    private ItemPedidoMapper() {
    }

    /** Formato usado pelas rotas de /usuarios. */
    public static ItemPedidoResponseDTO toResponse(ItemPedido item) {

        return new ItemPedidoResponseDTO(
                item.getIdItemPedido(),
                item.getQuantidade(),
                item.getPrecoUnitario(),
                item.getPontosUnitario(),
                ProdutoMapper.toResumoResponse(item.getProduto()),
                item.ehRecompensa()
        );
    }

    /** Formato usado pelas rotas de /pedidos. */
    public static PedidoItemResponseDTO toPedidoItemResponse(ItemPedido item) {

        return new PedidoItemResponseDTO(
                item.getProduto().getIdProduto(),
                item.getProduto().getNome(),
                item.getQuantidade(),
                item.getPrecoUnitario(),
                item.calcularValorTotal(),
                item.ehRecompensa()
        );
    }

    /** Formato da tabela do dashboard e do histórico. */
    public static PedidoItemResumoResponseDTO toPedidoItemResumoResponse(ItemPedido item) {

        return new PedidoItemResumoResponseDTO(
                item.getProduto().getNome(),
                item.getQuantidade(),
                item.ehRecompensa()
        );
    }

    /**
     * Cria o item copiando o preço e a pontuação atuais do produto. Assim, o pedido
     * não muda se o produto mudar de preço ou pontuação depois.
     */
    public static ItemPedido toEntity(Produto produto, Integer quantidade) {

        ItemPedido item = new ItemPedido();

        item.setProduto(produto);
        item.setQuantidade(quantidade);
        item.setPrecoUnitario(produto.getPreco());
        item.setPontosUnitario(produto.getPontuacao());

        return item;
    }

    /**
     * Cria o item de uma recompensa trocada por pontos: sai de graça (preço 0) e não gera pontos.
     * O custo em pontos fica no pedido (pontos_gastos), calculado pelo service.
     */
    public static ItemPedido toRecompensaEntity(Recompensa recompensa, Integer quantidade) {

        ItemPedido item = new ItemPedido();

        item.setProduto(recompensa.getProduto());
        item.setRecompensa(recompensa);
        item.setQuantidade(quantidade);
        item.setPrecoUnitario(BigDecimal.ZERO.setScale(2));
        item.setPontosUnitario(0);

        return item;
    }
}
