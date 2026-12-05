package kl.club.service.Service;

import kl.club.service.Exception.ComboIndisponivelException;
import kl.club.service.Exception.ComboInvalidoException;
import kl.club.service.Exception.ComboNaoEncontradoException;
import kl.club.service.Exception.ParametroInvalidoException;
import kl.club.service.Exception.PedidoNaoEncontradoException;
import kl.club.service.Exception.PontosInsuficientesException;
import kl.club.service.Exception.ProdutoIndisponivelException;
import kl.club.service.Exception.RecompensaIndisponivelException;
import kl.club.service.Exception.RecompensaNaoEncontradaException;
import kl.club.service.Exception.RecompensaSemClienteException;
import kl.club.service.Exception.ProdutoNaoEncontradoException;
import kl.club.service.Exception.ProdutoRepetidoException;
import kl.club.service.Exception.TransicaoStatusInvalidaException;
import kl.club.service.Exception.UsuarioNaoEncontradoException;
import kl.club.service.Model.DTO.PaginaResponseDTO;
import kl.club.service.Model.DTO.PedidoHistoricoResponseDTO;
import kl.club.service.Model.DTO.PedidoRequestDTO;
import kl.club.service.Model.DTO.PedidoResponseDTO;
import kl.club.service.Model.Entity.Combo;
import kl.club.service.Model.Entity.ItemPedido;
import kl.club.service.Model.Entity.Pedido;
import kl.club.service.Model.Entity.Produto;
import kl.club.service.Model.Entity.Recompensa;
import kl.club.service.Model.Entity.Usuario;
import kl.club.service.Model.enums.FormaPagamento;
import kl.club.service.Model.enums.StatusPedido;
import kl.club.service.Repository.ComboRepository;
import kl.club.service.Repository.PedidoRepository;
import kl.club.service.Repository.ProdutoRepository;
import kl.club.service.Repository.RecompensaRepository;
import kl.club.service.Repository.UsuarioRepository;
import kl.club.service.Service.Provider.PedidoProvider;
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
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    private static final String PROVIDER = "kl.club.service.Service.Provider.PedidoProvider#";

    @Mock
    private PedidoRepository pedidoRepository;
    @Mock
    private ProdutoRepository produtoRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private RecompensaRepository recompensaRepository;
    @Mock
    private ComboRepository comboRepository;
    @InjectMocks
    private PedidoService pedidoService;


    @Nested
    @DisplayName("criar()")
    class criar {

        @Test
        @DisplayName("Deve criar pedido sem cliente com 0 pontos")
        void deveCriarPedidoSemClienteComZeroPontos() {
            // given
            PedidoRequestDTO request = PedidoProvider.request(null, FormaPagamento.PIX, null,
                    PedidoProvider.item(1, 2));

            // when
            Mockito.when(produtoRepository.findAllById(List.of(1)))
                    .thenReturn(List.of(PedidoProvider.produtoDisponivel()));
            Mockito.when(pedidoRepository.save(ArgumentMatchers.any(Pedido.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            PedidoResponseDTO resultado = pedidoService.criar(request);

            // then
            Assertions.assertEquals(0, resultado.pontosGerados());
            Assertions.assertNull(resultado.usuario());
            Assertions.assertEquals(new BigDecimal("25.00"), resultado.valorTotal());

            Mockito.verify(
                    usuarioRepository,
                    Mockito.times(0)
            ).findById(ArgumentMatchers.any());
        }

        @Test
        @DisplayName("Deve criar pedido com cliente somando total e pontos dos itens")
        void deveCriarPedidoComClienteECalcularTotalEPontos() {
            // given
            Usuario usuario = PedidoProvider.usuario(7);
            Produto tapioca = PedidoProvider.produto(2, "Tapioca de Presunto e Queijo", "9.90", 10, true);
            PedidoRequestDTO request = PedidoProvider.request(7, FormaPagamento.CREDITO, null,
                    PedidoProvider.item(1, 2), PedidoProvider.item(2, 3));

            // when
            Mockito.when(usuarioRepository.findById(7))
                    .thenReturn(Optional.of(usuario));
            Mockito.when(produtoRepository.findAllById(List.of(1, 2)))
                    .thenReturn(List.of(PedidoProvider.produtoDisponivel(), tapioca));
            Mockito.when(pedidoRepository.save(ArgumentMatchers.any(Pedido.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            PedidoResponseDTO resultado = pedidoService.criar(request);

            // then: 2 × 12.50 + 3 × 9.90 = 54.70 e 2 × 13 + 3 × 10 = 56
            Assertions.assertEquals(new BigDecimal("54.70"), resultado.valorTotal());
            Assertions.assertEquals(56, resultado.pontosGerados());
            Assertions.assertEquals(7, resultado.usuario().idUsuario());
            Assertions.assertEquals(2, resultado.itens().size());

            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(1)
            ).save(ArgumentMatchers.any(Pedido.class));
        }

        @Test
        @DisplayName("Deve copiar o preço e a pontuação do produto para o item")
        void deveCopiarPrecoEPontuacaoDoProdutoParaOItem() {
            // given
            PedidoRequestDTO request = PedidoProvider.request(null, FormaPagamento.PIX, null,
                    PedidoProvider.item(1, 4));
            ArgumentCaptor<Pedido> captor = ArgumentCaptor.forClass(Pedido.class);

            // when
            Mockito.when(produtoRepository.findAllById(List.of(1)))
                    .thenReturn(List.of(PedidoProvider.produtoDisponivel()));
            Mockito.when(pedidoRepository.save(ArgumentMatchers.any(Pedido.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            pedidoService.criar(request);

            // then
            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(1)
            ).save(captor.capture());

            Pedido pedidoSalvo = captor.getValue();
            ItemPedido item = pedidoSalvo.getItens().get(0);

            Assertions.assertEquals(new BigDecimal("12.50"), item.getPrecoUnitario());
            Assertions.assertEquals(13, item.getPontosUnitario());
            Assertions.assertEquals(4, item.getQuantidade());
            Assertions.assertSame(pedidoSalvo, item.getPedido());
        }

        @ParameterizedTest(name = "{0} nasce {1}")
        @MethodSource(PROVIDER + "statusInicialPorFormaPagamento")
        @DisplayName("Deve definir o status inicial pela forma de pagamento")
        void deveDefinirStatusInicialPelaFormaDePagamento(FormaPagamento forma, StatusPedido statusEsperado) {
            // given
            PedidoRequestDTO request = PedidoProvider.request(null, forma, null, PedidoProvider.item(1, 1));

            // when
            Mockito.when(produtoRepository.findAllById(List.of(1)))
                    .thenReturn(List.of(PedidoProvider.produtoDisponivel()));
            Mockito.when(pedidoRepository.save(ArgumentMatchers.any(Pedido.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            PedidoResponseDTO resultado = pedidoService.criar(request);

            // then
            Assertions.assertEquals(statusEsperado, resultado.statusPedido());
        }

        @Test
        @DisplayName("Deve definir a data no fuso de São Paulo, sem nanossegundos")
        void deveDefinirDataNoFusoDeSaoPaulo() {
            // given
            PedidoRequestDTO request = PedidoProvider.request(null, FormaPagamento.PIX, null,
                    PedidoProvider.item(1, 1));
            LocalDateTime antes = LocalDateTime.now(PedidoService.FUSO).withNano(0);

            // when
            Mockito.when(produtoRepository.findAllById(List.of(1)))
                    .thenReturn(List.of(PedidoProvider.produtoDisponivel()));
            Mockito.when(pedidoRepository.save(ArgumentMatchers.any(Pedido.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            PedidoResponseDTO resultado = pedidoService.criar(request);
            LocalDateTime depois = LocalDateTime.now(PedidoService.FUSO);

            // then
            Assertions.assertEquals(0, resultado.dataHora().getNano());
            Assertions.assertFalse(resultado.dataHora().isBefore(antes));
            Assertions.assertFalse(resultado.dataHora().isAfter(depois));
        }

        @Test
        @DisplayName("Deve converter observação em branco para null")
        void deveConverterObservacaoEmBrancoParaNull() {
            // given
            PedidoRequestDTO request = PedidoProvider.request(null, FormaPagamento.PIX, "   ",
                    PedidoProvider.item(1, 1));

            // when
            Mockito.when(produtoRepository.findAllById(List.of(1)))
                    .thenReturn(List.of(PedidoProvider.produtoDisponivel()));
            Mockito.when(pedidoRepository.save(ArgumentMatchers.any(Pedido.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            PedidoResponseDTO resultado = pedidoService.criar(request);

            // then
            Assertions.assertNull(resultado.observacoes());
        }

        @Test
        @DisplayName("Deve lançar UsuarioNaoEncontradoException quando o cliente não existir")
        void deveLancarUsuarioNaoEncontrado() {
            // given
            PedidoRequestDTO request = PedidoProvider.request(99, FormaPagamento.PIX, null,
                    PedidoProvider.item(1, 1));

            // when
            Mockito.when(usuarioRepository.findById(99))
                    .thenReturn(Optional.empty());

            // then
            UsuarioNaoEncontradoException excecao = Assertions.assertThrows(
                    UsuarioNaoEncontradoException.class,
                    () -> pedidoService.criar(request)
            );

            Assertions.assertEquals("USUARIO_NAO_ENCONTRADO", excecao.getCodigo());

            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(0)
            ).save(ArgumentMatchers.any());
        }

        @Test
        @DisplayName("Deve lançar ProdutoRepetidoException antes de consultar os produtos")
        void deveLancarProdutoRepetido() {
            // given
            PedidoRequestDTO request = PedidoProvider.request(null, FormaPagamento.PIX, null,
                    PedidoProvider.item(1, 1), PedidoProvider.item(1, 2));

            // when / then
            ProdutoRepetidoException excecao = Assertions.assertThrows(
                    ProdutoRepetidoException.class,
                    () -> pedidoService.criar(request)
            );

            Assertions.assertEquals("PRODUTO_REPETIDO", excecao.getCodigo());

            Mockito.verify(
                    produtoRepository,
                    Mockito.times(0)
            ).findAllById(ArgumentMatchers.any());
            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(0)
            ).save(ArgumentMatchers.any());
        }

        @Test
        @DisplayName("Deve lançar ProdutoNaoEncontradoException quando um produto não existir")
        void deveLancarProdutoNaoEncontrado() {
            // given
            PedidoRequestDTO request = PedidoProvider.request(null, FormaPagamento.PIX, null,
                    PedidoProvider.item(1, 1), PedidoProvider.item(2, 1));

            // when
            Mockito.when(produtoRepository.findAllById(List.of(1, 2)))
                    .thenReturn(List.of(PedidoProvider.produtoDisponivel()));

            // then
            ProdutoNaoEncontradoException excecao = Assertions.assertThrows(
                    ProdutoNaoEncontradoException.class,
                    () -> pedidoService.criar(request)
            );

            Assertions.assertEquals("PRODUTO_NAO_ENCONTRADO", excecao.getCodigo());
            Assertions.assertEquals("Produto 2 não encontrado", excecao.getMessage());

            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(0)
            ).save(ArgumentMatchers.any());
        }

        @Test
        @DisplayName("Deve lançar ProdutoIndisponivelException quando um produto estiver indisponível")
        void deveLancarProdutoIndisponivel() {
            // given
            PedidoRequestDTO request = PedidoProvider.request(null, FormaPagamento.PIX, null,
                    PedidoProvider.item(3, 1));

            // when
            Mockito.when(produtoRepository.findAllById(List.of(3)))
                    .thenReturn(List.of(PedidoProvider.produtoIndisponivel()));

            // then
            ProdutoIndisponivelException excecao = Assertions.assertThrows(
                    ProdutoIndisponivelException.class,
                    () -> pedidoService.criar(request)
            );

            Assertions.assertEquals("PRODUTO_INDISPONIVEL", excecao.getCodigo());
            Assertions.assertEquals("O produto Suco de Cupuaçu está indisponível", excecao.getMessage());

            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(0)
            ).save(ArgumentMatchers.any());
        }
    }



    @Nested
    @DisplayName("criar() com recompensas")
    class criarComRecompensas {

        private final List<StatusPedido> statusSemPontos =
                List.of(StatusPedido.CANCELADO, StatusPedido.PENDENTE);

        private Recompensa sucoPor10Pontos() {
            return PedidoProvider.recompensa(1, PedidoProvider.produtoDisponivel(), 10, true);
        }

        private void saldoDoCliente(Integer idUsuario, long ganhos, long gastos) {
            Mockito.when(pedidoRepository.somarPontosPorUsuario(idUsuario, statusSemPontos)).thenReturn(ganhos);
            Mockito.when(pedidoRepository.somarPontosGastosPorUsuario(idUsuario, StatusPedido.CANCELADO))
                    .thenReturn(gastos);
        }

        private void salvarRetornandoOPedido() {
            Mockito.when(pedidoRepository.save(ArgumentMatchers.any(Pedido.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));
        }

        @Test
        @DisplayName("Deve criar pedido só de recompensa com total 0, PAGO mesmo em DINHEIRO, e debitar os pontos")
        void deveCriarPedidoSoDeRecompensaComoPago() {
            // given
            PedidoRequestDTO request = PedidoProvider.requestComRecompensas(7, FormaPagamento.DINHEIRO,
                    List.of(), PedidoProvider.itemRecompensa(1, 2));

            // when
            Mockito.when(usuarioRepository.buscarParaAtualizar(7)).thenReturn(Optional.of(PedidoProvider.usuario(7)));
            Mockito.when(recompensaRepository.buscarPorIdsComProduto(List.of(1))).thenReturn(List.of(sucoPor10Pontos()));
            saldoDoCliente(7, 50L, 0L);
            salvarRetornandoOPedido();

            PedidoResponseDTO resultado = pedidoService.criar(request);

            // then
            Assertions.assertEquals(StatusPedido.PAGO, resultado.statusPedido());
            Assertions.assertEquals(new BigDecimal("0.00"), resultado.valorTotal());
            Assertions.assertEquals(0, resultado.pontosGerados());
            Assertions.assertEquals(20, resultado.pontosGastos());
            Assertions.assertEquals(1, resultado.itens().size());
            Assertions.assertTrue(resultado.itens().get(0).recompensa());
            Assertions.assertEquals(new BigDecimal("0.00"), resultado.itens().get(0).precoUnitario());
            Assertions.assertEquals(2, resultado.itens().get(0).quantidade());

            Mockito.verify(produtoRepository, Mockito.never()).findAllById(ArgumentMatchers.any());
            Mockito.verify(usuarioRepository, Mockito.never()).findById(ArgumentMatchers.any());
        }

        @Test
        @DisplayName("Deve criar pedido misto: só os itens pagos entram no total e nos pontos, e o mesmo produto pode ser pago e recompensa")
        void deveCriarPedidoMisto() {
            // given
            PedidoRequestDTO request = PedidoProvider.requestComRecompensas(7, FormaPagamento.DINHEIRO,
                    List.of(PedidoProvider.item(1, 1)), PedidoProvider.itemRecompensa(1, 1));

            // when
            Mockito.when(usuarioRepository.buscarParaAtualizar(7)).thenReturn(Optional.of(PedidoProvider.usuario(7)));
            Mockito.when(produtoRepository.findAllById(List.of(1))).thenReturn(List.of(PedidoProvider.produtoDisponivel()));
            Mockito.when(recompensaRepository.buscarPorIdsComProduto(List.of(1))).thenReturn(List.of(sucoPor10Pontos()));
            saldoDoCliente(7, 50L, 0L);
            salvarRetornandoOPedido();

            PedidoResponseDTO resultado = pedidoService.criar(request);

            // then: 1 × 12.50 pago (13 pontos) + 1 recompensa de 10 pontos
            Assertions.assertEquals(StatusPedido.PENDENTE, resultado.statusPedido());
            Assertions.assertEquals(new BigDecimal("12.50"), resultado.valorTotal());
            Assertions.assertEquals(13, resultado.pontosGerados());
            Assertions.assertEquals(10, resultado.pontosGastos());
            Assertions.assertEquals(2, resultado.itens().size());
            Assertions.assertFalse(resultado.itens().get(0).recompensa());
            Assertions.assertTrue(resultado.itens().get(1).recompensa());
        }

        @Test
        @DisplayName("Deve permitir gastar exatamente o saldo, descontando os pontos já gastos")
        void devePermitirGastarExatamenteOSaldo() {
            // given: saldo = 50 - 30 = 20, e a recompensa custa 2 × 10
            PedidoRequestDTO request = PedidoProvider.requestComRecompensas(7, FormaPagamento.PIX,
                    List.of(), PedidoProvider.itemRecompensa(1, 2));

            // when
            Mockito.when(usuarioRepository.buscarParaAtualizar(7)).thenReturn(Optional.of(PedidoProvider.usuario(7)));
            Mockito.when(recompensaRepository.buscarPorIdsComProduto(List.of(1))).thenReturn(List.of(sucoPor10Pontos()));
            saldoDoCliente(7, 50L, 30L);
            salvarRetornandoOPedido();

            PedidoResponseDTO resultado = pedidoService.criar(request);

            // then
            Assertions.assertEquals(20, resultado.pontosGastos());
        }

        @Test
        @DisplayName("Deve lançar PontosInsuficientesException sem salvar quando o saldo não cobre")
        void deveLancarQuandoSaldoInsuficiente() {
            // given: saldo = 50 - 35 = 15 e a recompensa custa 20
            PedidoRequestDTO request = PedidoProvider.requestComRecompensas(7, FormaPagamento.PIX,
                    List.of(), PedidoProvider.itemRecompensa(1, 2));

            // when
            Mockito.when(usuarioRepository.buscarParaAtualizar(7)).thenReturn(Optional.of(PedidoProvider.usuario(7)));
            Mockito.when(recompensaRepository.buscarPorIdsComProduto(List.of(1))).thenReturn(List.of(sucoPor10Pontos()));
            saldoDoCliente(7, 50L, 35L);

            PontosInsuficientesException excecao = Assertions.assertThrows(
                    PontosInsuficientesException.class, () -> pedidoService.criar(request));

            // then
            Assertions.assertEquals("PONTOS_INSUFICIENTES", excecao.getCodigo());
            Mockito.verify(pedidoRepository, Mockito.never()).save(ArgumentMatchers.any(Pedido.class));
        }

        @Test
        @DisplayName("Deve lançar RecompensaSemClienteException quando o pedido não tem cliente")
        void deveLancarSemCliente() {
            // given
            PedidoRequestDTO request = PedidoProvider.requestComRecompensas(null, FormaPagamento.PIX,
                    List.of(PedidoProvider.item(1, 1)), PedidoProvider.itemRecompensa(1, 1));

            // when
            RecompensaSemClienteException excecao = Assertions.assertThrows(
                    RecompensaSemClienteException.class, () -> pedidoService.criar(request));

            // then
            Assertions.assertEquals("RECOMPENSA_EXIGE_CLIENTE", excecao.getCodigo());
            Mockito.verify(pedidoRepository, Mockito.never()).save(ArgumentMatchers.any(Pedido.class));
        }

        @Test
        @DisplayName("Deve lançar UsuarioNaoEncontradoException quando o cliente da troca não existe")
        void deveLancarQuandoClienteNaoExiste() {
            // given
            PedidoRequestDTO request = PedidoProvider.requestComRecompensas(99, FormaPagamento.PIX,
                    List.of(), PedidoProvider.itemRecompensa(1, 1));

            // when
            Mockito.when(usuarioRepository.buscarParaAtualizar(99)).thenReturn(Optional.empty());

            // then
            Assertions.assertThrows(UsuarioNaoEncontradoException.class, () -> pedidoService.criar(request));
        }

        @Test
        @DisplayName("Deve lançar RecompensaNaoEncontradaException quando a recompensa não existe")
        void deveLancarQuandoRecompensaNaoExiste() {
            // given
            PedidoRequestDTO request = PedidoProvider.requestComRecompensas(7, FormaPagamento.PIX,
                    List.of(), PedidoProvider.itemRecompensa(99, 1));

            // when
            Mockito.when(usuarioRepository.buscarParaAtualizar(7)).thenReturn(Optional.of(PedidoProvider.usuario(7)));
            Mockito.when(recompensaRepository.buscarPorIdsComProduto(List.of(99))).thenReturn(List.of());

            RecompensaNaoEncontradaException excecao = Assertions.assertThrows(
                    RecompensaNaoEncontradaException.class, () -> pedidoService.criar(request));

            // then
            Assertions.assertEquals("RECOMPENSA_NAO_ENCONTRADA", excecao.getCodigo());
        }

        @Test
        @DisplayName("Deve lançar RecompensaIndisponivelException quando a recompensa está inativa")
        void deveLancarQuandoRecompensaInativa() {
            // given
            Recompensa inativa = PedidoProvider.recompensa(1, PedidoProvider.produtoDisponivel(), 10, false);
            PedidoRequestDTO request = PedidoProvider.requestComRecompensas(7, FormaPagamento.PIX,
                    List.of(), PedidoProvider.itemRecompensa(1, 1));

            // when
            Mockito.when(usuarioRepository.buscarParaAtualizar(7)).thenReturn(Optional.of(PedidoProvider.usuario(7)));
            Mockito.when(recompensaRepository.buscarPorIdsComProduto(List.of(1))).thenReturn(List.of(inativa));

            RecompensaIndisponivelException excecao = Assertions.assertThrows(
                    RecompensaIndisponivelException.class, () -> pedidoService.criar(request));

            // then
            Assertions.assertEquals("RECOMPENSA_INDISPONIVEL", excecao.getCodigo());
        }

        @Test
        @DisplayName("Deve lançar RecompensaIndisponivelException quando o produto da recompensa está indisponível")
        void deveLancarQuandoProdutoDaRecompensaIndisponivel() {
            // given
            Recompensa recompensa = PedidoProvider.recompensa(1, PedidoProvider.produtoIndisponivel(), 10, true);
            PedidoRequestDTO request = PedidoProvider.requestComRecompensas(7, FormaPagamento.PIX,
                    List.of(), PedidoProvider.itemRecompensa(1, 1));

            // when
            Mockito.when(usuarioRepository.buscarParaAtualizar(7)).thenReturn(Optional.of(PedidoProvider.usuario(7)));
            Mockito.when(recompensaRepository.buscarPorIdsComProduto(List.of(1))).thenReturn(List.of(recompensa));

            // then
            Assertions.assertThrows(RecompensaIndisponivelException.class, () -> pedidoService.criar(request));
        }

        @Test
        @DisplayName("Deve lançar ParametroInvalidoException quando a mesma recompensa aparece duas vezes")
        void deveLancarQuandoRecompensaRepetida() {
            // given
            PedidoRequestDTO request = PedidoProvider.requestComRecompensas(7, FormaPagamento.PIX,
                    List.of(), PedidoProvider.itemRecompensa(1, 1), PedidoProvider.itemRecompensa(1, 2));

            // when
            Mockito.when(usuarioRepository.buscarParaAtualizar(7)).thenReturn(Optional.of(PedidoProvider.usuario(7)));

            // then
            Assertions.assertThrows(ParametroInvalidoException.class, () -> pedidoService.criar(request));
            Mockito.verify(recompensaRepository, Mockito.never()).buscarPorIdsComProduto(ArgumentMatchers.any());
        }

        @Test
        @DisplayName("Deve lançar ParametroInvalidoException quando o pedido não tem itens nem recompensas")
        void deveLancarQuandoPedidoVazio() {
            // given
            PedidoRequestDTO request = PedidoProvider.requestComRecompensas(7, FormaPagamento.PIX, List.of());

            // when
            ParametroInvalidoException excecao = Assertions.assertThrows(
                    ParametroInvalidoException.class, () -> pedidoService.criar(request));

            // then
            Assertions.assertEquals("PARAMETRO_INVALIDO", excecao.getCodigo());
            Mockito.verify(usuarioRepository, Mockito.never()).findById(ArgumentMatchers.any());
        }
    }

    @Nested
    @DisplayName("criar() com combos")
    class criarComCombos {

        private Combo lancheCom2Sucos() {
            return PedidoProvider.comboCom(PedidoProvider.combo(1, "20.00", 22, true),
                    PedidoProvider.produtoDisponivel(), 2);
        }

        @Test
        @DisplayName("Deve somar o preço e os pontos do combo e copiar a composição")
        void deveCriarComCombo() {
            // given
            PedidoRequestDTO request = PedidoProvider.requestComCombos(7, FormaPagamento.PIX,
                    List.of(PedidoProvider.item(1, 1)), PedidoProvider.itemCombo(1, 2));

            // when
            Mockito.when(usuarioRepository.findById(7)).thenReturn(Optional.of(PedidoProvider.usuario(7)));
            Mockito.when(produtoRepository.findAllById(List.of(1))).thenReturn(List.of(PedidoProvider.produtoDisponivel()));
            Mockito.when(comboRepository.findAllById(List.of(1))).thenReturn(List.of(lancheCom2Sucos()));
            Mockito.when(pedidoRepository.save(ArgumentMatchers.any(Pedido.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            PedidoResponseDTO resultado = pedidoService.criar(request);

            // then: 12.50 avulso + 2 × 20.00 e 13 + 2 × 22 pontos
            Assertions.assertEquals(new BigDecimal("52.50"), resultado.valorTotal());
            Assertions.assertEquals(57, resultado.pontosGerados());
            Assertions.assertEquals(1, resultado.itens().size());
            Assertions.assertEquals(1, resultado.combos().size());
            Assertions.assertEquals(new BigDecimal("40.00"), resultado.combos().get(0).valorTotal());
            Assertions.assertEquals(2, resultado.combos().get(0).produtos().get(0).quantidade());
        }

        @Test
        @DisplayName("Deve criar pedido só com combo, sem cliente e sem pontos")
        void deveCriarSoComComboSemCliente() {
            // given
            PedidoRequestDTO request = PedidoProvider.requestComCombos(null, FormaPagamento.DINHEIRO,
                    List.of(), PedidoProvider.itemCombo(1, 1));

            // when
            Mockito.when(comboRepository.findAllById(List.of(1))).thenReturn(List.of(lancheCom2Sucos()));
            Mockito.when(pedidoRepository.save(ArgumentMatchers.any(Pedido.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            PedidoResponseDTO resultado = pedidoService.criar(request);

            // then
            Assertions.assertEquals(0, resultado.pontosGerados());
            Assertions.assertEquals(StatusPedido.PENDENTE, resultado.statusPedido());
            Assertions.assertTrue(resultado.itens().isEmpty());
        }

        @Test
        @DisplayName("Deve lançar ComboIndisponivelException para combo inativo ou com produto indisponível")
        void deveLancarQuandoIndisponivel() {
            // given
            PedidoRequestDTO request = PedidoProvider.requestComCombos(null, FormaPagamento.PIX,
                    List.of(), PedidoProvider.itemCombo(1, 1));
            Combo inativo = PedidoProvider.combo(1, "20.00", 22, false);
            Combo semProduto = PedidoProvider.comboCom(PedidoProvider.combo(1, "20.00", 22, true),
                    PedidoProvider.produtoIndisponivel(), 2);
            Mockito.when(comboRepository.findAllById(List.of(1)))
                    .thenReturn(List.of(inativo))
                    .thenReturn(List.of(semProduto));

            // then
            ComboIndisponivelException excecao = Assertions.assertThrows(
                    ComboIndisponivelException.class, () -> pedidoService.criar(request));
            Assertions.assertEquals("COMBO_INDISPONIVEL", excecao.getCodigo());
            Assertions.assertThrows(ComboIndisponivelException.class, () -> pedidoService.criar(request));
            Mockito.verify(pedidoRepository, Mockito.never()).save(ArgumentMatchers.any(Pedido.class));
        }

        @Test
        @DisplayName("Deve lançar ComboNaoEncontradoException quando o combo não existe")
        void deveLancarQuandoNaoExiste() {
            // given
            PedidoRequestDTO request = PedidoProvider.requestComCombos(null, FormaPagamento.PIX,
                    List.of(), PedidoProvider.itemCombo(99, 1));
            Mockito.when(comboRepository.findAllById(List.of(99))).thenReturn(List.of());

            // then
            Assertions.assertThrows(ComboNaoEncontradoException.class, () -> pedidoService.criar(request));
        }

        @Test
        @DisplayName("Deve lançar ComboInvalidoException quando o mesmo combo aparece duas vezes")
        void deveLancarQuandoRepetido() {
            // given
            PedidoRequestDTO request = PedidoProvider.requestComCombos(null, FormaPagamento.PIX,
                    List.of(), PedidoProvider.itemCombo(1, 1), PedidoProvider.itemCombo(1, 2));

            // then
            Assertions.assertThrows(ComboInvalidoException.class, () -> pedidoService.criar(request));
            Mockito.verify(comboRepository, Mockito.never()).findAllById(ArgumentMatchers.any());
        }
    }

    @Nested
    @DisplayName("buscarPorId()")
    class buscarPorId {

        @Test
        @DisplayName("Deve retornar o pedido com o ID corretamente")
        void deveRetornarPedidoCorretamente() {
            // given
            Integer id = 5;
            Pedido pedidoBd = PedidoProvider.pedidoComStatus(id, StatusPedido.PAGO);

            // when
            Mockito.when(pedidoRepository.buscarPorIdComItens(id))
                    .thenReturn(Optional.of(pedidoBd));

            PedidoResponseDTO resultado = pedidoService.buscarPorId(id);

            // then
            Assertions.assertEquals(id, resultado.idPedido());
            Assertions.assertEquals(StatusPedido.PAGO, resultado.statusPedido());
        }

        @Test
        @DisplayName("Deve lançar PedidoNaoEncontradoException quando o ID não existir")
        void deveLancarPedidoNaoEncontrado() {
            // given
            Integer id = 5;

            // when
            Mockito.when(pedidoRepository.buscarPorIdComItens(id))
                    .thenReturn(Optional.empty());

            // then
            PedidoNaoEncontradoException excecao = Assertions.assertThrows(
                    PedidoNaoEncontradoException.class,
                    () -> pedidoService.buscarPorId(id)
            );

            Assertions.assertEquals("PEDIDO_NAO_ENCONTRADO", excecao.getCodigo());
        }
    }



    @Nested
    @DisplayName("listarDoDia()")
    class listarDoDia {

        @Test
        @DisplayName("Deve listar os pedidos de hoje em SP em ordem de fila")
        void deveListarPedidosDoDiaEmOrdemDeFila() {
            // given
            List<StatusPedido> status = List.of(StatusPedido.PAGO, StatusPedido.PENDENTE);
            LocalDateTime inicioEsperado = LocalDate.now(PedidoService.FUSO).atStartOfDay();
            ArgumentCaptor<LocalDateTime> inicio = ArgumentCaptor.forClass(LocalDateTime.class);
            ArgumentCaptor<LocalDateTime> fim = ArgumentCaptor.forClass(LocalDateTime.class);
            ArgumentCaptor<Sort> ordem = ArgumentCaptor.forClass(Sort.class);

            // when
            Mockito.when(pedidoRepository.buscarPorStatusNoPeriodo(ArgumentMatchers.eq(status),
                            ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any()))
                    .thenReturn(List.of(PedidoProvider.pedidoComStatus(1, StatusPedido.PAGO)));

            List<PedidoResponseDTO> resultado = pedidoService.listarDoDia(status);

            // then
            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(1)
            ).buscarPorStatusNoPeriodo(ArgumentMatchers.eq(status), inicio.capture(), fim.capture(),
                    ordem.capture());

            Assertions.assertEquals(1, resultado.size());
            Assertions.assertEquals(inicioEsperado, inicio.getValue());
            Assertions.assertEquals(inicioEsperado.plusDays(1), fim.getValue());
            Assertions.assertEquals(Sort.by(Sort.Direction.ASC, "dataHora", "idPedido"), ordem.getValue());
        }
    }



    @Nested
    @DisplayName("listarConcluidosDoDia()")
    class listarConcluidosDoDia {

        @Test
        @DisplayName("Deve listar só os concluídos de hoje, mais recentes primeiro")
        void deveListarConcluidosMaisRecentesPrimeiro() {
            // given
            ArgumentCaptor<Sort> ordem = ArgumentCaptor.forClass(Sort.class);

            // when
            Mockito.when(pedidoRepository.buscarPorStatusNoPeriodo(ArgumentMatchers.anyList(),
                            ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any()))
                    .thenReturn(List.of());

            List<PedidoResponseDTO> resultado = pedidoService.listarConcluidosDoDia();

            // then
            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(1)
            ).buscarPorStatusNoPeriodo(ArgumentMatchers.eq(List.of(StatusPedido.CONCLUIDO)),
                    ArgumentMatchers.any(), ArgumentMatchers.any(), ordem.capture());

            Assertions.assertTrue(resultado.isEmpty());
            Assertions.assertEquals(Sort.by(Sort.Direction.DESC, "dataHora", "idPedido"), ordem.getValue());
        }
    }



    @Nested
    @DisplayName("avancar()")
    class avancar {

        @ParameterizedTest(name = "{0} → {1}")
        @MethodSource(PROVIDER + "transicoesValidas")
        @DisplayName("Deve mover o pedido para a próxima etapa")
        void deveAvancarParaProximoStatus(StatusPedido statusAtual, StatusPedido statusEsperado) {
            // given
            Integer id = 1;

            // when
            Mockito.when(pedidoRepository.buscarParaAtualizar(id))
                    .thenReturn(Optional.of(PedidoProvider.pedidoComStatus(id, statusAtual)));

            PedidoResponseDTO resultado = pedidoService.avancar(id);

            // then
            Assertions.assertEquals(statusEsperado, resultado.statusPedido());

            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(1)
            ).buscarParaAtualizar(id);
        }

        @Test
        @DisplayName("Deve lançar TransicaoStatusInvalidaException quando o pedido estiver CONCLUIDO")
        void deveLancarTransicaoInvalidaQuandoConcluido() {
            // given
            Integer id = 1;

            // when
            Mockito.when(pedidoRepository.buscarParaAtualizar(id))
                    .thenReturn(Optional.of(PedidoProvider.pedidoComStatus(id, StatusPedido.CONCLUIDO)));

            // then
            TransicaoStatusInvalidaException excecao = Assertions.assertThrows(
                    TransicaoStatusInvalidaException.class,
                    () -> pedidoService.avancar(id)
            );

            Assertions.assertEquals("TRANSICAO_INVALIDA", excecao.getCodigo());
            Assertions.assertEquals("O pedido #1 já foi concluído e não pode avançar", excecao.getMessage());
        }

        @Test
        @DisplayName("Deve lançar TransicaoStatusInvalidaException quando o pedido estiver CANCELADO")
        void deveLancarTransicaoInvalidaQuandoCancelado() {
            // given
            Integer id = 1;

            // when
            Mockito.when(pedidoRepository.buscarParaAtualizar(id))
                    .thenReturn(Optional.of(PedidoProvider.pedidoComStatus(id, StatusPedido.CANCELADO)));

            // then
            TransicaoStatusInvalidaException excecao = Assertions.assertThrows(
                    TransicaoStatusInvalidaException.class,
                    () -> pedidoService.avancar(id)
            );

            Assertions.assertEquals("TRANSICAO_INVALIDA", excecao.getCodigo());
            Assertions.assertEquals("O pedido #1 foi cancelado e não pode avançar", excecao.getMessage());
        }

        @Test
        @DisplayName("Deve lançar PedidoNaoEncontradoException quando o ID não existir")
        void deveLancarPedidoNaoEncontrado() {
            // given
            Integer id = 1;

            // when
            Mockito.when(pedidoRepository.buscarParaAtualizar(id))
                    .thenReturn(Optional.empty());

            // then
            Assertions.assertThrows(
                    PedidoNaoEncontradoException.class,
                    () -> pedidoService.avancar(id)
            );
        }
    }



    @Nested
    @DisplayName("cancelar()")
    class cancelar {

        @ParameterizedTest(name = "{0} pode ser cancelado")
        @MethodSource(PROVIDER + "statusCancelaveis")
        @DisplayName("Deve cancelar pedido novo sem alterar os pontos")
        void deveCancelarPedidoNovo(StatusPedido statusAtual) {
            // given
            Integer id = 1;

            // when
            Mockito.when(pedidoRepository.buscarParaAtualizar(id))
                    .thenReturn(Optional.of(PedidoProvider.pedidoComStatus(id, statusAtual)));

            PedidoResponseDTO resultado = pedidoService.cancelar(id);

            // then
            Assertions.assertEquals(StatusPedido.CANCELADO, resultado.statusPedido());
            Assertions.assertEquals(10, resultado.pontosGerados());
        }

        @Test
        @DisplayName("Deve lançar TransicaoStatusInvalidaException quando o pedido já estiver cancelado")
        void deveLancarTransicaoInvalidaQuandoJaCancelado() {
            // given
            Integer id = 1;

            // when
            Mockito.when(pedidoRepository.buscarParaAtualizar(id))
                    .thenReturn(Optional.of(PedidoProvider.pedidoComStatus(id, StatusPedido.CANCELADO)));

            // then
            TransicaoStatusInvalidaException excecao = Assertions.assertThrows(
                    TransicaoStatusInvalidaException.class,
                    () -> pedidoService.cancelar(id)
            );

            Assertions.assertEquals("TRANSICAO_INVALIDA", excecao.getCodigo());
            Assertions.assertEquals("O pedido #1 já foi cancelado", excecao.getMessage());
        }

        @ParameterizedTest(name = "{0} não pode ser cancelado")
        @MethodSource(PROVIDER + "statusNaoCancelaveis")
        @DisplayName("Deve lançar TransicaoStatusInvalidaException quando o pedido estiver em andamento ou concluído")
        void deveLancarTransicaoInvalidaQuandoEmAndamento(StatusPedido statusAtual) {
            // given
            Integer id = 1;

            // when
            Mockito.when(pedidoRepository.buscarParaAtualizar(id))
                    .thenReturn(Optional.of(PedidoProvider.pedidoComStatus(id, statusAtual)));

            // then
            TransicaoStatusInvalidaException excecao = Assertions.assertThrows(
                    TransicaoStatusInvalidaException.class,
                    () -> pedidoService.cancelar(id)
            );

            Assertions.assertEquals("TRANSICAO_INVALIDA", excecao.getCodigo());
            Assertions.assertTrue(excecao.getMessage().contains(statusAtual.name()));
        }

        @Test
        @DisplayName("Deve lançar PedidoNaoEncontradoException quando o ID não existir")
        void deveLancarPedidoNaoEncontrado() {
            // given
            Integer id = 1;

            // when
            Mockito.when(pedidoRepository.buscarParaAtualizar(id))
                    .thenReturn(Optional.empty());

            // then
            Assertions.assertThrows(
                    PedidoNaoEncontradoException.class,
                    () -> pedidoService.cancelar(id)
            );
        }
    }



    @Nested
    @DisplayName("listarHistorico()")
    class listarHistorico {

        private final Sort maisRecentes = Sort.by(Sort.Direction.DESC, "dataHora", "idPedido");

        @Test
        @DisplayName("Deve buscar sem filtros, mais recentes primeiro, e carregar os itens da página")
        void deveBuscarHistoricoSemFiltros() {
            // given
            Page<Pedido> paginaBd = new PageImpl<>(
                    List.of(PedidoProvider.pedidoComStatus(1, StatusPedido.PAGO),
                            PedidoProvider.pedidoComStatus(2, StatusPedido.CANCELADO)),
                    PageRequest.of(1, 2), 5);
            ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);

            // when
            Mockito.when(pedidoRepository.buscarHistorico(ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any()))
                    .thenReturn(paginaBd);

            PaginaResponseDTO<PedidoHistoricoResponseDTO> resultado = pedidoService.listarHistorico(
                    PedidoProvider.filtroHistorico(null, null, null, null, null, 2, 2));

            // then
            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(1)
            ).buscarHistorico(ArgumentMatchers.isNull(), ArgumentMatchers.isNull(), ArgumentMatchers.isNull(),
                    ArgumentMatchers.isNull(), ArgumentMatchers.isNull(), pageable.capture());
            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(1)
            ).buscarPedidosComItens(List.of(1, 2));

            Assertions.assertEquals(1, pageable.getValue().getPageNumber());
            Assertions.assertEquals(2, pageable.getValue().getPageSize());
            Assertions.assertEquals(maisRecentes, pageable.getValue().getSort());
            Assertions.assertEquals(2, resultado.conteudo().size());
            Assertions.assertEquals(2, resultado.pagina());
            Assertions.assertEquals(2, resultado.tamanho());
            Assertions.assertEquals(5L, resultado.total());
            Assertions.assertEquals(3, resultado.totalPaginas());
        }

        @ParameterizedTest(name = "direcao={0}")
        @MethodSource(PROVIDER + "direcoesOrdenacao")
        @DisplayName("Deve ordenar pelo valor, desempatando pelo mais recente")
        void deveOrdenarPorValor(String direcao, Sort.Direction direcaoEsperada) {
            // given
            ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);

            // when
            Mockito.when(pedidoRepository.buscarHistorico(ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any()))
                    .thenReturn(Page.empty());

            pedidoService.listarHistorico(PedidoProvider.filtroHistorico(null, null, null, "valor", direcao, 1, 10));

            // then
            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(1)
            ).buscarHistorico(ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(),
                    ArgumentMatchers.any(), ArgumentMatchers.any(), pageable.capture());

            Assertions.assertEquals(Sort.by(direcaoEsperada, "valorTotal").and(maisRecentes),
                    pageable.getValue().getSort());
        }

        @Test
        @DisplayName("Deve ignorar o nome em branco")
        void deveIgnorarNomeEmBranco() {
            // when
            Mockito.when(pedidoRepository.buscarHistorico(ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any()))
                    .thenReturn(Page.empty());

            pedidoService.listarHistorico(PedidoProvider.filtroHistorico("   ", null, null, null, null, 1, 10));

            // then
            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(1)
            ).buscarHistorico(ArgumentMatchers.any(), ArgumentMatchers.isNull(), ArgumentMatchers.any(),
                    ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any());
        }

        @Test
        @DisplayName("Deve aplicar trim no nome")
        void deveAplicarTrimNoNome() {
            // when
            Mockito.when(pedidoRepository.buscarHistorico(ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any()))
                    .thenReturn(Page.empty());

            pedidoService.listarHistorico(PedidoProvider.filtroHistorico("  Maria ", null, null, null, null, 1, 10));

            // then
            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(1)
            ).buscarHistorico(ArgumentMatchers.any(), ArgumentMatchers.eq("Maria"), ArgumentMatchers.any(),
                    ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any());
        }

        @Test
        @DisplayName("Deve tratar dataFim como inclusiva, até o início do dia seguinte")
        void deveConverterIntervaloDeDatas() {
            // given
            LocalDate dataInicio = LocalDate.of(2026, 11, 1);
            LocalDate dataFim = LocalDate.of(2026, 11, 10);

            // when
            Mockito.when(pedidoRepository.buscarHistorico(ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any()))
                    .thenReturn(Page.empty());

            pedidoService.listarHistorico(PedidoProvider.filtroHistorico(null, dataInicio, dataFim, null, null, 1, 10));

            // then
            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(1)
            ).buscarHistorico(ArgumentMatchers.any(), ArgumentMatchers.any(),
                    ArgumentMatchers.eq(LocalDateTime.of(2026, 11, 1, 0, 0)),
                    ArgumentMatchers.eq(LocalDateTime.of(2026, 11, 11, 0, 0)),
                    ArgumentMatchers.any(), ArgumentMatchers.any());
        }

        @Test
        @DisplayName("Deve não buscar itens quando a página estiver vazia")
        void deveNaoBuscarItensComPaginaVazia() {
            // when
            Mockito.when(pedidoRepository.buscarHistorico(ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(),
                            ArgumentMatchers.any()))
                    .thenReturn(Page.empty());

            PaginaResponseDTO<PedidoHistoricoResponseDTO> resultado = pedidoService.listarHistorico(
                    PedidoProvider.filtroHistorico(null, null, null, null, null, 1, 10));

            // then
            Assertions.assertTrue(resultado.conteudo().isEmpty());

            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(0)
            ).buscarPedidosComItens(ArgumentMatchers.anyList());
        }

        @Test
        @DisplayName("Deve lançar ParametroInvalidoException quando a data inicial for depois da final")
        void deveLancarParametroInvalidoComDatasInvertidas() {
            // given
            LocalDate dataInicio = LocalDate.of(2026, 11, 10);
            LocalDate dataFim = LocalDate.of(2026, 11, 1);

            // when / then
            ParametroInvalidoException excecao = Assertions.assertThrows(
                    ParametroInvalidoException.class,
                    () -> pedidoService.listarHistorico(
                            PedidoProvider.filtroHistorico(null, dataInicio, dataFim, null, null, 1, 10))
            );

            Assertions.assertEquals("PARAMETRO_INVALIDO", excecao.getCodigo());
            Assertions.assertEquals("A data inicial não pode ser depois da data final", excecao.getMessage());

            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(0)
            ).buscarHistorico(ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(),
                    ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any());
        }

        @Test
        @DisplayName("Deve lançar ParametroInvalidoException quando ordenarPor for inválido")
        void deveLancarParametroInvalidoComOrdenarPorInvalido() {
            // when / then
            ParametroInvalidoException excecao = Assertions.assertThrows(
                    ParametroInvalidoException.class,
                    () -> pedidoService.listarHistorico(
                            PedidoProvider.filtroHistorico(null, null, null, "data", null, 1, 10))
            );

            Assertions.assertEquals("PARAMETRO_INVALIDO", excecao.getCodigo());
            Assertions.assertEquals("O ordenarPor só aceita: valor", excecao.getMessage());

            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(0)
            ).buscarHistorico(ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(),
                    ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any());
        }

        @Test
        @DisplayName("Deve lançar ParametroInvalidoException quando a direcao for inválida")
        void deveLancarParametroInvalidoComDirecaoInvalida() {
            // when / then
            ParametroInvalidoException excecao = Assertions.assertThrows(
                    ParametroInvalidoException.class,
                    () -> pedidoService.listarHistorico(
                            PedidoProvider.filtroHistorico(null, null, null, "valor", "ASC", 1, 10))
            );

            Assertions.assertEquals("PARAMETRO_INVALIDO", excecao.getCodigo());
            Assertions.assertEquals("A direcao só aceita: asc, desc", excecao.getMessage());

            Mockito.verify(
                    pedidoRepository,
                    Mockito.times(0)
            ).buscarHistorico(ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(),
                    ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any());
        }
    }



    @Nested
    @DisplayName("validarPaginacao()")
    class validarPaginacao {

        @ParameterizedTest(name = "pagina={0}, tamanho={1}")
        @MethodSource(PROVIDER + "paginacoesValidas")
        @DisplayName("Deve aceitar página e tamanho dentro dos limites")
        void deveAceitarPaginacaoValida(Integer pagina, Integer tamanho) {
            // when / then
            Assertions.assertDoesNotThrow(
                    () -> PedidoService.validarPaginacao(pagina, tamanho)
            );
        }

        @ParameterizedTest(name = "pagina={0}, tamanho={1}")
        @MethodSource(PROVIDER + "paginacoesInvalidas")
        @DisplayName("Deve lançar ParametroInvalidoException fora dos limites")
        void deveLancarParametroInvalido(Integer pagina, Integer tamanho) {
            // when / then
            ParametroInvalidoException excecao = Assertions.assertThrows(
                    ParametroInvalidoException.class,
                    () -> PedidoService.validarPaginacao(pagina, tamanho)
            );

            Assertions.assertEquals("PARAMETRO_INVALIDO", excecao.getCodigo());
        }
    }
}
