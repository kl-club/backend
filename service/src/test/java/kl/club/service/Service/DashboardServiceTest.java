package kl.club.service.Service;

import kl.club.service.Exception.ParametroInvalidoException;
import kl.club.service.Model.DTO.DashboardKpisResponseDTO;
import kl.club.service.Model.DTO.DashboardPagamentosResponseDTO;
import kl.club.service.Model.DTO.DashboardProdutosResponseDTO;
import kl.club.service.Model.enums.TipoRanking;
import kl.club.service.Model.DTO.PaginaResponseDTO;
import kl.club.service.Model.DTO.PedidoDashboardResponseDTO;
import kl.club.service.Model.Entity.Pedido;
import kl.club.service.Model.enums.FormaPagamento;
import kl.club.service.Model.enums.PeriodoDashboard;
import kl.club.service.Model.enums.StatusPedido;
import kl.club.service.Repository.PedidoRepository;
import kl.club.service.Service.Provider.DashboardProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    private static final String PROVIDER = "kl.club.service.Service.Provider.DashboardProvider#";

    @Mock
    private PedidoRepository pedidoRepository;
    @InjectMocks
    private DashboardService dashboardService;

    /** Início de hoje em São Paulo; o intervalo de hoje é [inicioHoje, inicioHoje + 1 dia). */
    private static LocalDateTime inicioHoje() {
        return LocalDate.now(PedidoService.FUSO).atStartOfDay();
    }

    @Nested
    @DisplayName("calcularKpis()")
    class calcularKpis {

        @Test
        @DisplayName("Deve consultar hoje [início do dia, +1 dia) e ontem [início de ontem, início de hoje)")
        void deveConsultarHojeEOntem() {
            // given
            LocalDateTime inicio = inicioHoje();
            Mockito.when(pedidoRepository.resumirPeriodo(inicio, inicio.plusDays(1)))
                    .thenReturn(DashboardProvider.resumo(1L, "10.00", 1L, 0L));
            Mockito.when(pedidoRepository.resumirPeriodo(inicio.minusDays(1), inicio))
                    .thenReturn(DashboardProvider.resumo(1L, "10.00", 1L, 0L));

            // when
            dashboardService.calcularKpis(PeriodoDashboard.HOJE);

            // then
            Mockito.verify(pedidoRepository, Mockito.times(1)).resumirPeriodo(inicio, inicio.plusDays(1));
            Mockito.verify(pedidoRepository, Mockito.times(1)).resumirPeriodo(inicio.minusDays(1), inicio);
        }

        @Test
        @DisplayName("Deve devolver o período, o faturamento e a quantidade do dia")
        void deveDevolverPeriodoFaturamentoEQuantidade() {
            // given
            Mockito.when(pedidoRepository.resumirPeriodo(ArgumentMatchers.any(), ArgumentMatchers.any()))
                    .thenReturn(DashboardProvider.resumo(8L, "100.00", 5L, 0L),
                            DashboardProvider.resumo(8L, "80.00", 5L, 0L));

            // when
            DashboardKpisResponseDTO resposta = dashboardService.calcularKpis(PeriodoDashboard.HOJE);

            // then
            Assertions.assertEquals(PeriodoDashboard.HOJE, resposta.periodo());
            Assertions.assertEquals(new BigDecimal("100.00"), resposta.faturamento());
            Assertions.assertEquals(8L, resposta.quantidadePedidos());
        }

        @ParameterizedTest
        @MethodSource(PROVIDER + "variacoes")
        @DisplayName("Deve calcular a variação (hoje - ontem) × 100 / ontem, com 1 casa e HALF_UP")
        void deveCalcularVariacao(long hoje, long ontem, BigDecimal esperada) {
            // given
            Mockito.when(pedidoRepository.resumirPeriodo(ArgumentMatchers.any(), ArgumentMatchers.any()))
                    .thenReturn(DashboardProvider.resumo(hoje, "10.00", 1L, 0L),
                            DashboardProvider.resumo(ontem, "10.00", 1L, 0L));

            // when
            DashboardKpisResponseDTO resposta = dashboardService.calcularKpis(PeriodoDashboard.HOJE);

            // then
            Assertions.assertEquals(esperada, resposta.variacaoPedidos());
        }

        @Test
        @DisplayName("Deve devolver variação null quando não houve pedidos ontem")
        void deveDevolverVariacaoNullSemPedidosOntem() {
            // given
            Mockito.when(pedidoRepository.resumirPeriodo(ArgumentMatchers.any(), ArgumentMatchers.any()))
                    .thenReturn(DashboardProvider.resumo(5L, "50.00", 1L, 0L),
                            DashboardProvider.resumo(0L, null, 0L, 0L));

            // when
            DashboardKpisResponseDTO resposta = dashboardService.calcularKpis(PeriodoDashboard.HOJE);

            // then
            Assertions.assertNull(resposta.variacaoPedidos());
        }

        @Test
        @DisplayName("Deve calcular o ticket médio de hoje e de ontem com 2 casas")
        void deveCalcularTicketMedio() {
            // given
            Mockito.when(pedidoRepository.resumirPeriodo(ArgumentMatchers.any(), ArgumentMatchers.any()))
                    .thenReturn(DashboardProvider.resumo(8L, "100.00", 5L, 0L),
                            DashboardProvider.resumo(3L, "10.00", 2L, 0L));

            // when
            DashboardKpisResponseDTO resposta = dashboardService.calcularKpis(PeriodoDashboard.HOJE);

            // then
            Assertions.assertEquals(new BigDecimal("12.50"), resposta.ticketMedio());
            Assertions.assertEquals(new BigDecimal("3.33"), resposta.ticketMedioAnterior());
        }

        @Test
        @DisplayName("Deve devolver ticket médio null e faturamento 0.00 quando não há pedidos hoje")
        void deveTratarDiaSemPedidos() {
            // given
            Mockito.when(pedidoRepository.resumirPeriodo(ArgumentMatchers.any(), ArgumentMatchers.any()))
                    .thenReturn(DashboardProvider.resumo(0L, null, 0L, null),
                            DashboardProvider.resumo(4L, "40.00", 3L, 0L));

            // when
            DashboardKpisResponseDTO resposta = dashboardService.calcularKpis(PeriodoDashboard.HOJE);

            // then
            Assertions.assertEquals(new BigDecimal("0.00"), resposta.faturamento());
            Assertions.assertEquals(0L, resposta.quantidadePedidos());
            Assertions.assertNull(resposta.ticketMedio());
            Assertions.assertEquals(new BigDecimal("-100.0"), resposta.variacaoPedidos());
        }

        @Test
        @DisplayName("Deve devolver ticket anterior null quando ontem não teve pedidos, mesmo com faturamento null")
        void deveTratarOntemSemPedidos() {
            // given
            Mockito.when(pedidoRepository.resumirPeriodo(ArgumentMatchers.any(), ArgumentMatchers.any()))
                    .thenReturn(DashboardProvider.resumo(2L, "20.00", 2L, 0L),
                            DashboardProvider.resumo(0L, null, 0L, null));

            // when
            DashboardKpisResponseDTO resposta = dashboardService.calcularKpis(PeriodoDashboard.HOJE);

            // then
            Assertions.assertNull(resposta.ticketMedioAnterior());
            Assertions.assertEquals(new BigDecimal("10.00"), resposta.ticketMedio());
        }

        @Test
        @DisplayName("Deve somar clientes cadastrados e pedidos sem cliente nos clientes atendidos")
        void deveSomarClientesAtendidos() {
            // given
            Mockito.when(pedidoRepository.resumirPeriodo(ArgumentMatchers.any(), ArgumentMatchers.any()))
                    .thenReturn(DashboardProvider.resumo(10L, "100.00", 4L, 3L),
                            DashboardProvider.resumo(1L, "10.00", 1L, 0L));

            // when
            DashboardKpisResponseDTO resposta = dashboardService.calcularKpis(PeriodoDashboard.HOJE);

            // then
            Assertions.assertEquals(7L, resposta.clientesAtendidos());
        }

        @Test
        @DisplayName("Deve contar pedidos sem cliente null como 0")
        void deveContarPedidosSemClienteNullComoZero() {
            // given
            Mockito.when(pedidoRepository.resumirPeriodo(ArgumentMatchers.any(), ArgumentMatchers.any()))
                    .thenReturn(DashboardProvider.resumo(4L, "40.00", 4L, null),
                            DashboardProvider.resumo(1L, "10.00", 1L, 0L));

            // when
            DashboardKpisResponseDTO resposta = dashboardService.calcularKpis(PeriodoDashboard.HOJE);

            // then
            Assertions.assertEquals(4L, resposta.clientesAtendidos());
        }
    }

    @Nested
    @DisplayName("listarPedidos()")
    class listarPedidos {

        @ParameterizedTest
        @MethodSource(PROVIDER + "paginacoesInvalidas")
        @DisplayName("Deve lançar ParametroInvalidoException sem consultar o repository")
        void deveLancarComPaginacaoInvalida(int pagina, int tamanho) {
            // when
            ParametroInvalidoException excecao = Assertions.assertThrows(
                    ParametroInvalidoException.class,
                    () -> dashboardService.listarPedidos(PeriodoDashboard.HOJE, pagina, tamanho));

            // then
            Assertions.assertEquals("PARAMETRO_INVALIDO", excecao.getCodigo());
            Mockito.verifyNoInteractions(pedidoRepository);
        }

        @Test
        @DisplayName("Deve buscar só com o filtro de datas, página - 1 e ordem DESC por dataHora e idPedido")
        void deveBuscarComFiltroDeDatasEOrdem() {
            // given
            LocalDateTime inicio = inicioHoje();
            Mockito.when(pedidoRepository.buscarHistorico(ArgumentMatchers.isNull(), ArgumentMatchers.isNull(),
                            ArgumentMatchers.eq(inicio), ArgumentMatchers.eq(inicio.plusDays(1)),
                            ArgumentMatchers.isNull(), ArgumentMatchers.any(Pageable.class)))
                    .thenReturn(Page.empty());

            // when
            dashboardService.listarPedidos(PeriodoDashboard.HOJE, 3, 20);

            // then
            ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
            Mockito.verify(pedidoRepository, Mockito.times(1)).buscarHistorico(ArgumentMatchers.isNull(),
                    ArgumentMatchers.isNull(), ArgumentMatchers.eq(inicio), ArgumentMatchers.eq(inicio.plusDays(1)),
                    ArgumentMatchers.isNull(), captor.capture());
            Assertions.assertEquals(2, captor.getValue().getPageNumber());
            Assertions.assertEquals(20, captor.getValue().getPageSize());
            Assertions.assertEquals(Sort.by(Sort.Direction.DESC, "dataHora", "idPedido"), captor.getValue().getSort());
        }

        @Test
        @DisplayName("Deve carregar os itens da página e devolver conteúdo, página, tamanho, total e total de páginas")
        void deveCarregarItensEMontarPagina() {
            // given
            Pedido pedido1 = DashboardProvider.pedido(2, StatusPedido.PAGO, DashboardProvider.usuario(1, "Maria"));
            Pedido pedido2 = DashboardProvider.pedido(1, StatusPedido.CANCELADO, null);
            Pageable pageable = PageRequest.of(0, 2);
            Mockito.when(pedidoRepository.buscarHistorico(ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(pedido1, pedido2), pageable, 5));

            // when
            PaginaResponseDTO<PedidoDashboardResponseDTO> resposta =
                    dashboardService.listarPedidos(PeriodoDashboard.HOJE, 1, 2);

            // then
            Mockito.verify(pedidoRepository, Mockito.times(1)).buscarPedidosComItens(List.of(2, 1));
            Assertions.assertEquals(2, resposta.conteudo().size());
            Assertions.assertEquals(1, resposta.pagina());
            Assertions.assertEquals(2, resposta.tamanho());
            Assertions.assertEquals(5L, resposta.total());
            Assertions.assertEquals(3, resposta.totalPaginas());
            PedidoDashboardResponseDTO primeiro = resposta.conteudo().get(0);
            Assertions.assertEquals(2, primeiro.idPedido());
            Assertions.assertEquals("Maria", primeiro.nomeUsuario());
            Assertions.assertEquals(new BigDecimal("25.00"), primeiro.valorTotal());
            Assertions.assertEquals(FormaPagamento.PIX, primeiro.formaPagamento());
            Assertions.assertEquals("Suco de Laranja", primeiro.itens().get(0).nome());
            Assertions.assertEquals(2, primeiro.itens().get(0).quantidade());
        }

        @Test
        @DisplayName("Deve incluir pedidos cancelados na tabela")
        void deveIncluirCancelados() {
            // given
            Pedido cancelado = DashboardProvider.pedido(1, StatusPedido.CANCELADO, null);
            Mockito.when(pedidoRepository.buscarHistorico(ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(cancelado), PageRequest.of(0, 10), 1));

            // when
            PaginaResponseDTO<PedidoDashboardResponseDTO> resposta =
                    dashboardService.listarPedidos(PeriodoDashboard.HOJE, 1, 10);

            // then
            Assertions.assertEquals(1, resposta.conteudo().size());
            Assertions.assertEquals(StatusPedido.CANCELADO, resposta.conteudo().get(0).statusPedido());
        }

        @Test
        @DisplayName("Deve não buscar itens quando a página está vazia")
        void deveNaoBuscarItensComPaginaVazia() {
            // given
            Mockito.when(pedidoRepository.buscarHistorico(ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any(Pageable.class)))
                    .thenReturn(Page.empty());

            // when
            PaginaResponseDTO<PedidoDashboardResponseDTO> resposta =
                    dashboardService.listarPedidos(PeriodoDashboard.HOJE, 1, 10);

            // then
            Assertions.assertTrue(resposta.conteudo().isEmpty());
            Assertions.assertEquals(0L, resposta.total());
            Mockito.verify(pedidoRepository, Mockito.times(0)).buscarPedidosComItens(ArgumentMatchers.anyList());
        }

        @Test
        @DisplayName("Deve devolver nome do cliente null no pedido sem cliente")
        void deveDevolverNomeNullSemCliente() {
            // given
            Pedido semCliente = DashboardProvider.pedido(1, StatusPedido.PAGO, null);
            Mockito.when(pedidoRepository.buscarHistorico(ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(semCliente), PageRequest.of(0, 10), 1));

            // when
            PaginaResponseDTO<PedidoDashboardResponseDTO> resposta =
                    dashboardService.listarPedidos(PeriodoDashboard.HOJE, 1, 10);

            // then
            Assertions.assertNull(resposta.conteudo().get(0).nomeUsuario());
        }
    }

    @Nested
    @DisplayName("calcularPagamentos()")
    class calcularPagamentos {

        @Test
        @DisplayName("Deve somar o faturamento das formas com 2 casas, mantendo a ordem do repository")
        void deveSomarFaturamentoMantendoOrdem() {
            // given
            LocalDateTime inicio = inicioHoje();
            Mockito.when(pedidoRepository.somarPorFormaPagamento(inicio, inicio.plusDays(1))).thenReturn(List.of(
                    DashboardProvider.totalForma(FormaPagamento.PIX, "70.00"),
                    DashboardProvider.totalForma(FormaPagamento.DINHEIRO, "30.00")));

            // when
            DashboardPagamentosResponseDTO resposta = dashboardService.calcularPagamentos(PeriodoDashboard.HOJE);

            // then
            Assertions.assertEquals(PeriodoDashboard.HOJE, resposta.periodo());
            Assertions.assertEquals(new BigDecimal("100.00"), resposta.faturamento());
            Assertions.assertEquals(2, resposta.formasPagamento().size());
            Assertions.assertEquals(FormaPagamento.PIX, resposta.formasPagamento().get(0).formaPagamento());
            Assertions.assertEquals(new BigDecimal("70.00"), resposta.formasPagamento().get(0).valorTotal());
            Assertions.assertEquals(FormaPagamento.DINHEIRO, resposta.formasPagamento().get(1).formaPagamento());
        }

        @ParameterizedTest
        @MethodSource(PROVIDER + "percentuaisPagamento")
        @DisplayName("Deve calcular o percentual sobre o valor, com 1 casa e HALF_UP")
        void deveCalcularPercentuais(String[] valores, String[] percentuais) {
            // given
            FormaPagamento[] formas = FormaPagamento.values();
            List<PedidoRepository.TotalFormaPagamento> totais = new java.util.ArrayList<>();
            for (int i = 0; i < valores.length; i++) {
                totais.add(DashboardProvider.totalForma(formas[i], valores[i]));
            }
            Mockito.when(pedidoRepository.somarPorFormaPagamento(ArgumentMatchers.any(), ArgumentMatchers.any()))
                    .thenReturn(totais);

            // when
            DashboardPagamentosResponseDTO resposta = dashboardService.calcularPagamentos(PeriodoDashboard.HOJE);

            // then
            Assertions.assertEquals(percentuais.length, resposta.formasPagamento().size());
            for (int i = 0; i < percentuais.length; i++) {
                Assertions.assertEquals(new BigDecimal(percentuais[i]), resposta.formasPagamento().get(i).percentual());
            }
        }

        @Test
        @DisplayName("Deve devolver faturamento 0.00 e lista vazia sem pedidos, sem dividir por zero")
        void deveTratarDiaSemPedidos() {
            // given
            Mockito.when(pedidoRepository.somarPorFormaPagamento(ArgumentMatchers.any(), ArgumentMatchers.any()))
                    .thenReturn(List.of());

            // when
            DashboardPagamentosResponseDTO resposta = dashboardService.calcularPagamentos(PeriodoDashboard.HOJE);

            // then
            Assertions.assertEquals(new BigDecimal("0.00"), resposta.faturamento());
            Assertions.assertTrue(resposta.formasPagamento().isEmpty());
        }
    }

    @Nested
    @DisplayName("listarMaisVendidos()")
    class listarMaisVendidos {

        @Test
        @DisplayName("Deve misturar produtos e combos por quantidade e nome, limitado a 5")
        void deveMisturarProdutosECombos() {
            // given
            Mockito.when(pedidoRepository.buscarMaisVendidos(ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any(Pageable.class)))
                    .thenReturn(List.of(
                            DashboardProvider.produtoVendido(1, "Bauru", null, 9L),
                            DashboardProvider.produtoVendido(2, "Suco", null, 4L),
                            DashboardProvider.produtoVendido(3, "Tapioca", null, 3L),
                            DashboardProvider.produtoVendido(4, "Vitamina", null, 1L)));
            Mockito.when(pedidoRepository.buscarCombosMaisVendidos(ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any(Pageable.class)))
                    .thenReturn(List.of(
                            DashboardProvider.comboVendido(1, "Combo Lanche", 5L),
                            DashboardProvider.comboVendido(2, "Açaí em Dobro", 4L)));

            // when
            DashboardProdutosResponseDTO resposta = dashboardService.listarMaisVendidos(PeriodoDashboard.HOJE);

            // then
            Assertions.assertEquals(List.of("Bauru", "Combo Lanche", "Açaí em Dobro", "Suco", "Tapioca"),
                    resposta.produtos().stream().map(produto -> produto.nome()).toList());
            Assertions.assertEquals(TipoRanking.COMBO, resposta.produtos().get(1).tipo());
            Assertions.assertEquals(1, resposta.produtos().get(1).idCombo());
            Assertions.assertNull(resposta.produtos().get(1).idProduto());
            Assertions.assertEquals(TipoRanking.PRODUTO, resposta.produtos().get(0).tipo());
            Assertions.assertNull(resposta.produtos().get(0).idCombo());
            Assertions.assertEquals(5, resposta.produtos().get(4).posicao());
        }

        @Test
        @DisplayName("Deve buscar com PageRequest.of(0, 5) no intervalo de hoje")
        void deveBuscarTop5DeHoje() {
            // given
            LocalDateTime inicio = inicioHoje();
            Mockito.when(pedidoRepository.buscarMaisVendidos(inicio, inicio.plusDays(1), PageRequest.of(0, 5)))
                    .thenReturn(List.of());

            // when
            dashboardService.listarMaisVendidos(PeriodoDashboard.HOJE);

            // then
            Mockito.verify(pedidoRepository, Mockito.times(1))
                    .buscarMaisVendidos(inicio, inicio.plusDays(1), PageRequest.of(0, 5));
        }

        @Test
        @DisplayName("Deve numerar a posição de 1 a n na ordem do repository, com os dados do produto")
        void deveNumerarPosicoes() {
            // given
            Mockito.when(pedidoRepository.buscarMaisVendidos(ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any(Pageable.class)))
                    .thenReturn(List.of(
                            DashboardProvider.produtoVendido(4, "Açaí", "acai.png", 12L),
                            DashboardProvider.produtoVendido(2, "Bauru", null, 9L),
                            DashboardProvider.produtoVendido(7, "Suco", "suco.png", 9L)));

            // when
            DashboardProdutosResponseDTO resposta = dashboardService.listarMaisVendidos(PeriodoDashboard.HOJE);

            // then
            Assertions.assertEquals(PeriodoDashboard.HOJE, resposta.periodo());
            Assertions.assertEquals(3, resposta.produtos().size());
            Assertions.assertEquals(1, resposta.produtos().get(0).posicao());
            Assertions.assertEquals(4, resposta.produtos().get(0).idProduto());
            Assertions.assertEquals("Açaí", resposta.produtos().get(0).nome());
            Assertions.assertEquals("acai.png", resposta.produtos().get(0).imagem());
            Assertions.assertEquals(12L, resposta.produtos().get(0).quantidadeVendida());
            Assertions.assertEquals(2, resposta.produtos().get(1).posicao());
            Assertions.assertNull(resposta.produtos().get(1).imagem());
            Assertions.assertEquals(3, resposta.produtos().get(2).posicao());
            Assertions.assertEquals("Suco", resposta.produtos().get(2).nome());
        }

        @Test
        @DisplayName("Deve devolver lista vazia quando não há vendas")
        void deveDevolverListaVazia() {
            // given
            Mockito.when(pedidoRepository.buscarMaisVendidos(ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any(Pageable.class)))
                    .thenReturn(List.of());

            // when
            DashboardProdutosResponseDTO resposta = dashboardService.listarMaisVendidos(PeriodoDashboard.HOJE);

            // then
            Assertions.assertTrue(resposta.produtos().isEmpty());
        }
    }

    @Nested
    @DisplayName("intervalos()")
    class intervalos {

        private final LocalDate quarta = LocalDate.of(2026, 12, 9);

        private void conferir(DashboardService.Intervalos esperado, DashboardService.Intervalos real) {
            Assertions.assertEquals(esperado.atual(), real.atual());
            Assertions.assertEquals(esperado.anterior(), real.anterior());
        }

        private DashboardService.Intervalos de(String inicioAtual, String fimAtual, String inicioAnterior, String fimAnterior) {
            return new DashboardService.Intervalos(
                    new DashboardService.Intervalo(LocalDate.parse(inicioAtual).atStartOfDay(), LocalDate.parse(fimAtual).atStartOfDay()),
                    new DashboardService.Intervalo(LocalDate.parse(inicioAnterior).atStartOfDay(), LocalDate.parse(fimAnterior).atStartOfDay()));
        }

        @Test
        @DisplayName("HOJE: o dia, comparado com ontem inteiro")
        void hoje() {
            conferir(de("2026-12-09", "2026-12-10", "2026-12-08", "2026-12-09"),
                    DashboardService.intervalos(PeriodoDashboard.HOJE, quarta));
        }

        @Test
        @DisplayName("ONTEM: o dia anterior inteiro, comparado com anteontem")
        void ontem() {
            conferir(de("2026-12-08", "2026-12-09", "2026-12-07", "2026-12-08"),
                    DashboardService.intervalos(PeriodoDashboard.ONTEM, quarta));
        }

        @Test
        @DisplayName("SEMANA: da segunda até hoje, comparada com os mesmos dias da semana anterior")
        void semana() {
            conferir(de("2026-12-07", "2026-12-10", "2026-11-30", "2026-12-03"),
                    DashboardService.intervalos(PeriodoDashboard.SEMANA, quarta));
        }

        @Test
        @DisplayName("SEMANA: na própria segunda-feira, só o dia de hoje")
        void semanaNaSegunda() {
            conferir(de("2026-12-07", "2026-12-08", "2026-11-30", "2026-12-01"),
                    DashboardService.intervalos(PeriodoDashboard.SEMANA, LocalDate.of(2026, 12, 7)));
        }

        @Test
        @DisplayName("SEMANA: no domingo, a semana inteira")
        void semanaNoDomingo() {
            conferir(de("2026-12-07", "2026-12-14", "2026-11-30", "2026-12-07"),
                    DashboardService.intervalos(PeriodoDashboard.SEMANA, LocalDate.of(2026, 12, 13)));
        }

        @Test
        @DisplayName("MES: do dia 1 até hoje, comparado com os mesmos dias do mês anterior")
        void mes() {
            conferir(de("2026-12-01", "2026-12-10", "2026-11-01", "2026-11-10"),
                    DashboardService.intervalos(PeriodoDashboard.MES, quarta));
        }

        @Test
        @DisplayName("MES: o anterior nunca passa do fim do mês anterior (31/03 compara com todo fevereiro)")
        void mesLimitadoAoMesAnterior() {
            conferir(de("2026-03-01", "2026-04-01", "2026-02-01", "2026-03-01"),
                    DashboardService.intervalos(PeriodoDashboard.MES, LocalDate.of(2026, 3, 31)));
        }

        @Test
        @DisplayName("ANO: de 1º de janeiro até hoje, comparado com o mesmo trecho do ano anterior")
        void ano() {
            conferir(de("2026-01-01", "2026-12-10", "2025-01-01", "2025-12-10"),
                    DashboardService.intervalos(PeriodoDashboard.ANO, quarta));
        }

        @Test
        @DisplayName("ANO: em 31/12 de um ano bissexto, o anterior para no fim do ano anterior (365 dias)")
        void anoLimitadoAoAnoAnterior() {
            conferir(de("2028-01-01", "2029-01-01", "2027-01-01", "2028-01-01"),
                    DashboardService.intervalos(PeriodoDashboard.ANO, LocalDate.of(2028, 12, 31)));
        }
    }

    @Nested
    @DisplayName("calcularKpis() por período e comparação")
    class calcularKpisComparacao {

        @Test
        @DisplayName("Deve consultar o intervalo e o anterior do período pedido (ONTEM)")
        void deveConsultarOntemEAnteontem() {
            // given
            LocalDateTime hoje = inicioHoje();
            Mockito.when(pedidoRepository.resumirPeriodo(ArgumentMatchers.any(), ArgumentMatchers.any()))
                    .thenReturn(DashboardProvider.resumo(1L, "10.00", 1L, 0L));

            // when
            DashboardKpisResponseDTO resposta = dashboardService.calcularKpis(PeriodoDashboard.ONTEM);

            // then
            Assertions.assertEquals(PeriodoDashboard.ONTEM, resposta.periodo());
            Mockito.verify(pedidoRepository).resumirPeriodo(hoje.minusDays(1), hoje);
            Mockito.verify(pedidoRepository).resumirPeriodo(hoje.minusDays(2), hoje.minusDays(1));
        }

        @Test
        @DisplayName("Deve devolver o faturamento anterior e as variações de faturamento e de ticket médio")
        void deveDevolverComparacao() {
            // given: atual 8 pedidos, R$ 100,00 (ticket 12,50); anterior 4 pedidos, R$ 80,00 (ticket 20,00)
            Mockito.when(pedidoRepository.resumirPeriodo(ArgumentMatchers.any(), ArgumentMatchers.any()))
                    .thenReturn(DashboardProvider.resumo(8L, "100.00", 5L, 0L),
                            DashboardProvider.resumo(4L, "80.00", 3L, 0L));

            // when
            DashboardKpisResponseDTO resposta = dashboardService.calcularKpis(PeriodoDashboard.SEMANA);

            // then
            Assertions.assertEquals(new BigDecimal("80.00"), resposta.faturamentoAnterior());
            Assertions.assertEquals(new BigDecimal("25.0"), resposta.variacaoFaturamento());
            Assertions.assertEquals(new BigDecimal("-37.5"), resposta.variacaoTicketMedio());
            Assertions.assertEquals(new BigDecimal("100.0"), resposta.variacaoPedidos());
        }

        @Test
        @DisplayName("Deve devolver a comparação null quando o período anterior não teve pedidos")
        void deveDevolverComparacaoNulaSemAnterior() {
            // given
            Mockito.when(pedidoRepository.resumirPeriodo(ArgumentMatchers.any(), ArgumentMatchers.any()))
                    .thenReturn(DashboardProvider.resumo(3L, "30.00", 2L, 0L),
                            DashboardProvider.resumo(0L, null, 0L, null));

            // when
            DashboardKpisResponseDTO resposta = dashboardService.calcularKpis(PeriodoDashboard.MES);

            // then
            Assertions.assertNull(resposta.faturamentoAnterior());
            Assertions.assertNull(resposta.variacaoFaturamento());
            Assertions.assertNull(resposta.variacaoTicketMedio());
            Assertions.assertNull(resposta.variacaoPedidos());
        }

        @Test
        @DisplayName("Deve devolver a variação do ticket médio null quando o período atual não teve pedidos")
        void deveDevolverVariacaoTicketNulaSemAtual() {
            // given
            Mockito.when(pedidoRepository.resumirPeriodo(ArgumentMatchers.any(), ArgumentMatchers.any()))
                    .thenReturn(DashboardProvider.resumo(0L, null, 0L, null),
                            DashboardProvider.resumo(4L, "80.00", 3L, 0L));

            // when
            DashboardKpisResponseDTO resposta = dashboardService.calcularKpis(PeriodoDashboard.ANO);

            // then
            Assertions.assertNull(resposta.variacaoTicketMedio());
            Assertions.assertEquals(new BigDecimal("-100.0"), resposta.variacaoFaturamento());
        }
    }
}
