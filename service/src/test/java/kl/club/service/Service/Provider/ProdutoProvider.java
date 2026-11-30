package kl.club.service.Service.Provider;

import kl.club.service.Model.DTO.ProdutoDisponibilidadeRequestDTO;
import kl.club.service.Model.DTO.ProdutoRequestDTO;
import kl.club.service.Model.Entity.Categoria;
import kl.club.service.Model.Entity.Produto;

import java.math.BigDecimal;
import java.util.stream.Stream;

/** Dados de teste da ProdutoService: fábricas de entidades/DTOs e fontes de @MethodSource. */
public final class ProdutoProvider {

    private ProdutoProvider() {
    }

    // ----- Fábricas de dados -----

    public static Categoria categoria(Integer id, Boolean ativo) {
        return new Categoria(id, "Bebidas", ativo);
    }

    public static Produto produto(Integer id, Categoria categoria, Boolean disponivel) {
        Produto produto = new Produto();
        produto.setIdProduto(id);
        produto.setCategoria(categoria);
        produto.setNome("Suco de Laranja");
        produto.setDescricao("Suco natural");
        produto.setIngredientes("Laranja");
        produto.setPreco(new BigDecimal("12.50"));
        produto.setPontuacao(13);
        produto.setImagem("suco.jpg");
        produto.setDisponibilidade(disponivel);
        return produto;
    }

    public static ProdutoRequestDTO request(Integer idCategoria, String nome) {
        return new ProdutoRequestDTO(
                idCategoria,
                nome,
                "Descrição nova",
                "Ingredientes novos",
                new BigDecimal("9.50"),
                10,
                "novo.jpg");
    }

    public static ProdutoDisponibilidadeRequestDTO disponibilidade(Boolean valor) {
        return new ProdutoDisponibilidadeRequestDTO(valor);
    }

    // ----- Fontes de @MethodSource -----

    public static Stream<Boolean> valoresDisponibilidade() {
        return Stream.of(true, false);
    }

    /** Combinações de filtros: {categoria, disponibilidade}. */
    public static Stream<org.junit.jupiter.params.provider.Arguments> filtrosListagem() {
        return Stream.of(
                org.junit.jupiter.params.provider.Arguments.of(null, null),
                org.junit.jupiter.params.provider.Arguments.of(1, null),
                org.junit.jupiter.params.provider.Arguments.of(null, true),
                org.junit.jupiter.params.provider.Arguments.of(1, false));
    }
}
