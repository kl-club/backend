package kl.club.service.Service;

import kl.club.service.Exception.CategoriaNaoEncontradaException;
import kl.club.service.Exception.ProdutoNaoEncontradoException;
import kl.club.service.Exception.ProdutoNomeExistenteException;
import kl.club.service.Model.DTO.ProdutoResponseDTO;
import kl.club.service.Model.Entity.Categoria;
import kl.club.service.Model.Entity.Produto;
import kl.club.service.Repository.CategoriaRepository;
import kl.club.service.Repository.ProdutoRepository;
import kl.club.service.Service.Provider.ProdutoProvider;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class ProdutoServiceTest {

    private static final String PROVIDER = "kl.club.service.Service.Provider.ProdutoProvider#";

    @Mock
    private ProdutoRepository produtoRepository;
    @Mock
    private CategoriaRepository categoriaRepository;
    @InjectMocks
    private ProdutoService produtoService;

    @Nested
    @DisplayName("listar()")
    class listar {

        @ParameterizedTest
        @MethodSource(PROVIDER + "filtrosListagem")
        @DisplayName("Deve repassar os filtros ao repository e converter a lista")
        void deveRepassarFiltros(Integer categoria, Boolean disponibilidade) {
            // given
            Categoria cat = ProdutoProvider.categoria(1, true);
            List<Produto> produtos = List.of(ProdutoProvider.produto(1, cat, true));
            Mockito.when(produtoRepository.listar(categoria, disponibilidade)).thenReturn(produtos);

            // when
            List<ProdutoResponseDTO> resultado = produtoService.listar(categoria, disponibilidade);

            // then
            Assertions.assertEquals(1, resultado.size());
            Assertions.assertEquals("Suco de Laranja", resultado.get(0).nome());
            Mockito.verify(produtoRepository, Mockito.times(1)).listar(categoria, disponibilidade);
        }
    }

    @Nested
    @DisplayName("buscar()")
    class buscar {

        @Test
        @DisplayName("Deve devolver o produto encontrado")
        void deveDevolverProduto() {
            // given
            Produto produto = ProdutoProvider.produto(1, ProdutoProvider.categoria(1, true), true);
            Mockito.when(produtoRepository.findById(1)).thenReturn(Optional.of(produto));

            // when
            ProdutoResponseDTO resultado = produtoService.buscar(1);

            // then
            Assertions.assertEquals(1, resultado.idProduto());
        }

        @Test
        @DisplayName("Deve falhar com PRODUTO_NAO_ENCONTRADO quando não existe")
        void deveFalharQuandoNaoExiste() {
            // given
            Mockito.when(produtoRepository.findById(99)).thenReturn(Optional.empty());

            // when
            ProdutoNaoEncontradoException excecao = Assertions.assertThrows(
                    ProdutoNaoEncontradoException.class,
                    () -> produtoService.buscar(99));

            // then
            Assertions.assertEquals("PRODUTO_NAO_ENCONTRADO", excecao.getCodigo());
        }
    }

    @Nested
    @DisplayName("cadastrar()")
    class cadastrar {

        @Test
        @DisplayName("Deve salvar o produto na categoria informada, com a pontuação do DTO")
        void deveSalvarComPontuacaoDoDto() {
            // given
            Categoria cat = ProdutoProvider.categoria(1, true);
            Mockito.when(categoriaRepository.findById(1)).thenReturn(Optional.of(cat));
            Mockito.when(produtoRepository.existsByNome("Bauru")).thenReturn(false);
            Mockito.when(produtoRepository.save(ArgumentMatchers.any(Produto.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            // when
            ProdutoResponseDTO resultado = produtoService.cadastrar(ProdutoProvider.request(1, "Bauru"));

            // then
            Assertions.assertEquals("Bauru", resultado.nome());
            Assertions.assertEquals(10, resultado.pontuacao());
            Mockito.verify(produtoRepository, Mockito.times(1)).save(ArgumentMatchers.any(Produto.class));
        }

        @Test
        @DisplayName("Deve falhar com CATEGORIA_NAO_ENCONTRADA sem salvar")
        void deveFalharQuandoCategoriaNaoExiste() {
            // given
            Mockito.when(categoriaRepository.findById(99)).thenReturn(Optional.empty());

            // when
            CategoriaNaoEncontradaException excecao = Assertions.assertThrows(
                    CategoriaNaoEncontradaException.class,
                    () -> produtoService.cadastrar(ProdutoProvider.request(99, "Bauru")));

            // then
            Assertions.assertEquals("CATEGORIA_NAO_ENCONTRADA", excecao.getCodigo());
            Mockito.verify(produtoRepository, Mockito.times(0)).save(ArgumentMatchers.any(Produto.class));
        }

        @Test
        @DisplayName("Deve recusar nome já em uso sem salvar")
        void deveRecusarNomeEmUso() {
            // given
            Mockito.when(categoriaRepository.findById(1))
                    .thenReturn(Optional.of(ProdutoProvider.categoria(1, true)));
            Mockito.when(produtoRepository.existsByNome("Bauru")).thenReturn(true);

            // when
            ProdutoNomeExistenteException excecao = Assertions.assertThrows(
                    ProdutoNomeExistenteException.class,
                    () -> produtoService.cadastrar(ProdutoProvider.request(1, "Bauru")));

            // then
            Assertions.assertEquals("PRODUTO_NOME_EXISTENTE", excecao.getCodigo());
            Mockito.verify(produtoRepository, Mockito.times(0)).save(ArgumentMatchers.any(Produto.class));
        }
    }

    @Nested
    @DisplayName("atualizar()")
    class atualizar {

        @Test
        @DisplayName("Deve atualizar os dados e não mexer na disponibilidade")
        void deveAtualizarSemAlterarDisponibilidade() {
            // given
            Categoria cat = ProdutoProvider.categoria(2, true);
            Produto produto = ProdutoProvider.produto(1, ProdutoProvider.categoria(1, true), false);
            Mockito.when(produtoRepository.findById(1)).thenReturn(Optional.of(produto));
            Mockito.when(categoriaRepository.findById(2)).thenReturn(Optional.of(cat));
            Mockito.when(produtoRepository.existsByNomeAndIdProdutoNot("Bauru", 1)).thenReturn(false);
            Mockito.when(produtoRepository.save(produto)).thenReturn(produto);

            // when
            ProdutoResponseDTO resultado = produtoService.atualizar(1, ProdutoProvider.request(2, "Bauru"));

            // then
            Assertions.assertEquals("Bauru", resultado.nome());
            Assertions.assertEquals(cat, produto.getCategoria());
            Assertions.assertFalse(produto.getDisponibilidade());
            Mockito.verify(produtoRepository, Mockito.times(1)).save(produto);
        }

        @Test
        @DisplayName("Deve aceitar o mesmo nome do próprio produto")
        void deveAceitarMesmoNome() {
            // given
            Categoria cat = ProdutoProvider.categoria(1, true);
            Produto produto = ProdutoProvider.produto(1, cat, true);
            Mockito.when(produtoRepository.findById(1)).thenReturn(Optional.of(produto));
            Mockito.when(categoriaRepository.findById(1)).thenReturn(Optional.of(cat));
            Mockito.when(produtoRepository.existsByNomeAndIdProdutoNot("Suco de Laranja", 1)).thenReturn(false);
            Mockito.when(produtoRepository.save(produto)).thenReturn(produto);

            // when
            ProdutoResponseDTO resultado = produtoService.atualizar(1, ProdutoProvider.request(1, "Suco de Laranja"));

            // then
            Assertions.assertEquals("Suco de Laranja", resultado.nome());
            Mockito.verify(produtoRepository, Mockito.times(1)).save(produto);
        }

        @Test
        @DisplayName("Deve falhar com PRODUTO_NAO_ENCONTRADO sem consultar a categoria")
        void deveFalharQuandoProdutoNaoExiste() {
            // given
            Mockito.when(produtoRepository.findById(99)).thenReturn(Optional.empty());

            // when
            ProdutoNaoEncontradoException excecao = Assertions.assertThrows(
                    ProdutoNaoEncontradoException.class,
                    () -> produtoService.atualizar(99, ProdutoProvider.request(1, "Bauru")));

            // then
            Assertions.assertEquals("PRODUTO_NAO_ENCONTRADO", excecao.getCodigo());
            Mockito.verifyNoInteractions(categoriaRepository);
        }

        @Test
        @DisplayName("Deve falhar com CATEGORIA_NAO_ENCONTRADA sem salvar")
        void deveFalharQuandoCategoriaNaoExiste() {
            // given
            Produto produto = ProdutoProvider.produto(1, ProdutoProvider.categoria(1, true), true);
            Mockito.when(produtoRepository.findById(1)).thenReturn(Optional.of(produto));
            Mockito.when(categoriaRepository.findById(99)).thenReturn(Optional.empty());

            // when
            CategoriaNaoEncontradaException excecao = Assertions.assertThrows(
                    CategoriaNaoEncontradaException.class,
                    () -> produtoService.atualizar(1, ProdutoProvider.request(99, "Bauru")));

            // then
            Assertions.assertEquals("CATEGORIA_NAO_ENCONTRADA", excecao.getCodigo());
            Mockito.verify(produtoRepository, Mockito.times(0)).save(ArgumentMatchers.any(Produto.class));
        }

        @Test
        @DisplayName("Deve recusar nome de outro produto sem salvar")
        void deveRecusarNomeDeOutroProduto() {
            // given
            Categoria cat = ProdutoProvider.categoria(1, true);
            Produto produto = ProdutoProvider.produto(1, cat, true);
            Mockito.when(produtoRepository.findById(1)).thenReturn(Optional.of(produto));
            Mockito.when(categoriaRepository.findById(1)).thenReturn(Optional.of(cat));
            Mockito.when(produtoRepository.existsByNomeAndIdProdutoNot("Bauru", 1)).thenReturn(true);

            // when
            ProdutoNomeExistenteException excecao = Assertions.assertThrows(
                    ProdutoNomeExistenteException.class,
                    () -> produtoService.atualizar(1, ProdutoProvider.request(1, "Bauru")));

            // then
            Assertions.assertEquals("PRODUTO_NOME_EXISTENTE", excecao.getCodigo());
            Mockito.verify(produtoRepository, Mockito.times(0)).save(ArgumentMatchers.any(Produto.class));
        }
    }

    @Nested
    @DisplayName("alterarDisponibilidade()")
    class alterarDisponibilidade {

        @ParameterizedTest
        @MethodSource(PROVIDER + "valoresDisponibilidade")
        @DisplayName("Deve ativar e desativar o produto e salvar")
        void deveAtivarEDesativar(Boolean valor) {
            // given
            Produto produto = ProdutoProvider.produto(1, ProdutoProvider.categoria(1, true), !valor);
            Mockito.when(produtoRepository.findById(1)).thenReturn(Optional.of(produto));
            Mockito.when(produtoRepository.save(produto)).thenReturn(produto);

            // when
            ProdutoResponseDTO resultado = produtoService.alterarDisponibilidade(1, ProdutoProvider.disponibilidade(valor));

            // then
            Assertions.assertEquals(valor, resultado.disponibilidade());
            Mockito.verify(produtoRepository, Mockito.times(1)).save(produto);
        }

        @Test
        @DisplayName("Deve falhar com PRODUTO_NAO_ENCONTRADO sem salvar")
        void deveFalharQuandoProdutoNaoExiste() {
            // given
            Mockito.when(produtoRepository.findById(99)).thenReturn(Optional.empty());

            // when
            ProdutoNaoEncontradoException excecao = Assertions.assertThrows(
                    ProdutoNaoEncontradoException.class,
                    () -> produtoService.alterarDisponibilidade(99, ProdutoProvider.disponibilidade(false)));

            // then
            Assertions.assertEquals("PRODUTO_NAO_ENCONTRADO", excecao.getCodigo());
            Mockito.verify(produtoRepository, Mockito.times(0)).save(ArgumentMatchers.any(Produto.class));
        }
    }
}
