package kl.club.service.Service;

import kl.club.service.Model.DTO.DashboardKpisResponseDTO;
import kl.club.service.Model.DTO.DashboardPagamentosResponseDTO;
import kl.club.service.Model.DTO.DashboardProdutosResponseDTO;
import kl.club.service.Model.DTO.FormaPagamentoResumoResponseDTO;
import kl.club.service.Model.DTO.PaginaResponseDTO;
import kl.club.service.Model.DTO.PedidoDashboardResponseDTO;
import kl.club.service.Model.DTO.ProdutoVendidoResponseDTO;
import kl.club.service.Model.Entity.Pedido;
import kl.club.service.Model.Mapper.PedidoMapper;
import kl.club.service.Model.enums.PeriodoDashboard;
import kl.club.service.Repository.PedidoRepository;
import kl.club.service.Model.enums.TipoRanking;
import kl.club.service.Repository.PedidoRepository.ComboVendido;
import kl.club.service.Repository.PedidoRepository.ProdutoVendido;
import kl.club.service.Repository.PedidoRepository.ResumoPeriodo;
import kl.club.service.Repository.PedidoRepository.TotalFormaPagamento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Números do dashboard. Pedidos CANCELADO ficam fora dos KPIs, da distribuição de pagamentos
 * e do ranking de produtos, mas aparecem na tabela de pedidos. Pedidos PENDENTE entram em tudo.
 * <p>
 * Períodos (horário de São Paulo): HOJE, ONTEM, SEMANA (segunda até hoje), MES e ANO (do início até hoje).
 * Comparação: HOJE com ontem inteiro; ONTEM com anteontem inteiro; SEMANA, MES e ANO com os mesmos dias
 * do período anterior (semana, mês e ano anteriores), para comparar o mesmo tanto de tempo.
 */
@Service
public class DashboardService {

    private static final int TAMANHO_RANKING = 5;
    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    private final PedidoRepository pedidoRepository;

    public DashboardService(PedidoRepository pedidoRepository) {
        this.pedidoRepository = pedidoRepository;
    }

    @Transactional(readOnly = true)
    public DashboardKpisResponseDTO calcularKpis(PeriodoDashboard periodo) {

        Intervalos intervalos = intervalos(periodo, LocalDate.now(PedidoService.FUSO));
        Intervalo atual = intervalos.atual();
        Intervalo anterior = intervalos.anterior();

        ResumoPeriodo resumoAtual = pedidoRepository.resumirPeriodo(atual.inicio(), atual.fim());
        ResumoPeriodo resumoAnterior = pedidoRepository.resumirPeriodo(anterior.inicio(), anterior.fim());

        long quantidade = resumoAtual.getQuantidade();
        long quantidadeAnterior = resumoAnterior.getQuantidade();
        BigDecimal faturamento = valorOuZero(resumoAtual.getFaturamento());
        BigDecimal faturamentoAnterior = valorOuZero(resumoAnterior.getFaturamento());

        BigDecimal variacao = variacaoPercentual(BigDecimal.valueOf(quantidade), BigDecimal.valueOf(quantidadeAnterior));
        BigDecimal ticket = ticketMedio(faturamento, quantidade);
        BigDecimal ticketAnterior = ticketMedio(faturamentoAnterior, quantidadeAnterior);

        long pedidosSemCliente = resumoAtual.getPedidosSemCliente() == null ? 0 : resumoAtual.getPedidosSemCliente();
        // Cada cliente cadastrado conta uma vez; cada pedido sem cliente conta 1
        long clientesAtendidos = resumoAtual.getClientesCadastrados() + pedidosSemCliente;

        return new DashboardKpisResponseDTO(
                periodo,
                faturamento,
                quantidade,
                variacao,
                ticket,
                ticketAnterior,
                clientesAtendidos,
                quantidadeAnterior == 0 ? null : faturamentoAnterior,
                variacaoPercentual(faturamento, faturamentoAnterior),
                ticket == null ? null : variacaoPercentual(ticket, ticketAnterior)
        );
    }

    /** Todos os pedidos do período, inclusive cancelados, dos mais recentes para os mais antigos. */
    @Transactional(readOnly = true)
    public PaginaResponseDTO<PedidoDashboardResponseDTO> listarPedidos(PeriodoDashboard periodo,
                                                                       Integer pagina, Integer tamanho) {

        PedidoService.validarPaginacao(pagina, tamanho);

        Intervalo atual = intervalo(periodo);
        Sort maisRecentesPrimeiro = Sort.by(Sort.Direction.DESC, "dataHora", "idPedido");

        // Reaproveita a consulta do histórico, só com o filtro de data
        Page<Pedido> paginaPedidos = pedidoRepository.buscarHistorico(null, null, atual.inicio(), atual.fim(), null,
                PageRequest.of(pagina - 1, tamanho, maisRecentesPrimeiro));

        List<Integer> idsPedidos = paginaPedidos.getContent().stream().map(Pedido::getIdPedido).toList();
        if (!idsPedidos.isEmpty()) {
            pedidoRepository.buscarPedidosComItens(idsPedidos);
        }

        List<PedidoDashboardResponseDTO> conteudo = paginaPedidos.getContent()
                .stream()
                .map(PedidoMapper::toDashboardResponse)
                .toList();

        return new PaginaResponseDTO<>(conteudo, pagina, tamanho,
                paginaPedidos.getTotalElements(), paginaPedidos.getTotalPages());
    }

    /** Valor e percentual (sobre o valor, não sobre a quantidade) de cada forma de pagamento usada. */
    @Transactional(readOnly = true)
    public DashboardPagamentosResponseDTO calcularPagamentos(PeriodoDashboard periodo) {

        Intervalo atual = intervalo(periodo);
        List<TotalFormaPagamento> totais = pedidoRepository.somarPorFormaPagamento(atual.inicio(), atual.fim());

        BigDecimal faturamento = totais.stream()
                .map(TotalFormaPagamento::getValorTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        List<FormaPagamentoResumoResponseDTO> formas = totais.stream()
                .map(total -> new FormaPagamentoResumoResponseDTO(
                        total.getFormaPagamento(),
                        total.getValorTotal(),
                        total.getValorTotal().multiply(CEM).divide(faturamento, 1, RoundingMode.HALF_UP)))
                .toList();

        return new DashboardPagamentosResponseDTO(periodo, faturamento, formas);
    }

    /** Os 5 produtos com mais unidades vendidas no período, com desempate pelo nome. */
    @Transactional(readOnly = true)
    public DashboardProdutosResponseDTO listarMaisVendidos(PeriodoDashboard periodo) {

        Intervalo atual = intervalo(periodo);
        // Os primeiros de cada lista bastam: nada fora deles entra nos primeiros do conjunto
        PageRequest limite = PageRequest.of(0, TAMANHO_RANKING);
        List<Vendido> ranking = new ArrayList<>();

        for (ProdutoVendido produto : pedidoRepository.buscarMaisVendidos(atual.inicio(), atual.fim(), limite)) {
            ranking.add(new Vendido(TipoRanking.PRODUTO, produto.getIdProduto(), produto.getNome(),
                    produto.getImagem(), produto.getQuantidadeVendida()));
        }
        for (ComboVendido combo : pedidoRepository.buscarCombosMaisVendidos(atual.inicio(), atual.fim(), limite)) {
            ranking.add(new Vendido(TipoRanking.COMBO, combo.getIdCombo(), combo.getNome(),
                    combo.getImagem(), combo.getQuantidadeVendida()));
        }

        // Ordenação estável: com um tipo só, vale a ordem do banco (quantidade e nome)
        Collator nomes = Collator.getInstance(Locale.forLanguageTag("pt-BR"));
        nomes.setStrength(Collator.PRIMARY);
        ranking.sort(Comparator.comparing(Vendido::quantidade, Comparator.reverseOrder())
                .thenComparing(Vendido::nome, nomes::compare));

        List<ProdutoVendidoResponseDTO> produtos = new ArrayList<>();
        for (int i = 0; i < Math.min(ranking.size(), TAMANHO_RANKING); i++) {
            Vendido vendido = ranking.get(i);
            boolean ehCombo = vendido.tipo() == TipoRanking.COMBO;
            produtos.add(new ProdutoVendidoResponseDTO(
                    i + 1,
                    ehCombo ? null : vendido.id(),
                    vendido.nome(),
                    vendido.imagem(),
                    vendido.quantidade(),
                    vendido.tipo(),
                    ehCombo ? vendido.id() : null
            ));
        }

        return new DashboardProdutosResponseDTO(periodo, produtos);
    }

    private record Vendido(TipoRanking tipo, Integer id, String nome, String imagem, Long quantidade) {
    }

    private Intervalo intervalo(PeriodoDashboard periodo) {
        return intervalos(periodo, LocalDate.now(PedidoService.FUSO)).atual();
    }

    /**
     * Intervalo do período e o do período anterior, dado o dia de hoje. O período corrente vai até o fim de hoje
     * (como o HOJE sempre foi); o anterior de SEMANA, MES e ANO tem os mesmos dias decorridos, limitado ao fim
     * do período anterior (ex.: 31/03 compara com todo fevereiro).
     */
    static Intervalos intervalos(PeriodoDashboard periodo, LocalDate hoje) {
        LocalDateTime amanha = hoje.plusDays(1).atStartOfDay();
        return switch (periodo) {
            case HOJE -> new Intervalos(
                    new Intervalo(hoje.atStartOfDay(), amanha),
                    new Intervalo(hoje.minusDays(1).atStartOfDay(), hoje.atStartOfDay()));
            case ONTEM -> new Intervalos(
                    new Intervalo(hoje.minusDays(1).atStartOfDay(), hoje.atStartOfDay()),
                    new Intervalo(hoje.minusDays(2).atStartOfDay(), hoje.minusDays(1).atStartOfDay()));
            case SEMANA -> corrente(hoje.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY)),
                    hoje, java.time.temporal.ChronoUnit.WEEKS);
            case MES -> corrente(hoje.withDayOfMonth(1), hoje, java.time.temporal.ChronoUnit.MONTHS);
            case ANO -> corrente(hoje.withDayOfYear(1), hoje, java.time.temporal.ChronoUnit.YEARS);
        };
    }

    private static Intervalos corrente(LocalDate inicio, LocalDate hoje, java.time.temporal.ChronoUnit unidade) {
        LocalDateTime fim = hoje.plusDays(1).atStartOfDay();
        long decorridos = java.time.temporal.ChronoUnit.DAYS.between(inicio, hoje) + 1;
        LocalDateTime inicioAnterior = inicio.minus(1, unidade).atStartOfDay();
        LocalDateTime fimAnterior = inicioAnterior.plusDays(decorridos);
        if (fimAnterior.isAfter(inicio.atStartOfDay())) {
            fimAnterior = inicio.atStartOfDay();
        }
        return new Intervalos(new Intervalo(inicio.atStartOfDay(), fim), new Intervalo(inicioAnterior, fimAnterior));
    }

    /** (atual - anterior) × 100 / anterior, com 1 casa e HALF_UP; null quando o anterior é zero. */
    private static BigDecimal variacaoPercentual(BigDecimal atual, BigDecimal anterior) {
        if (anterior == null || anterior.signum() == 0) {
            return null;
        }
        return atual.subtract(anterior).multiply(CEM).divide(anterior, 1, RoundingMode.HALF_UP);
    }

    private static BigDecimal ticketMedio(BigDecimal faturamento, long quantidade) {
        return quantidade == 0 ? null : faturamento.divide(BigDecimal.valueOf(quantidade), 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal valorOuZero(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO.setScale(2) : valor;
    }

    /** Intervalo [inicio, fim) no horário de São Paulo. */
    record Intervalo(LocalDateTime inicio, LocalDateTime fim) {
    }

    /** O período consultado e o período com o qual ele é comparado. */
    record Intervalos(Intervalo atual, Intervalo anterior) {
    }
}
