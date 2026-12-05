package kl.club.service.Model.DTO;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Recompensa que o cliente pode trocar por pontos, com os dados atuais do produto")
public record RecompensaResponseDTO(

        @Schema(description = "ID da recompensa", example = "2")
        Integer idRecompensa,

        @Schema(description = "Produto dado como recompensa")
        ProdutoResponseDTO produto,

        @Schema(description = "Pontos que o cliente gasta para levar 1 unidade", example = "20")
        Integer pontosNecessarios,

        @Schema(description = "Status da recompensa. Só recompensa ativa pode ser trocada", example = "true")
        Boolean ativo

) {}
