package kl.club.service.Service;

import kl.club.service.Exception.ProdutoNaoEncontradoException;
import kl.club.service.Exception.RecompensaNaoEncontradaException;
import kl.club.service.Exception.RecompensaProdutoExistenteException;
import kl.club.service.Model.DTO.RecompensaResponseDTO;
import kl.club.service.Model.Entity.Recompensa;
import kl.club.service.Repository.ProdutoRepository;
import kl.club.service.Repository.RecompensaRepository;
import kl.club.service.Service.Provider.RecompensaProvider;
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

import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class RecompensaServiceTest {

    private static final String PROVIDER = "kl.club.service.Service.Provider.RecompensaProvider#";

    @Mock
    private RecompensaRepository recompensaRepository;
    @Mock
    private ProdutoRepository produtoRepository;
    @InjectMocks
    private RecompensaService recompensaService;

    @Nested
    @DisplayName("listar()")
    class listar {

        @Test
        @DisplayName("Deve converter as recompensas com o produto e repassar o filtro de ativo")
        void deveConverterAsRecompensas() {
            // given
            Mockito.when(recompensaRepository.listar(true)).thenReturn(List.of(
                    RecompensaProvider.recompensa(1, 18, 20, true)));

            // when
            List<RecompensaResponseDTO> resultado = recompensaService.listar(true);

            // then
            Assertions.assertEquals(1, resultado.size());
            Assertions.assertEquals(20, resultado.get(0).pontosNecessarios());
            Assertions.assertEquals("Bauru", resultado.get(0).produto().nome());
            Assertions.assertTrue(resultado.get(0).ativo());
        }

        @Test
        @DisplayName("Deve devolver lista vazia quando não há recompensas")
        void deveDevolverListaVazia() {
            // given
            Mockito.when(recompensaRepository.listar(null)).thenReturn(List.of());

            // when
            List<RecompensaResponseDTO> resultado = recompensaService.listar(null);

            // then
            Assertions.assertTrue(resultado.isEmpty());
        }
    }

    @Nested
    @DisplayName("buscar()")
    class buscar {

        @Test
        @DisplayName("Deve devolver a recompensa pelo ID")
        void deveDevolverARecompensa() {
            // given
            Mockito.when(recompensaRepository.buscarPorIdComProduto(1))
                    .thenReturn(Optional.of(RecompensaProvider.recompensa(1, 18, 20, true)));

            // when
            RecompensaResponseDTO resultado = recompensaService.buscar(1);

            // then
            Assertions.assertEquals(1, resultado.idRecompensa());
        }

        @Test
        @DisplayName("Deve lançar RecompensaNaoEncontradaException quando o ID não existe")
        void deveLancarQuandoNaoExiste() {
            // given
            Mockito.when(recompensaRepository.buscarPorIdComProduto(99)).thenReturn(Optional.empty());

            // when
            RecompensaNaoEncontradaException excecao = Assertions.assertThrows(
                    RecompensaNaoEncontradaException.class, () -> recompensaService.buscar(99));

            // then
            Assertions.assertEquals("RECOMPENSA_NAO_ENCONTRADA", excecao.getCodigo());
        }
    }

    @Nested
    @DisplayName("cadastrar()")
    class cadastrar {

        @Test
        @DisplayName("Deve cadastrar a recompensa com o produto e o custo informados")
        void deveCadastrar() {
            // given
            Mockito.when(produtoRepository.findById(18)).thenReturn(Optional.of(RecompensaProvider.produto(18)));
            Mockito.when(recompensaRepository.existsByProduto_IdProduto(18)).thenReturn(false);
            Mockito.when(recompensaRepository.save(ArgumentMatchers.any(Recompensa.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            // when
            RecompensaResponseDTO resultado = recompensaService.cadastrar(RecompensaProvider.request(18, 20));

            // then
            ArgumentCaptor<Recompensa> captor = ArgumentCaptor.forClass(Recompensa.class);
            Mockito.verify(recompensaRepository, Mockito.times(1)).save(captor.capture());
            Assertions.assertEquals(18, captor.getValue().getProduto().getIdProduto());
            Assertions.assertEquals(20, resultado.pontosNecessarios());
            Assertions.assertEquals("Bauru", resultado.produto().nome());
        }

        @Test
        @DisplayName("Deve lançar ProdutoNaoEncontradoException sem salvar quando o produto não existe")
        void deveLancarQuandoProdutoNaoExiste() {
            // given
            Mockito.when(produtoRepository.findById(99)).thenReturn(Optional.empty());

            // when
            Assertions.assertThrows(ProdutoNaoEncontradoException.class,
                    () -> recompensaService.cadastrar(RecompensaProvider.request(99, 20)));

            // then
            Mockito.verify(recompensaRepository, Mockito.never()).save(ArgumentMatchers.any(Recompensa.class));
        }

        @Test
        @DisplayName("Deve lançar RecompensaProdutoExistenteException sem salvar quando o produto já tem recompensa")
        void deveLancarQuandoProdutoJaTemRecompensa() {
            // given
            Mockito.when(produtoRepository.findById(18)).thenReturn(Optional.of(RecompensaProvider.produto(18)));
            Mockito.when(recompensaRepository.existsByProduto_IdProduto(18)).thenReturn(true);

            // when
            RecompensaProdutoExistenteException excecao = Assertions.assertThrows(
                    RecompensaProdutoExistenteException.class,
                    () -> recompensaService.cadastrar(RecompensaProvider.request(18, 20)));

            // then
            Assertions.assertEquals("RECOMPENSA_JA_CADASTRADA", excecao.getCodigo());
            Mockito.verify(recompensaRepository, Mockito.never()).save(ArgumentMatchers.any(Recompensa.class));
        }
    }

    @Nested
    @DisplayName("atualizar()")
    class atualizar {

        @Test
        @DisplayName("Deve atualizar o produto e o custo sem mexer no status")
        void deveAtualizar() {
            // given
            Recompensa existente = RecompensaProvider.recompensa(1, 18, 20, false);
            Mockito.when(recompensaRepository.buscarPorIdComProduto(1)).thenReturn(Optional.of(existente));
            Mockito.when(produtoRepository.findById(5)).thenReturn(Optional.of(RecompensaProvider.produto(5)));
            Mockito.when(recompensaRepository.existsByProduto_IdProdutoAndIdRecompensaNot(5, 1)).thenReturn(false);
            Mockito.when(recompensaRepository.save(existente)).thenReturn(existente);

            // when
            RecompensaResponseDTO resultado = recompensaService.atualizar(1, RecompensaProvider.request(5, 30));

            // then
            Assertions.assertEquals(5, resultado.produto().idProduto());
            Assertions.assertEquals(30, resultado.pontosNecessarios());
            Assertions.assertFalse(resultado.ativo());
        }

        @Test
        @DisplayName("Deve lançar RecompensaNaoEncontradaException quando o ID não existe")
        void deveLancarQuandoNaoExiste() {
            // given
            Mockito.when(recompensaRepository.buscarPorIdComProduto(99)).thenReturn(Optional.empty());

            // when
            Assertions.assertThrows(RecompensaNaoEncontradaException.class,
                    () -> recompensaService.atualizar(99, RecompensaProvider.request(18, 20)));

            // then
            Mockito.verify(recompensaRepository, Mockito.never()).save(ArgumentMatchers.any(Recompensa.class));
        }

        @Test
        @DisplayName("Deve lançar ProdutoNaoEncontradoException quando o novo produto não existe")
        void deveLancarQuandoProdutoNaoExiste() {
            // given
            Mockito.when(recompensaRepository.buscarPorIdComProduto(1))
                    .thenReturn(Optional.of(RecompensaProvider.recompensa(1, 18, 20, true)));
            Mockito.when(produtoRepository.findById(99)).thenReturn(Optional.empty());

            // then
            Assertions.assertThrows(ProdutoNaoEncontradoException.class,
                    () -> recompensaService.atualizar(1, RecompensaProvider.request(99, 20)));
        }

        @Test
        @DisplayName("Deve lançar RecompensaProdutoExistenteException quando outro registro já usa o produto")
        void deveLancarQuandoOutraRecompensaUsaOProduto() {
            // given
            Mockito.when(recompensaRepository.buscarPorIdComProduto(1))
                    .thenReturn(Optional.of(RecompensaProvider.recompensa(1, 18, 20, true)));
            Mockito.when(produtoRepository.findById(5)).thenReturn(Optional.of(RecompensaProvider.produto(5)));
            Mockito.when(recompensaRepository.existsByProduto_IdProdutoAndIdRecompensaNot(5, 1)).thenReturn(true);

            // when
            Assertions.assertThrows(RecompensaProdutoExistenteException.class,
                    () -> recompensaService.atualizar(1, RecompensaProvider.request(5, 20)));

            // then
            Mockito.verify(recompensaRepository, Mockito.never()).save(ArgumentMatchers.any(Recompensa.class));
        }
    }

    @Nested
    @DisplayName("alterarAtivo()")
    class alterarAtivo {

        @ParameterizedTest
        @MethodSource(PROVIDER + "valoresAtivo")
        @DisplayName("Deve gravar o status informado")
        void deveGravarOStatus(Boolean ativo) {
            // given
            Recompensa existente = RecompensaProvider.recompensa(1, 18, 20, !ativo);
            Mockito.when(recompensaRepository.buscarPorIdComProduto(1)).thenReturn(Optional.of(existente));
            Mockito.when(recompensaRepository.save(existente)).thenReturn(existente);

            // when
            RecompensaResponseDTO resultado = recompensaService.alterarAtivo(1, RecompensaProvider.ativo(ativo));

            // then
            Assertions.assertEquals(ativo, resultado.ativo());
        }

        @Test
        @DisplayName("Deve lançar RecompensaNaoEncontradaException quando o ID não existe")
        void deveLancarQuandoNaoExiste() {
            // given
            Mockito.when(recompensaRepository.buscarPorIdComProduto(99)).thenReturn(Optional.empty());

            // then
            Assertions.assertThrows(RecompensaNaoEncontradaException.class,
                    () -> recompensaService.alterarAtivo(99, RecompensaProvider.ativo(true)));
        }
    }
}
