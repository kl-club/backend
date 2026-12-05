package kl.club.service.Model.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Recompensa trocada por pontos no pedido")
public record ItemRecompensaRequestDTO(

        @Schema(description = "ID da recompensa. Precisa existir, estar ativa e com o produto disponível", example = "2")
        @NotNull(message = "A recompensa é obrigatória")
        Integer idRecompensa,

        @Schema(description = "Quantidade, de 1 a 99", example = "1")
        @NotNull(message = "A quantidade é obrigatória")
        @Min(value = 1, message = "A quantidade deve ser no mínimo 1")
        @Max(value = 99, message = "A quantidade deve ser no máximo 99")
        Integer quantidade
) {
}
