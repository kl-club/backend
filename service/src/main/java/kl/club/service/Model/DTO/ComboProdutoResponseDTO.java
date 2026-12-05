package kl.club.service.Model.DTO;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Produto que compõe o combo, com os dados atuais")
public record ComboProdutoResponseDTO(

        @Schema(description = "Produto")
        ProdutoResponseDTO produto,
        @Schema(description = "Unidades do produto em 1 combo", example = "1")
        Integer quantidade
) {
}
