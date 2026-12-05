package kl.club.service.Model.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;
@Schema(description = "Combo vendido no pedido, com os dados da hora da compra")
public record PedidoComboResponseDTO(

        @Schema(description = "ID do combo", example = "1")
        Integer idCombo,
        @Schema(description = "Nome do combo na hora da compra", example = "Combo Lanche e Suco")
        String nome,
        @Schema(description = "Quantidade de combos", example = "1")
        Integer quantidade,
        @Schema(description = "Preço unitário na hora da compra, em reais", example = "20.0")
        BigDecimal precoUnitario,
        @Schema(description = "Pontos por unidade na hora da compra", example = "22")
        Integer pontosUnitario,
        @Schema(description = "Preço unitário vezes a quantidade, em reais", example = "20.0")
        BigDecimal valorTotal,
        @Schema(description = "Produtos de 1 combo, como era na compra")
        List<PedidoComboProdutoResponseDTO> produtos
) {
}
