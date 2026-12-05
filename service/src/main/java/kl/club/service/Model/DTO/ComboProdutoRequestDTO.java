package kl.club.service.Model.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
@Schema(description = "Produto que compõe o combo")
public record ComboProdutoRequestDTO(

        @Schema(description = "ID do produto. Precisa existir", example = "18")
        @NotNull(message = "O produto é obrigatório")
        Integer idProduto,

        @Schema(description = "Quantidade, de 1 a 99", example = "2")
        @NotNull(message = "A quantidade é obrigatória")
        @Min(value = 1, message = "A quantidade deve ser no mínimo 1")
        @Max(value = 99, message = "A quantidade deve ser no máximo 99")
        Integer quantidade
) {
}
