package kl.club.service.Model.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;
@Schema(description = "Combo de produtos")
public record ComboResponseDTO(

        @Schema(description = "ID do combo", example = "1")
        Integer idCombo,
        @Schema(description = "Nome do combo", example = "Combo Lanche e Suco")
        String nome,
        @Schema(description = "Descrição; pode vir null", example = "Bauru com suco de maracujá.")
        String descricao,
        @Schema(description = "URL da imagem; pode vir null")
        String imagem,
        @Schema(description = "Categoria do combo")
        CategoriaResponseDTO categoria,
        @Schema(description = "Preço em reais", example = "20.0")
        BigDecimal preco,
        @Schema(description = "Pontos que o cliente ganha por unidade", example = "22")
        Integer pontuacao,
        @Schema(description = "Status definido pelo admin", example = "true")
        Boolean ativo,
        @Schema(description = "true se o combo pode ser vendido: ativo e com todos os produtos disponíveis", example = "true")
        Boolean disponivel,
        @Schema(description = "Produtos do combo")
        List<ComboProdutoResponseDTO> produtos
) {
}
