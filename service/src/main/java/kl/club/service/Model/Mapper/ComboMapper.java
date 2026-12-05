package kl.club.service.Model.Mapper;

import kl.club.service.Model.DTO.ComboProdutoResponseDTO;
import kl.club.service.Model.DTO.ComboRequestDTO;
import kl.club.service.Model.DTO.ComboResponseDTO;
import kl.club.service.Model.DTO.PedidoComboProdutoResponseDTO;
import kl.club.service.Model.DTO.PedidoComboResponseDTO;
import kl.club.service.Model.Entity.Categoria;
import kl.club.service.Model.Entity.Combo;
import kl.club.service.Model.Entity.ComboProduto;
import kl.club.service.Model.Entity.PedidoCombo;
import kl.club.service.Model.Entity.PedidoComboProduto;

import java.util.List;

public final class ComboMapper {

    private ComboMapper() {
    }

    public static ComboResponseDTO toResponse(Combo combo) {

        List<ComboProdutoResponseDTO> produtos = combo.getProdutos()
                .stream()
                .map(item -> new ComboProdutoResponseDTO(ProdutoMapper.toResponse(item.getProduto()), item.getQuantidade()))
                .toList();

        return new ComboResponseDTO(
                combo.getIdCombo(),
                combo.getNome(),
                combo.getDescricao(),
                combo.getImagem(),
                CategoriaMapper.toResponse(combo.getCategoria()),
                combo.getPreco(),
                combo.getPontuacao(),
                combo.getAtivo(),
                combo.estaDisponivel(),
                produtos);
    }

    public static List<ComboResponseDTO> toResponse(List<Combo> combos) {
        return combos.stream().map(ComboMapper::toResponse).toList();
    }

    /** Copia os dados do cadastro. Os produtos são montados pelo service. */
    public static Combo toEntity(ComboRequestDTO dto, Categoria categoria) {
        Combo combo = new Combo();
        copiar(dto, categoria, combo);
        return combo;
    }

    public static void copiar(ComboRequestDTO dto, Categoria categoria, Combo combo) {
        combo.setNome(dto.nome());
        combo.setCategoria(categoria);
        combo.setPreco(dto.preco());
        combo.setPontuacao(dto.pontuacao());
        combo.setDescricao(dto.descricao());
        combo.setImagem(dto.imagem());
    }

    /** Combo vendido: copia nome, preço, pontos e composição atuais, para o pedido não mudar depois. */
    public static PedidoCombo toPedidoCombo(Combo combo, Integer quantidade) {

        PedidoCombo vendido = new PedidoCombo();
        vendido.setCombo(combo);
        vendido.setNome(combo.getNome());
        vendido.setQuantidade(quantidade);
        vendido.setPrecoUnitario(combo.getPreco());
        vendido.setPontosUnitario(combo.getPontuacao());

        for (ComboProduto item : combo.getProdutos()) {
            PedidoComboProduto copia = new PedidoComboProduto();
            copia.setProduto(item.getProduto());
            copia.setQuantidade(item.getQuantidade());
            vendido.adicionarProduto(copia);
        }

        return vendido;
    }

    public static PedidoComboResponseDTO toPedidoComboResponse(PedidoCombo vendido) {

        List<PedidoComboProdutoResponseDTO> produtos = vendido.getProdutos()
                .stream()
                .map(item -> new PedidoComboProdutoResponseDTO(
                        item.getProduto().getIdProduto(), item.getProduto().getNome(), item.getQuantidade()))
                .toList();

        return new PedidoComboResponseDTO(
                vendido.getCombo().getIdCombo(),
                vendido.getNome(),
                vendido.getQuantidade(),
                vendido.getPrecoUnitario(),
                vendido.getPontosUnitario(),
                vendido.calcularValorTotal(),
                produtos);
    }
}
