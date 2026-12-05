package kl.club.service.Service.Provider;

import kl.club.service.Model.Entity.Categoria;
import kl.club.service.Model.Entity.ItemPedido;
import kl.club.service.Model.Entity.Pedido;
import kl.club.service.Model.Entity.Produto;
import kl.club.service.Model.Entity.Usuario;
import kl.club.service.Model.enums.FormaPagamento;
import kl.club.service.Model.enums.Modalidade;
import kl.club.service.Model.enums.StatusPedido;
import kl.club.service.Repository.PedidoRepository.ComboVendido;
import kl.club.service.Repository.PedidoRepository.ProdutoVendido;
import kl.club.service.Repository.PedidoRepository.ResumoPeriodo;
import kl.club.service.Repository.PedidoRepository.TotalFormaPagamento;
import org.junit.jupiter.params.provider.Arguments;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.stream.Stream;

/** Dados de teste da DashboardService: projeções, fábricas e fontes de @MethodSource. */
public final class DashboardProvider {

    private DashboardProvider() {
    }

    // ----- Fábricas de dados -----

    public static ResumoPeriodo resumo(Long quantidade, String faturamento, Long clientesCadastrados,
                                       Long pedidosSemCliente) {
        BigDecimal valor = faturamento == null ? null : new BigDecimal(faturamento);
        return new ResumoPeriodo() {
            public Long getQuantidade() { return quantidade; }
            public BigDecimal getFaturamento() { return valor; }
            public Long getClientesCadastrados() { return clientesCadastrados; }
            public Long getPedidosSemCliente() { return pedidosSemCliente; }
        };
    }

    public static TotalFormaPagamento totalForma(FormaPagamento forma, String valorTotal) {
        BigDecimal valor = new BigDecimal(valorTotal);
        return new TotalFormaPagamento() {
            public FormaPagamento getFormaPagamento() { return forma; }
            public BigDecimal getValorTotal() { return valor; }
        };
    }

    public static ComboVendido comboVendido(Integer idCombo, String nome, Long quantidade) {
        return new ComboVendido() {
            public Integer getIdCombo() { return idCombo; }
            public String getNome() { return nome; }
            public String getImagem() { return null; }
            public Long getQuantidadeVendida() { return quantidade; }
        };
    }

    public static ProdutoVendido produtoVendido(Integer idProduto, String nome, String imagem, Long quantidade) {
        return new ProdutoVendido() {
            public Integer getIdProduto() { return idProduto; }
            public String getNome() { return nome; }
            public String getImagem() { return imagem; }
            public Long getQuantidadeVendida() { return quantidade; }
        };
    }

    /** Pedido de R$ 25,00 e 26 pontos com um item de 2 unidades; usuario pode ser null. */
    public static Pedido pedido(Integer id, StatusPedido status, Usuario usuario) {
        Pedido pedido = new Pedido(id, LocalDateTime.now(), Modalidade.LOCAL, status, FormaPagamento.PIX,
                new BigDecimal("25.00"), 26, null, usuario);
        Categoria categoria = new Categoria();
        categoria.setIdCategoria(1);
        Produto produto = new Produto();
        produto.setIdProduto(1);
        produto.setCategoria(categoria);
        produto.setNome("Suco de Laranja");
        pedido.adicionarItem(new ItemPedido(id * 10, pedido, produto, 2, new BigDecimal("12.50"), 13));
        return pedido;
    }

    public static Usuario usuario(Integer id, String nome) {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(id);
        usuario.setNome(nome);
        return usuario;
    }

    // ----- Fontes de @MethodSource -----

    /** quantidade de hoje, quantidade de ontem → variação esperada. */
    public static Stream<Arguments> variacoes() {
        return Stream.of(
                Arguments.of(10L, 8L, new BigDecimal("25.0")),
                Arguments.of(1L, 3L, new BigDecimal("-66.7")),
                Arguments.of(8L, 8L, new BigDecimal("0.0")),
                Arguments.of(0L, 4L, new BigDecimal("-100.0"))
        );
    }

    /** valores por forma de pagamento → percentuais esperados (sobre o valor). */
    public static Stream<Arguments> percentuaisPagamento() {
        return Stream.of(
                Arguments.of(new String[]{"30.00", "70.00"}, new String[]{"30.0", "70.0"}),
                Arguments.of(new String[]{"1.00", "1.00", "1.00"}, new String[]{"33.3", "33.3", "33.3"}),
                Arguments.of(new String[]{"2.00", "1.00"}, new String[]{"66.7", "33.3"})
        );
    }

    /** pagina, tamanho */
    public static Stream<Arguments> paginacoesInvalidas() {
        return Stream.of(
                Arguments.of(0, 10),
                Arguments.of(-1, 10),
                Arguments.of(1, 0),
                Arguments.of(1, 51)
        );
    }
}
