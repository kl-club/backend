package kl.club.service.Service.Provider;

import kl.club.service.Model.DTO.HistoricoFiltroDTO;
import kl.club.service.Model.DTO.ItemComboRequestDTO;
import kl.club.service.Model.DTO.ItemPedidoRequestDTO;
import kl.club.service.Model.DTO.ItemRecompensaRequestDTO;
import kl.club.service.Model.DTO.PedidoRequestDTO;
import kl.club.service.Model.Entity.Combo;
import kl.club.service.Model.Entity.ComboProduto;
import kl.club.service.Model.Entity.Pedido;
import kl.club.service.Model.Entity.Produto;
import kl.club.service.Model.Entity.Recompensa;
import kl.club.service.Model.Entity.Usuario;
import kl.club.service.Model.enums.FormaPagamento;
import kl.club.service.Model.enums.Modalidade;
import kl.club.service.Model.enums.StatusPedido;
import org.junit.jupiter.params.provider.Arguments;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Stream;

/** Dados de teste da PedidoService: fábricas de entidades/DTOs e fontes de @MethodSource. */
public final class PedidoProvider {

    private PedidoProvider() {
    }

    // ----- Fábricas de dados -----

    public static Produto produto(Integer id, String nome, String preco, Integer pontuacao, Boolean disponivel) {
        Produto produto = new Produto();
        produto.setIdProduto(id);
        produto.setNome(nome);
        produto.setPreco(new BigDecimal(preco));
        produto.setPontuacao(pontuacao);
        produto.setDisponibilidade(disponivel);
        return produto;
    }

    /** Produto 1: Suco de Laranja, R$ 12,50, 13 pontos, disponível. */
    public static Produto produtoDisponivel() {
        return produto(1, "Suco de Laranja", "12.50", 13, true);
    }

    /** Produto 3: Suco de Cupuaçu, indisponível. */
    public static Produto produtoIndisponivel() {
        return produto(3, "Suco de Cupuaçu", "14.00", 14, false);
    }

    public static Usuario usuario(Integer id) {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(id);
        usuario.setNome("Cliente Teste");
        usuario.setTelefone("11900000000");
        return usuario;
    }

    /** Pedido sem itens, de hoje, LOCAL/PIX, R$ 10,00 e 10 pontos. */
    public static Pedido pedidoComStatus(Integer id, StatusPedido status) {
        Pedido pedido = new Pedido();
        pedido.setIdPedido(id);
        pedido.setStatusPedido(status);
        pedido.setModalidade(Modalidade.LOCAL);
        pedido.setFormaPagamento(FormaPagamento.PIX);
        pedido.setValorTotal(new BigDecimal("10.00"));
        pedido.setPontosGerados(10);
        pedido.setDataHora(LocalDateTime.now(ZoneId.of("America/Sao_Paulo")));
        return pedido;
    }

    public static ItemPedidoRequestDTO item(Integer idProduto, Integer quantidade) {
        return new ItemPedidoRequestDTO(idProduto, quantidade);
    }

    public static PedidoRequestDTO request(Integer idUsuario, FormaPagamento formaPagamento, String observacoes,
                                           ItemPedidoRequestDTO... itens) {
        return new PedidoRequestDTO(idUsuario, Modalidade.LOCAL, formaPagamento, observacoes, List.of(itens), null, null);
    }

    public static ItemRecompensaRequestDTO itemRecompensa(Integer idRecompensa, Integer quantidade) {
        return new ItemRecompensaRequestDTO(idRecompensa, quantidade);
    }

    /** Pedido com itens pagos (pode ser lista vazia) e recompensas. */
    public static PedidoRequestDTO requestComRecompensas(Integer idUsuario, FormaPagamento formaPagamento,
                                                         List<ItemPedidoRequestDTO> itens,
                                                         ItemRecompensaRequestDTO... recompensas) {
        return new PedidoRequestDTO(idUsuario, Modalidade.LOCAL, formaPagamento, null, itens, List.of(recompensas), null);
    }

    public static ItemComboRequestDTO itemCombo(Integer idCombo, Integer quantidade) {
        return new ItemComboRequestDTO(idCombo, quantidade);
    }

    /** Pedido com itens avulsos (pode ser lista vazia) e combos. */
    public static PedidoRequestDTO requestComCombos(Integer idUsuario, FormaPagamento formaPagamento,
                                                    List<ItemPedidoRequestDTO> itens, ItemComboRequestDTO... combos) {
        return new PedidoRequestDTO(idUsuario, Modalidade.LOCAL, formaPagamento, null, itens, null, List.of(combos));
    }

    /** Combo ativo, com o preço e os pontos informados, sem produtos. */
    public static Combo combo(Integer id, String preco, Integer pontos, Boolean ativo) {
        Combo combo = new Combo();
        combo.setIdCombo(id);
        combo.setNome("Combo " + id);
        combo.setPreco(new BigDecimal(preco));
        combo.setPontuacao(pontos);
        combo.setAtivo(ativo);
        return combo;
    }

    public static Combo comboCom(Combo combo, Produto produto, Integer quantidade) {
        ComboProduto item = new ComboProduto();
        item.setProduto(produto);
        item.setQuantidade(quantidade);
        combo.adicionarProduto(item);
        return combo;
    }

    /** Recompensa de um produto: ativa, ou não, com o custo em pontos informado. */
    public static Recompensa recompensa(Integer id, Produto produto, Integer pontos, Boolean ativo) {
        return new Recompensa(id, produto, pontos, ativo);
    }

    public static HistoricoFiltroDTO filtroHistorico(String nomeUsuario, LocalDate dataInicio, LocalDate dataFim,
                                                     String ordenarPor, String direcao,
                                                     Integer pagina, Integer tamanho) {
        return new HistoricoFiltroDTO(null, nomeUsuario, dataInicio, dataFim, null, ordenarPor, direcao,
                pagina, tamanho);
    }

    // ----- Fontes de @MethodSource -----

    /** Forma de pagamento → status com que o pedido nasce. */
    public static Stream<Arguments> statusInicialPorFormaPagamento() {
        return Stream.of(
                Arguments.of(FormaPagamento.DINHEIRO, StatusPedido.PENDENTE),
                Arguments.of(FormaPagamento.PIX, StatusPedido.PAGO),
                Arguments.of(FormaPagamento.CREDITO, StatusPedido.PAGO),
                Arguments.of(FormaPagamento.DEBITO, StatusPedido.PAGO),
                Arguments.of(FormaPagamento.VOUCHER, StatusPedido.PAGO)
        );
    }

    /** Status atual → próximo status ao avançar. */
    public static Stream<Arguments> transicoesValidas() {
        return Stream.of(
                Arguments.of(StatusPedido.PENDENTE, StatusPedido.EM_PREPARO),
                Arguments.of(StatusPedido.PAGO, StatusPedido.EM_PREPARO),
                Arguments.of(StatusPedido.EM_PREPARO, StatusPedido.PRONTO_PARA_RETIRADA),
                Arguments.of(StatusPedido.PRONTO_PARA_RETIRADA, StatusPedido.CONCLUIDO)
        );
    }

    public static Stream<Arguments> statusCancelaveis() {
        return Stream.of(
                Arguments.of(StatusPedido.PENDENTE),
                Arguments.of(StatusPedido.PAGO)
        );
    }

    public static Stream<Arguments> statusNaoCancelaveis() {
        return Stream.of(
                Arguments.of(StatusPedido.EM_PREPARO),
                Arguments.of(StatusPedido.PRONTO_PARA_RETIRADA),
                Arguments.of(StatusPedido.CONCLUIDO)
        );
    }

    /** direcao do filtro → direção esperada na ordenação por valor (sem direcao: DESC). */
    public static Stream<Arguments> direcoesOrdenacao() {
        return Stream.of(
                Arguments.of("asc", Sort.Direction.ASC),
                Arguments.of("desc", Sort.Direction.DESC),
                Arguments.of(null, Sort.Direction.DESC)
        );
    }

    /** pagina, tamanho */
    public static Stream<Arguments> paginacoesValidas() {
        return Stream.of(
                Arguments.of(1, 1),
                Arguments.of(1, 50),
                Arguments.of(3, 20)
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
