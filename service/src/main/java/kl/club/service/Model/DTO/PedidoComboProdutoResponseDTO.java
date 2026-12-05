package kl.club.service.Model.DTO;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Produto de um combo vendido")
public record PedidoComboProdutoResponseDTO(

        @Schema(description = "ID do produto", example = "18")
        Integer idProduto,
        @Schema(description = "Nome atual do produto", example = "Bauru")
        String nome,
        @Schema(description = "Unidades do produto em 1 combo", example = "1")
        Integer quantidade
) {
}
