package kl.club.service.Model.DTO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import kl.club.service.Model.enums.FormaPagamento;
import kl.club.service.Model.enums.Modalidade;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Corpo do POST /pedidos. Não recebe preço, total, pontos, status nem data:
 * esses valores são sempre calculados pelo back-end.
 */
@Schema(description = "Dados para criar um pedido. Preço, total, pontos, status e data são calculados pela API")
public record PedidoRequestDTO(

        @Schema(description = "ID do cliente (opcional). Sem cliente, o pedido não gera pontos", example = "1")
        Integer idUsuario,

        @Schema(description = "Comer no local ou retirar", example = "LOCAL")
        @NotNull(message = "A modalidade é obrigatória")
        Modalidade modalidade,

        @Schema(description = "Forma de pagamento. DINHEIRO nasce PENDENTE; as demais, PAGO", example = "PIX")
        @NotNull(message = "A forma de pagamento é obrigatória")
        FormaPagamento formaPagamento,

        @Schema(description = "Observações do cliente (opcional), até 500 caracteres", example = "Sem orégano, por favor.")
        @Size(max = 500, message = "As observações devem ter no máximo 500 caracteres")
        String observacoes,

        @Schema(description = "Até 50 itens pagos, cada produto uma única vez. Pode ser vazio se houver combos ou recompensas")
        @Size(max = 50, message = "O pedido deve ter no máximo 50 itens")
        List<@NotNull(message = "O item é obrigatório") @Valid ItemPedidoRequestDTO> itens,

        @Schema(description = "Até 50 recompensas trocadas por pontos, cada recompensa uma única vez (opcional). Exige o cliente (idUsuario) e saldo suficiente. Saem de graça e não geram pontos")
        @Size(max = 50, message = "O pedido deve ter no máximo 50 recompensas")
        List<@NotNull(message = "A recompensa é obrigatória") @Valid ItemRecompensaRequestDTO> recompensas,

        @Schema(description = "Até 50 combos, cada um uma única vez (opcional). O pedido precisa ter ao menos um item, um combo ou uma recompensa")
        @Size(max = 50, message = "O pedido deve ter no máximo 50 combos")
        List<@NotNull(message = "O combo é obrigatório") @Valid ItemComboRequestDTO> combos
) {
}
