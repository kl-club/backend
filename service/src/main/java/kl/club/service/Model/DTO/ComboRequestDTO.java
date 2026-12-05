package kl.club.service.Model.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
@Schema(description = "Dados para cadastro e atualização de combos")
public record ComboRequestDTO(

        @Schema(description = "Nome do combo, único entre os combos", example = "Combo Lanche e Suco")
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres")
        String nome,

        @Schema(description = "ID da categoria do combo", example = "13")
        @NotNull(message = "A categoria é obrigatória")
        Integer idCategoria,

        @Schema(description = "Preço do combo em reais, maior que zero, com até 2 casas decimais", example = "20.00")
        @NotNull(message = "O preço é obrigatório")
        @Positive(message = "O preço deve ser maior que zero")
        @Digits(integer = 8, fraction = 2, message = "O preço deve ter no máximo 8 dígitos inteiros e 2 decimais")
        BigDecimal preco,

        @Schema(description = "Pontos que o cliente ganha por unidade do combo", example = "22")
        @NotNull(message = "A pontuação é obrigatória")
        @PositiveOrZero(message = "A pontuação não pode ser negativa")
        Integer pontuacao,

        @Schema(description = "Descrição do combo (opcional)", example = "Bauru com suco de maracujá.")
        @Size(max = 21845, message = "A descrição deve ter no máximo 21845 caracteres")
        String descricao,

        @Schema(description = "URL da imagem do combo (opcional)", example = "https://cdn.klclub.com.br/combos/lanche.jpg")
        @Size(max = 500, message = "A imagem deve ter no máximo 500 caracteres")
        String imagem,

        @Schema(description = "Produtos do combo: até 50, cada um uma única vez, somando pelo menos 2 unidades")
        @NotEmpty(message = "O combo deve ter produtos")
        @Size(max = 50, message = "O combo deve ter no máximo 50 produtos")
        List<@NotNull(message = "O produto é obrigatório") @Valid ComboProdutoRequestDTO> produtos
) {
}
