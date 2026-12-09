package kl.club.service.Model.DTO;

import kl.club.service.Model.enums.PeriodoDashboard;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * KPIs do período, comparados com o período anterior (ver DashboardService). Os campos de comparação
 * vêm null quando o período anterior não teve pedidos (ou, no ticket médio, quando o atual não teve).
 */
@Schema(description = "Indicadores do período. Pedidos CANCELADO ficam de fora")
public record DashboardKpisResponseDTO(
        @Schema(description = "Período consultado", example = "HOJE")
        PeriodoDashboard periodo,
        @Schema(description = "Soma do valor dos pedidos do período, em reais", example = "222.0")
        BigDecimal faturamento,
        @Schema(description = "Quantidade de pedidos do período", example = "9")
        Long quantidadePedidos,
        @Schema(description = "Variação percentual da quantidade sobre o período anterior; null quando ele não teve pedidos", example = "350.0")
        BigDecimal variacaoPedidos,
        @Schema(description = "Valor médio por pedido no período; null sem pedidos", example = "24.67")
        BigDecimal ticketMedio,
        @Schema(description = "Ticket médio do período anterior; null quando ele não teve pedidos", example = "31.5")
        BigDecimal ticketMedioAnterior,
        @Schema(description = "Clientes cadastrados distintos mais os pedidos sem cadastro do período", example = "8")
        Long clientesAtendidos,
        @Schema(description = "Faturamento do período anterior, em reais; null quando ele não teve pedidos", example = "180.0")
        BigDecimal faturamentoAnterior,
        @Schema(description = "Variação percentual do faturamento sobre o período anterior; null quando ele não teve faturamento", example = "23.3")
        BigDecimal variacaoFaturamento,
        @Schema(description = "Variação percentual do ticket médio sobre o período anterior; null quando um dos dois não teve pedidos", example = "-5.9")
        BigDecimal variacaoTicketMedio
) {
}
