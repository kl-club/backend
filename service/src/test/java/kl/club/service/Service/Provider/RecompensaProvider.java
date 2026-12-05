package kl.club.service.Service.Provider;

import kl.club.service.Model.DTO.RecompensaAtivoRequestDTO;
import kl.club.service.Model.DTO.RecompensaRequestDTO;
import kl.club.service.Model.Entity.Categoria;
import kl.club.service.Model.Entity.Produto;
import kl.club.service.Model.Entity.Recompensa;

import java.math.BigDecimal;
import java.util.stream.Stream;

/** Dados de teste da RecompensaService: fábricas de entidades/DTOs e fontes de @MethodSource. */
public final class RecompensaProvider {

    private RecompensaProvider() {
    }

    // ----- Fábricas de dados -----

    /** Produto 18: Bauru, R$ 9,50, 10 pontos, disponível, da categoria Lanches. */
    public static Produto produto(Integer id) {
        Produto produto = new Produto();
        produto.setIdProduto(id);
        produto.setCategoria(new Categoria(1, "Lanches", true));
        produto.setNome("Bauru");
        produto.setPreco(new BigDecimal("9.50"));
        produto.setPontuacao(10);
        produto.setDisponibilidade(true);
        return produto;
    }

    public static Recompensa recompensa(Integer id, Integer idProduto, Integer pontos, Boolean ativo) {
        return new Recompensa(id, produto(idProduto), pontos, ativo);
    }

    public static RecompensaRequestDTO request(Integer idProduto, Integer pontos) {
        return new RecompensaRequestDTO(idProduto, pontos);
    }

    public static RecompensaAtivoRequestDTO ativo(Boolean valor) {
        return new RecompensaAtivoRequestDTO(valor);
    }

    // ----- Fontes de @MethodSource -----

    public static Stream<Boolean> valoresAtivo() {
        return Stream.of(true, false);
    }
}
