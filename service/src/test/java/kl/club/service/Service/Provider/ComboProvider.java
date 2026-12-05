package kl.club.service.Service.Provider;

import kl.club.service.Model.DTO.ComboAtivoRequestDTO;
import kl.club.service.Model.DTO.ComboProdutoRequestDTO;
import kl.club.service.Model.DTO.ComboRequestDTO;
import kl.club.service.Model.Entity.Categoria;
import kl.club.service.Model.Entity.Combo;
import kl.club.service.Model.Entity.ComboProduto;
import kl.club.service.Model.Entity.Produto;
import org.junit.jupiter.params.provider.Arguments;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

/** Dados de teste da ComboService: fábricas de entidades/DTOs e fontes de @MethodSource. */
public final class ComboProvider {

    private ComboProvider() {
    }

    // ----- Fábricas de dados -----

    public static Categoria categoria() {
        return new Categoria(13, "Combos", true);
    }

    public static Produto produto(Integer id, Boolean disponivel) {
        Produto produto = new Produto();
        produto.setIdProduto(id);
        produto.setCategoria(categoria());
        produto.setNome("Produto " + id);
        produto.setPreco(new BigDecimal("10.00"));
        produto.setPontuacao(10);
        produto.setDisponibilidade(disponivel);
        return produto;
    }

    public static ComboProdutoRequestDTO item(Integer idProduto, Integer quantidade) {
        return new ComboProdutoRequestDTO(idProduto, quantidade);
    }

    public static ComboRequestDTO request(ComboProdutoRequestDTO... produtos) {
        return new ComboRequestDTO("Combo Lanche", 13, new BigDecimal("20.00"), 22, null, null, List.of(produtos));
    }

    /** Combo ativo com os produtos informados, 1 unidade de cada. */
    public static Combo combo(Integer id, Produto... produtos) {
        Combo combo = new Combo();
        combo.setIdCombo(id);
        combo.setNome("Combo Lanche");
        combo.setCategoria(categoria());
        combo.setPreco(new BigDecimal("20.00"));
        combo.setPontuacao(22);
        combo.setAtivo(true);
        for (Produto produto : produtos) {
            ComboProduto item = new ComboProduto();
            item.setProduto(produto);
            item.setQuantidade(1);
            combo.adicionarProduto(item);
        }
        return combo;
    }

    public static ComboAtivoRequestDTO ativo(Boolean valor) {
        return new ComboAtivoRequestDTO(valor);
    }

    // ----- Fontes de @MethodSource -----

    /** Composições recusadas: produto repetido e menos de 2 unidades. */
    public static Stream<Arguments> composicoesInvalidas() {
        return Stream.of(
                Arguments.of(request(item(1, 1), item(1, 2))),
                Arguments.of(request(item(1, 1)))
        );
    }
}
