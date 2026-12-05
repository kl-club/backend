package kl.club.service.Service;

import kl.club.service.Exception.ParametroInvalidoException;
import kl.club.service.Exception.UsuarioCpfExistenteException;
import kl.club.service.Exception.UsuarioNaoEncontradoException;
import kl.club.service.Exception.UsuarioTelefoneExistenteException;
import kl.club.service.Model.DTO.PedidoDetalhadoResponseDTO;
import kl.club.service.Model.DTO.UsuarioAtualizacaoRequestDTO;
import kl.club.service.Model.DTO.UsuarioPedidosResponseDTO;
import kl.club.service.Model.DTO.UsuarioPontosResponseDTO;
import kl.club.service.Model.DTO.UsuarioResponseDTO;
import kl.club.service.Model.DTO.UsuarioResumoResponseDTO;
import kl.club.service.Model.DTO.UsuarioVerificacaoResponseDTO;
import kl.club.service.Model.Entity.Pedido;
import kl.club.service.Model.Entity.Usuario;
import kl.club.service.Model.enums.StatusPedido;
import kl.club.service.Repository.PedidoRepository;
import kl.club.service.Repository.UsuarioRepository;
import kl.club.service.Service.Provider.UsuarioProvider;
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
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    private static final String PROVIDER = "kl.club.service.Service.Provider.UsuarioProvider#";
    private static final List<StatusPedido> STATUS_SEM_PONTOS = List.of(StatusPedido.CANCELADO, StatusPedido.PENDENTE);

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private PedidoRepository pedidoRepository;
    @InjectMocks
    private UsuarioService usuarioService;

    @Nested
    @DisplayName("cadastrar()")
    class cadastrar {

        @Test
        @DisplayName("Deve salvar e devolver o usuário quando CPF e telefone estão livres")
        void deveSalvarUsuario() {
            // given
            Mockito.when(usuarioRepository.existsByCpf(UsuarioProvider.CPF)).thenReturn(false);
            Mockito.when(usuarioRepository.existsByTelefone(UsuarioProvider.TELEFONE)).thenReturn(false);
            Mockito.when(usuarioRepository.save(ArgumentMatchers.any(Usuario.class))).thenAnswer(invocacao -> {
                Usuario salvo = invocacao.getArgument(0);
                salvo.setIdUsuario(7);
                return salvo;
            });

            // when
            UsuarioResponseDTO resposta = usuarioService.cadastrar(UsuarioProvider.cadastroRequest());

            // then
            ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
            Mockito.verify(usuarioRepository, Mockito.times(1)).save(captor.capture());
            Assertions.assertEquals("Cliente Teste", captor.getValue().getNome());
            Assertions.assertEquals(UsuarioProvider.CPF, captor.getValue().getCpf());
            Assertions.assertEquals(UsuarioProvider.TELEFONE, captor.getValue().getTelefone());
            Assertions.assertEquals(7, resposta.idUsuario());
            Assertions.assertEquals("Cliente Teste", resposta.nome());
            Assertions.assertEquals(UsuarioProvider.CPF, resposta.cpf());
            Assertions.assertEquals(UsuarioProvider.TELEFONE, resposta.telefone());
        }

        @Test
        @DisplayName("Deve recusar CPF em uso sem consultar o telefone nem salvar")
        void deveRecusarCpfEmUso() {
            // given
            Mockito.when(usuarioRepository.existsByCpf(UsuarioProvider.CPF)).thenReturn(true);

            // when
            UsuarioCpfExistenteException excecao = Assertions.assertThrows(
                    UsuarioCpfExistenteException.class,
                    () -> usuarioService.cadastrar(UsuarioProvider.cadastroRequest()));

            // then
            Assertions.assertEquals("USUARIO_CPF_EXISTENTE", excecao.getCodigo());
            Mockito.verify(usuarioRepository, Mockito.times(0)).existsByTelefone(ArgumentMatchers.anyString());
            Mockito.verify(usuarioRepository, Mockito.times(0)).save(ArgumentMatchers.any(Usuario.class));
        }

        @Test
        @DisplayName("Deve recusar telefone em uso sem salvar")
        void deveRecusarTelefoneEmUso() {
            // given
            Mockito.when(usuarioRepository.existsByCpf(UsuarioProvider.CPF)).thenReturn(false);
            Mockito.when(usuarioRepository.existsByTelefone(UsuarioProvider.TELEFONE)).thenReturn(true);

            // when
            UsuarioTelefoneExistenteException excecao = Assertions.assertThrows(
                    UsuarioTelefoneExistenteException.class,
                    () -> usuarioService.cadastrar(UsuarioProvider.cadastroRequest()));

            // then
            Assertions.assertEquals("USUARIO_TELEFONE_EXISTENTE", excecao.getCodigo());
            Mockito.verify(usuarioRepository, Mockito.times(0)).save(ArgumentMatchers.any(Usuario.class));
        }
    }

    @Nested
    @DisplayName("verificar()")
    class verificar {

        @ParameterizedTest
        @MethodSource(PROVIDER + "cpfETelefoneVazios")
        @DisplayName("Deve lançar PARAMETRO_INVALIDO quando CPF e telefone estão null ou em branco")
        void deveLancarQuandoNadaInformado(String cpf, String telefone) {
            // when
            ParametroInvalidoException excecao = Assertions.assertThrows(
                    ParametroInvalidoException.class,
                    () -> usuarioService.verificar(cpf, telefone));

            // then
            Assertions.assertEquals("PARAMETRO_INVALIDO", excecao.getCodigo());
            Assertions.assertEquals("Informe um CPF ou telefone", excecao.getMessage());
            Mockito.verifyNoInteractions(usuarioRepository);
        }

        @Test
        @DisplayName("Deve verificar só o CPF, deixando o telefone null")
        void deveVerificarSoCpf() {
            // given
            Mockito.when(usuarioRepository.existsByCpf(UsuarioProvider.CPF)).thenReturn(true);

            // when
            UsuarioVerificacaoResponseDTO resposta = usuarioService.verificar(UsuarioProvider.CPF, null);

            // then
            Assertions.assertTrue(resposta.cpfEmUso());
            Assertions.assertNull(resposta.telefoneEmUso());
            Mockito.verify(usuarioRepository, Mockito.times(0)).existsByTelefone(ArgumentMatchers.anyString());
        }

        @Test
        @DisplayName("Deve verificar só o telefone, deixando o CPF null")
        void deveVerificarSoTelefone() {
            // given
            Mockito.when(usuarioRepository.existsByTelefone(UsuarioProvider.TELEFONE)).thenReturn(false);

            // when
            UsuarioVerificacaoResponseDTO resposta = usuarioService.verificar(" ", UsuarioProvider.TELEFONE);

            // then
            Assertions.assertNull(resposta.cpfEmUso());
            Assertions.assertFalse(resposta.telefoneEmUso());
            Mockito.verify(usuarioRepository, Mockito.times(0)).existsByCpf(ArgumentMatchers.anyString());
        }

        @Test
        @DisplayName("Deve verificar os dois, um em uso e o outro livre")
        void deveVerificarOsDois() {
            // given
            Mockito.when(usuarioRepository.existsByCpf(UsuarioProvider.CPF)).thenReturn(true);
            Mockito.when(usuarioRepository.existsByTelefone(UsuarioProvider.TELEFONE)).thenReturn(false);

            // when
            UsuarioVerificacaoResponseDTO resposta =
                    usuarioService.verificar(UsuarioProvider.CPF, UsuarioProvider.TELEFONE);

            // then
            Assertions.assertTrue(resposta.cpfEmUso());
            Assertions.assertFalse(resposta.telefoneEmUso());
        }
    }

    @Nested
    @DisplayName("login()")
    class login {

        @Test
        @DisplayName("Deve devolver o usuário quando o CPF existe")
        void deveDevolverUsuario() {
            // given
            Mockito.when(usuarioRepository.findByCpf(UsuarioProvider.CPF))
                    .thenReturn(Optional.of(UsuarioProvider.usuario(1)));

            // when
            UsuarioResponseDTO resposta = usuarioService.login(UsuarioProvider.loginRequest(UsuarioProvider.CPF));

            // then
            Assertions.assertEquals(1, resposta.idUsuario());
            Assertions.assertEquals("Cliente Teste", resposta.nome());
            Assertions.assertEquals(UsuarioProvider.CPF, resposta.cpf());
        }

        @Test
        @DisplayName("Deve falhar com USUARIO_NAO_ENCONTRADO (mensagem vazia, comportamento atual) quando o CPF não existe")
        void deveFalharQuandoCpfNaoExiste() {
            // given
            Mockito.when(usuarioRepository.findByCpf(UsuarioProvider.CPF)).thenReturn(Optional.empty());

            // when
            UsuarioNaoEncontradoException excecao = Assertions.assertThrows(
                    UsuarioNaoEncontradoException.class,
                    () -> usuarioService.login(UsuarioProvider.loginRequest(UsuarioProvider.CPF)));

            // then
            Assertions.assertEquals("USUARIO_NAO_ENCONTRADO", excecao.getCodigo());
            Assertions.assertEquals("", excecao.getMessage());
        }
    }

    @Nested
    @DisplayName("listarTodosComPedidos()")
    class listarTodosComPedidos {

        @Test
        @DisplayName("Deve carregar os itens de todos os pedidos com uma única chamada")
        void deveCarregarItensDeTodosOsPedidos() {
            // given
            List<Usuario> usuarios = List.of(
                    UsuarioProvider.usuarioComPedidos(1, 10, 11),
                    UsuarioProvider.usuarioComPedidos(2, 20));
            Mockito.when(usuarioRepository.buscarTodosComPedidos()).thenReturn(usuarios);

            // when
            List<UsuarioPedidosResponseDTO> resposta = usuarioService.listarTodosComPedidos();

            // then
            Mockito.verify(pedidoRepository, Mockito.times(1)).buscarPedidosComItens(List.of(10, 11, 20));
            Assertions.assertEquals(2, resposta.size());
            Assertions.assertEquals(2, resposta.get(0).pedidos().size());
            Assertions.assertEquals(10, resposta.get(0).pedidos().get(0).idPedido());
            Assertions.assertEquals(1, resposta.get(1).pedidos().size());
            Assertions.assertEquals(1, resposta.get(0).pedidos().get(0).itens().size());
        }

        @Test
        @DisplayName("Deve não carregar itens quando ninguém tem pedidos")
        void deveNaoCarregarItensSemPedidos() {
            // given
            Mockito.when(usuarioRepository.buscarTodosComPedidos())
                    .thenReturn(List.of(UsuarioProvider.usuarioComPedidos(1)));

            // when
            List<UsuarioPedidosResponseDTO> resposta = usuarioService.listarTodosComPedidos();

            // then
            Assertions.assertEquals(1, resposta.size());
            Assertions.assertTrue(resposta.get(0).pedidos().isEmpty());
            Mockito.verifyNoInteractions(pedidoRepository);
        }
    }

    @Nested
    @DisplayName("buscarPorId()")
    class buscarPorId {

        @Test
        @DisplayName("Deve devolver o usuário com os pedidos e carregar os itens")
        void deveDevolverUsuarioComPedidos() {
            // given
            Mockito.when(usuarioRepository.buscarPorIdComPedidos(1))
                    .thenReturn(Optional.of(UsuarioProvider.usuarioComPedidos(1, 10, 11)));

            // when
            UsuarioPedidosResponseDTO resposta = usuarioService.buscarPorId(1);

            // then
            Mockito.verify(pedidoRepository, Mockito.times(1)).buscarPedidosComItens(List.of(10, 11));
            Assertions.assertEquals(1, resposta.idUsuario());
            Assertions.assertEquals(2, resposta.pedidos().size());
        }

        @Test
        @DisplayName("Deve não carregar itens quando o usuário não tem pedidos")
        void deveNaoCarregarItensSemPedidos() {
            // given
            Mockito.when(usuarioRepository.buscarPorIdComPedidos(1))
                    .thenReturn(Optional.of(UsuarioProvider.usuarioComPedidos(1)));

            // when
            UsuarioPedidosResponseDTO resposta = usuarioService.buscarPorId(1);

            // then
            Assertions.assertTrue(resposta.pedidos().isEmpty());
            Mockito.verifyNoInteractions(pedidoRepository);
        }

        @Test
        @DisplayName("Deve falhar com USUARIO_NAO_ENCONTRADO quando não existe")
        void deveFalharQuandoNaoExiste() {
            // given
            Mockito.when(usuarioRepository.buscarPorIdComPedidos(99)).thenReturn(Optional.empty());

            // when
            UsuarioNaoEncontradoException excecao = Assertions.assertThrows(
                    UsuarioNaoEncontradoException.class, () -> usuarioService.buscarPorId(99));

            // then
            Assertions.assertEquals("USUARIO_NAO_ENCONTRADO", excecao.getCodigo());
        }
    }

    @Nested
    @DisplayName("atualizar()")
    class atualizar {

        @ParameterizedTest
        @MethodSource(PROVIDER + "atualizacoesValidas")
        @DisplayName("Deve alterar só os campos informados e salvar")
        void deveAlterarCamposInformados(String nome, String telefone) {
            // given
            Usuario usuario = UsuarioProvider.usuario(1);
            Mockito.when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));
            if (telefone != null) {
                Mockito.when(usuarioRepository.existsByTelefoneAndIdUsuarioNot(telefone, 1)).thenReturn(false);
            }
            Mockito.when(usuarioRepository.save(usuario)).thenReturn(usuario);

            // when
            UsuarioResponseDTO resposta = usuarioService.atualizar(1, UsuarioProvider.atualizacao(nome, telefone));

            // then
            String nomeEsperado = nome != null ? nome : "Cliente Teste";
            String telefoneEsperado = telefone != null ? telefone : UsuarioProvider.TELEFONE;
            Assertions.assertEquals(nomeEsperado, resposta.nome());
            Assertions.assertEquals(telefoneEsperado, resposta.telefone());
            Assertions.assertEquals(UsuarioProvider.CPF, resposta.cpf());
            Mockito.verify(usuarioRepository, Mockito.times(1)).save(usuario);
            Mockito.verify(usuarioRepository, Mockito.times(telefone != null ? 1 : 0))
                    .existsByTelefoneAndIdUsuarioNot(ArgumentMatchers.anyString(), ArgumentMatchers.anyInt());
        }

        @Test
        @DisplayName("Deve lançar 400 quando nome e telefone são null, sem salvar")
        void deveLancarQuandoNadaInformado() {
            // given
            Mockito.when(usuarioRepository.findById(1)).thenReturn(Optional.of(UsuarioProvider.usuario(1)));
            UsuarioAtualizacaoRequestDTO vazio = UsuarioProvider.atualizacao(null, null);

            // when
            ResponseStatusException excecao = Assertions.assertThrows(
                    ResponseStatusException.class, () -> usuarioService.atualizar(1, vazio));

            // then
            Assertions.assertEquals(HttpStatus.BAD_REQUEST, excecao.getStatusCode());
            Assertions.assertEquals("Informe pelo menos um campo para atualização", excecao.getReason());
            Mockito.verify(usuarioRepository, Mockito.times(0)).save(ArgumentMatchers.any(Usuario.class));
        }

        @Test
        @DisplayName("Deve recusar telefone de outro usuário sem salvar")
        void deveRecusarTelefoneDeOutroUsuario() {
            // given
            Mockito.when(usuarioRepository.findById(1)).thenReturn(Optional.of(UsuarioProvider.usuario(1)));
            Mockito.when(usuarioRepository.existsByTelefoneAndIdUsuarioNot("11911111111", 1)).thenReturn(true);
            UsuarioAtualizacaoRequestDTO dto = UsuarioProvider.atualizacao(null, "11911111111");

            // when
            UsuarioTelefoneExistenteException excecao = Assertions.assertThrows(
                    UsuarioTelefoneExistenteException.class, () -> usuarioService.atualizar(1, dto));

            // then
            Assertions.assertEquals("USUARIO_TELEFONE_EXISTENTE", excecao.getCodigo());
            Mockito.verify(usuarioRepository, Mockito.times(0)).save(ArgumentMatchers.any(Usuario.class));
        }

        @Test
        @DisplayName("Deve falhar com USUARIO_NAO_ENCONTRADO quando não existe")
        void deveFalharQuandoNaoExiste() {
            // given
            Mockito.when(usuarioRepository.findById(99)).thenReturn(Optional.empty());
            UsuarioAtualizacaoRequestDTO dto = UsuarioProvider.atualizacao("Novo Nome", null);

            // when
            UsuarioNaoEncontradoException excecao = Assertions.assertThrows(
                    UsuarioNaoEncontradoException.class, () -> usuarioService.atualizar(99, dto));

            // then
            Assertions.assertEquals("USUARIO_NAO_ENCONTRADO", excecao.getCodigo());
            Mockito.verify(usuarioRepository, Mockito.times(0)).save(ArgumentMatchers.any(Usuario.class));
        }
    }

    @Nested
    @DisplayName("consultarPontos()")
    class consultarPontos {

        @Test
        @DisplayName("Deve somar os pontos sem CANCELADO e PENDENTE e devolver id, nome e pontos")
        void deveSomarPontos() {
            // given
            Mockito.when(usuarioRepository.findById(1)).thenReturn(Optional.of(UsuarioProvider.usuario(1)));
            Mockito.when(pedidoRepository.somarPontosPorUsuario(1, STATUS_SEM_PONTOS)).thenReturn(120L);

            // when
            UsuarioPontosResponseDTO resposta = usuarioService.consultarPontos(1);

            // then
            Assertions.assertEquals(1, resposta.idUsuario());
            Assertions.assertEquals("Cliente Teste", resposta.nome());
            Assertions.assertEquals(120L, resposta.pontosAcumulados());
        }

        @Test
        @DisplayName("Deve descontar os pontos gastos em recompensas (fora CANCELADO) dos pontos ganhos")
        void deveDescontarPontosGastos() {
            // given
            Mockito.when(usuarioRepository.findById(1)).thenReturn(Optional.of(UsuarioProvider.usuario(1)));
            Mockito.when(pedidoRepository.somarPontosPorUsuario(1, STATUS_SEM_PONTOS)).thenReturn(120L);
            Mockito.when(pedidoRepository.somarPontosGastosPorUsuario(1, StatusPedido.CANCELADO)).thenReturn(45L);

            // when
            UsuarioPontosResponseDTO resposta = usuarioService.consultarPontos(1);

            // then
            Assertions.assertEquals(75L, resposta.pontosAcumulados());
        }

        @Test
        @DisplayName("Deve falhar com USUARIO_NAO_ENCONTRADO sem somar pontos")
        void deveFalharQuandoNaoExiste() {
            // given
            Mockito.when(usuarioRepository.findById(99)).thenReturn(Optional.empty());

            // when
            UsuarioNaoEncontradoException excecao = Assertions.assertThrows(
                    UsuarioNaoEncontradoException.class, () -> usuarioService.consultarPontos(99));

            // then
            Assertions.assertEquals("USUARIO_NAO_ENCONTRADO", excecao.getCodigo());
            Mockito.verifyNoInteractions(pedidoRepository);
        }
    }

    @Nested
    @DisplayName("listarPedidosPorUsuario()")
    class listarPedidosPorUsuario {

        @Test
        @DisplayName("Deve devolver os pedidos do usuário no formato detalhado")
        void deveDevolverPedidosDetalhados() {
            // given
            Mockito.when(usuarioRepository.existsById(1)).thenReturn(true);
            Mockito.when(pedidoRepository.buscarPedidosPorUsuario(1))
                    .thenReturn(List.of(UsuarioProvider.pedido(10), UsuarioProvider.pedido(11)));

            // when
            List<PedidoDetalhadoResponseDTO> resposta = usuarioService.listarPedidosPorUsuario(1);

            // then
            Assertions.assertEquals(2, resposta.size());
            Assertions.assertEquals(10, resposta.get(0).idPedido());
            Assertions.assertEquals(new BigDecimal("25.00"), resposta.get(0).valorTotal());
            Assertions.assertEquals(1, resposta.get(0).itens().size());
            Assertions.assertEquals(2, resposta.get(0).itens().get(0).quantidade());
        }

        @Test
        @DisplayName("Deve falhar com USUARIO_NAO_ENCONTRADO sem buscar pedidos")
        void deveFalharQuandoNaoExiste() {
            // given
            Mockito.when(usuarioRepository.existsById(99)).thenReturn(false);

            // when
            UsuarioNaoEncontradoException excecao = Assertions.assertThrows(
                    UsuarioNaoEncontradoException.class, () -> usuarioService.listarPedidosPorUsuario(99));

            // then
            Assertions.assertEquals("USUARIO_NAO_ENCONTRADO", excecao.getCodigo());
            Mockito.verifyNoInteractions(pedidoRepository);
        }
    }

    @Nested
    @DisplayName("buscarResumo()")
    class buscarResumo {

        @Test
        @DisplayName("Deve devolver quantidade, total gasto (só CONCLUIDO), pontos e último pedido")
        void deveDevolverResumo() {
            // given
            Mockito.when(usuarioRepository.findById(1)).thenReturn(Optional.of(UsuarioProvider.usuario(1)));
            Mockito.when(pedidoRepository.countByUsuario_IdUsuario(1)).thenReturn(3L);
            Mockito.when(pedidoRepository.somarPontosPorUsuario(1, STATUS_SEM_PONTOS)).thenReturn(52L);
            Mockito.when(pedidoRepository.somarValorGastoPorUsuario(1, StatusPedido.CONCLUIDO))
                    .thenReturn(new BigDecimal("75.00"));
            Mockito.when(pedidoRepository.findFirstByUsuario_IdUsuarioOrderByDataHoraDescIdPedidoDesc(1))
                    .thenReturn(Optional.of(UsuarioProvider.pedido(12)));

            // when
            UsuarioResumoResponseDTO resposta = usuarioService.buscarResumo(1);

            // then
            Assertions.assertEquals(1, resposta.idUsuario());
            Assertions.assertEquals("Cliente Teste", resposta.nome());
            Assertions.assertEquals(3L, resposta.quantidadePedidos());
            Assertions.assertEquals(new BigDecimal("75.00"), resposta.totalGasto());
            Assertions.assertEquals(52L, resposta.pontosAcumulados());
            Assertions.assertEquals(12, resposta.ultimoPedidoId());
        }

        @Test
        @DisplayName("Deve devolver os pontos acumulados já descontados os pontos gastos em recompensas")
        void deveDescontarPontosGastosNoResumo() {
            // given
            Mockito.when(usuarioRepository.findById(1)).thenReturn(Optional.of(UsuarioProvider.usuario(1)));
            Mockito.when(pedidoRepository.countByUsuario_IdUsuario(1)).thenReturn(3L);
            Mockito.when(pedidoRepository.somarPontosPorUsuario(1, STATUS_SEM_PONTOS)).thenReturn(52L);
            Mockito.when(pedidoRepository.somarPontosGastosPorUsuario(1, StatusPedido.CANCELADO)).thenReturn(20L);
            Mockito.when(pedidoRepository.somarValorGastoPorUsuario(1, StatusPedido.CONCLUIDO))
                    .thenReturn(new BigDecimal("75.00"));
            Mockito.when(pedidoRepository.findFirstByUsuario_IdUsuarioOrderByDataHoraDescIdPedidoDesc(1))
                    .thenReturn(Optional.of(UsuarioProvider.pedido(12)));

            // when
            UsuarioResumoResponseDTO resposta = usuarioService.buscarResumo(1);

            // then
            Assertions.assertEquals(32L, resposta.pontosAcumulados());
        }

        @Test
        @DisplayName("Deve converter total gasto null em 0")
        void deveConverterTotalNullEmZero() {
            // given
            Mockito.when(usuarioRepository.findById(1)).thenReturn(Optional.of(UsuarioProvider.usuario(1)));
            Mockito.when(pedidoRepository.countByUsuario_IdUsuario(1)).thenReturn(1L);
            Mockito.when(pedidoRepository.somarPontosPorUsuario(1, STATUS_SEM_PONTOS)).thenReturn(0L);
            Mockito.when(pedidoRepository.somarValorGastoPorUsuario(1, StatusPedido.CONCLUIDO)).thenReturn(null);
            Mockito.when(pedidoRepository.findFirstByUsuario_IdUsuarioOrderByDataHoraDescIdPedidoDesc(1))
                    .thenReturn(Optional.of(UsuarioProvider.pedido(12)));

            // when
            UsuarioResumoResponseDTO resposta = usuarioService.buscarResumo(1);

            // then
            Assertions.assertEquals(0, BigDecimal.ZERO.compareTo(resposta.totalGasto()));
        }

        @Test
        @DisplayName("Deve devolver último pedido null quando o usuário não tem pedidos")
        void deveDevolverUltimoPedidoNull() {
            // given
            Mockito.when(usuarioRepository.findById(1)).thenReturn(Optional.of(UsuarioProvider.usuario(1)));
            Mockito.when(pedidoRepository.countByUsuario_IdUsuario(1)).thenReturn(0L);
            Mockito.when(pedidoRepository.somarPontosPorUsuario(1, STATUS_SEM_PONTOS)).thenReturn(0L);
            Mockito.when(pedidoRepository.somarValorGastoPorUsuario(1, StatusPedido.CONCLUIDO)).thenReturn(null);
            Mockito.when(pedidoRepository.findFirstByUsuario_IdUsuarioOrderByDataHoraDescIdPedidoDesc(1))
                    .thenReturn(Optional.empty());

            // when
            UsuarioResumoResponseDTO resposta = usuarioService.buscarResumo(1);

            // then
            Assertions.assertNull(resposta.ultimoPedidoId());
            Assertions.assertEquals(0L, resposta.quantidadePedidos());
        }

        @Test
        @DisplayName("Deve falhar com USUARIO_NAO_ENCONTRADO quando não existe")
        void deveFalharQuandoNaoExiste() {
            // given
            Mockito.when(usuarioRepository.findById(99)).thenReturn(Optional.empty());

            // when
            UsuarioNaoEncontradoException excecao = Assertions.assertThrows(
                    UsuarioNaoEncontradoException.class, () -> usuarioService.buscarResumo(99));

            // then
            Assertions.assertEquals("USUARIO_NAO_ENCONTRADO", excecao.getCodigo());
            Mockito.verifyNoInteractions(pedidoRepository);
        }
    }

    @Nested
    @DisplayName("buscarPedidoPorUsuario()")
    class buscarPedidoPorUsuario {

        @Test
        @DisplayName("Deve devolver o pedido do usuário no formato detalhado")
        void deveDevolverPedidoDetalhado() {
            // given
            Pedido pedido = UsuarioProvider.pedido(10);
            Mockito.when(usuarioRepository.existsById(1)).thenReturn(true);
            Mockito.when(pedidoRepository.buscarPedidoPorUsuario(1, 10)).thenReturn(Optional.of(pedido));

            // when
            PedidoDetalhadoResponseDTO resposta = usuarioService.buscarPedidoPorUsuario(1, 10);

            // then
            Assertions.assertEquals(10, resposta.idPedido());
            Assertions.assertEquals(StatusPedido.PAGO, resposta.statusPedido());
            Assertions.assertEquals(26, resposta.pontosGerados());
            Assertions.assertEquals(1, resposta.itens().size());
        }

        @Test
        @DisplayName("Deve falhar com USUARIO_NAO_ENCONTRADO sem buscar o pedido")
        void deveFalharQuandoUsuarioNaoExiste() {
            // given
            Mockito.when(usuarioRepository.existsById(99)).thenReturn(false);

            // when
            UsuarioNaoEncontradoException excecao = Assertions.assertThrows(
                    UsuarioNaoEncontradoException.class, () -> usuarioService.buscarPedidoPorUsuario(99, 10));

            // then
            Assertions.assertEquals("USUARIO_NAO_ENCONTRADO", excecao.getCodigo());
            Mockito.verifyNoInteractions(pedidoRepository);
        }

        @Test
        @DisplayName("Deve lançar 404 quando o pedido não pertence ao usuário")
        void deveLancar404QuandoPedidoNaoPertence() {
            // given
            Mockito.when(usuarioRepository.existsById(1)).thenReturn(true);
            Mockito.when(pedidoRepository.buscarPedidoPorUsuario(1, 55)).thenReturn(Optional.empty());

            // when
            ResponseStatusException excecao = Assertions.assertThrows(
                    ResponseStatusException.class, () -> usuarioService.buscarPedidoPorUsuario(1, 55));

            // then
            Assertions.assertEquals(HttpStatus.NOT_FOUND, excecao.getStatusCode());
            Assertions.assertEquals("Pedido não encontrado para este usuário", excecao.getReason());
        }
    }
}
