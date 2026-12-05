package kl.club.service.Service;

import kl.club.service.Exception.CategoriaNaoEncontradaException;
import kl.club.service.Exception.ComboInvalidoException;
import kl.club.service.Exception.ComboNaoEncontradoException;
import kl.club.service.Exception.ComboNomeExistenteException;
import kl.club.service.Exception.ProdutoNaoEncontradoException;
import kl.club.service.Model.DTO.ComboRequestDTO;
import kl.club.service.Model.DTO.ComboResponseDTO;
import kl.club.service.Model.Entity.Combo;
import kl.club.service.Model.Entity.ComboProduto;
import kl.club.service.Repository.CategoriaRepository;
import kl.club.service.Repository.ComboRepository;
import kl.club.service.Repository.ProdutoRepository;
import kl.club.service.Service.Provider.ComboProvider;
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
class ComboServiceTest {

    private static final String PROVIDER = "kl.club.service.Service.Provider.ComboProvider#";

    @Mock
    private ComboRepository comboRepository;
    @Mock
    private ProdutoRepository produtoRepository;
    @Mock
    private CategoriaRepository categoriaRepository;
    @InjectMocks
    private ComboService comboService;

    private void categoriaExiste() {
        Mockito.when(categoriaRepository.findById(13)).thenReturn(Optional.of(ComboProvider.categoria()));
    }

    private void salvarRetornandoOCombo() {
        Mockito.when(comboRepository.save(ArgumentMatchers.any(Combo.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));
    }

    @Nested
    @DisplayName("listar()")
    class listar {

        @Test
        @DisplayName("Deve repassar os filtros e marcar indisponível o combo com produto indisponível")
        void deveListar() {
            // given
            Mockito.when(comboRepository.listar(13, true)).thenReturn(List.of(
                    ComboProvider.combo(1, ComboProvider.produto(1, true)),
                    ComboProvider.combo(2, ComboProvider.produto(2, true), ComboProvider.produto(3, false))));

            // when
            List<ComboResponseDTO> resultado = comboService.listar(13, true);

            // then
            Assertions.assertTrue(resultado.get(0).disponivel());
            Assertions.assertFalse(resultado.get(1).disponivel());
            Assertions.assertTrue(resultado.get(1).ativo());
        }
    }

    @Nested
    @DisplayName("buscar()")
    class buscar {

        @Test
        @DisplayName("Deve lançar ComboNaoEncontradoException quando o ID não existe")
        void deveLancarQuandoNaoExiste() {
            // given
            Mockito.when(comboRepository.findById(99)).thenReturn(Optional.empty());

            // when
            ComboNaoEncontradoException excecao = Assertions.assertThrows(
                    ComboNaoEncontradoException.class, () -> comboService.buscar(99));

            // then
            Assertions.assertEquals("COMBO_NAO_ENCONTRADO", excecao.getCodigo());
        }
    }

    @Nested
    @DisplayName("cadastrar()")
    class cadastrar {

        @Test
        @DisplayName("Deve cadastrar com os produtos e quantidades, aceitando produto indisponível")
        void deveCadastrar() {
            // given
            categoriaExiste();
            Mockito.when(produtoRepository.findById(1)).thenReturn(Optional.of(ComboProvider.produto(1, true)));
            Mockito.when(produtoRepository.findById(2)).thenReturn(Optional.of(ComboProvider.produto(2, false)));
            salvarRetornandoOCombo();

            // when
            ComboResponseDTO resultado = comboService.cadastrar(
                    ComboProvider.request(ComboProvider.item(1, 1), ComboProvider.item(2, 3)));

            // then
            Assertions.assertEquals(2, resultado.produtos().size());
            Assertions.assertEquals(3, resultado.produtos().get(1).quantidade());
            Assertions.assertEquals(22, resultado.pontuacao());
            Assertions.assertFalse(resultado.disponivel());
        }

        @Test
        @DisplayName("Deve aceitar 2 unidades de um único produto")
        void deveAceitarDuasUnidadesDoMesmoProduto() {
            // given
            categoriaExiste();
            Mockito.when(produtoRepository.findById(1)).thenReturn(Optional.of(ComboProvider.produto(1, true)));
            salvarRetornandoOCombo();

            // when
            ComboResponseDTO resultado = comboService.cadastrar(ComboProvider.request(ComboProvider.item(1, 2)));

            // then
            Assertions.assertEquals(2, resultado.produtos().get(0).quantidade());
        }

        @ParameterizedTest
        @MethodSource(PROVIDER + "composicoesInvalidas")
        @DisplayName("Deve lançar COMBO_INVALIDO para produto repetido ou menos de 2 unidades")
        void deveLancarQuandoComposicaoInvalida(ComboRequestDTO request) {
            // when
            ComboInvalidoException excecao = Assertions.assertThrows(
                    ComboInvalidoException.class, () -> comboService.cadastrar(request));

            // then
            Assertions.assertEquals("COMBO_INVALIDO", excecao.getCodigo());
            Mockito.verify(comboRepository, Mockito.never()).save(ArgumentMatchers.any(Combo.class));
        }

        @Test
        @DisplayName("Deve lançar CategoriaNaoEncontradaException quando a categoria não existe")
        void deveLancarQuandoCategoriaNaoExiste() {
            // given
            Mockito.when(categoriaRepository.findById(13)).thenReturn(Optional.empty());

            // then
            Assertions.assertThrows(CategoriaNaoEncontradaException.class,
                    () -> comboService.cadastrar(ComboProvider.request(ComboProvider.item(1, 2))));
        }

        @Test
        @DisplayName("Deve lançar ComboNomeExistenteException quando o nome já está em uso")
        void deveLancarQuandoNomeExiste() {
            // given
            categoriaExiste();
            Mockito.when(comboRepository.existsByNome("Combo Lanche")).thenReturn(true);

            // when
            ComboNomeExistenteException excecao = Assertions.assertThrows(ComboNomeExistenteException.class,
                    () -> comboService.cadastrar(ComboProvider.request(ComboProvider.item(1, 2))));

            // then
            Assertions.assertEquals("COMBO_NOME_EXISTENTE", excecao.getCodigo());
        }

        @Test
        @DisplayName("Deve lançar ProdutoNaoEncontradoException sem salvar quando um produto não existe")
        void deveLancarQuandoProdutoNaoExiste() {
            // given
            categoriaExiste();
            Mockito.when(produtoRepository.findById(99)).thenReturn(Optional.empty());

            // when
            Assertions.assertThrows(ProdutoNaoEncontradoException.class,
                    () -> comboService.cadastrar(ComboProvider.request(ComboProvider.item(99, 2))));

            // then
            Mockito.verify(comboRepository, Mockito.never()).save(ArgumentMatchers.any(Combo.class));
        }
    }

    @Nested
    @DisplayName("atualizar()")
    class atualizar {

        @Test
        @DisplayName("Deve manter a linha do produto que continua, remover a que saiu e criar a nova")
        void deveAjustarAComposicao() {
            // given: combo com os produtos 1 e 2; passa a ter 1 (3 unidades) e 4
            Combo existente = ComboProvider.combo(5, ComboProvider.produto(1, true), ComboProvider.produto(2, true));
            ComboProduto linhaDoProduto1 = existente.getProdutos().get(0);
            Mockito.when(comboRepository.findById(5)).thenReturn(Optional.of(existente));
            categoriaExiste();
            Mockito.when(produtoRepository.findById(4)).thenReturn(Optional.of(ComboProvider.produto(4, true)));
            salvarRetornandoOCombo();

            // when
            ComboResponseDTO resultado = comboService.atualizar(5,
                    ComboProvider.request(ComboProvider.item(1, 3), ComboProvider.item(4, 1)));

            // then
            Assertions.assertSame(linhaDoProduto1, existente.getProdutos().get(0));
            Assertions.assertEquals(3, linhaDoProduto1.getQuantidade());
            Assertions.assertEquals(List.of(1, 4), resultado.produtos().stream()
                    .map(item -> item.produto().idProduto()).toList());
            Mockito.verify(produtoRepository, Mockito.never()).findById(1);
        }

        @Test
        @DisplayName("Deve lançar ComboNomeExistenteException quando outro combo usa o nome")
        void deveLancarQuandoNomeEmUso() {
            // given
            Mockito.when(comboRepository.findById(5))
                    .thenReturn(Optional.of(ComboProvider.combo(5, ComboProvider.produto(1, true))));
            categoriaExiste();
            Mockito.when(comboRepository.existsByNomeAndIdComboNot("Combo Lanche", 5)).thenReturn(true);

            // then
            Assertions.assertThrows(ComboNomeExistenteException.class,
                    () -> comboService.atualizar(5, ComboProvider.request(ComboProvider.item(1, 2))));
        }
    }

    @Nested
    @DisplayName("alterarAtivo()")
    class alterarAtivo {

        @Test
        @DisplayName("Deve desativar o combo, que passa a indisponível")
        void deveDesativar() {
            // given
            Mockito.when(comboRepository.findById(5))
                    .thenReturn(Optional.of(ComboProvider.combo(5, ComboProvider.produto(1, true))));
            salvarRetornandoOCombo();

            // when
            ComboResponseDTO resultado = comboService.alterarAtivo(5, ComboProvider.ativo(false));

            // then
            Assertions.assertFalse(resultado.ativo());
            Assertions.assertFalse(resultado.disponivel());
        }
    }
}
