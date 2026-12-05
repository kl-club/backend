package kl.club.service.Model.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Dados para cadastro e atualização de recompensas")
public record RecompensaRequestDTO(

        @Schema(description = "ID do produto que será dado como recompensa. Cada produto tem no máximo uma recompensa",
                example = "18")
        @NotNull(message = "O produto é obrigatório")
        Integer idProduto,

        @Schema(description = "Pontos que o cliente gasta para levar 1 unidade, de 1 a 100000", example = "20")
        @NotNull(message = "Os pontos necessários são obrigatórios")
        @Min(value = 1, message = "Os pontos necessários devem ser no mínimo 1")
        @Max(value = 100000, message = "Os pontos necessários devem ser no máximo 100000")
        Integer pontosNecessarios

) {}
