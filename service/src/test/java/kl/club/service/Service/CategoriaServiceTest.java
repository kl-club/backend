package kl.club.service.Service;

import kl.club.service.Exception.CategoriaNaoEncontradaException;
import kl.club.service.Exception.CategoriaNomeExistenteException;
import kl.club.service.Model.Entity.Categoria;
import kl.club.service.Model.DTO.CategoriaResponseDTO;
import kl.club.service.Repository.CategoriaRepository;
import kl.club.service.Service.Provider.CategoriaProvider;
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
class CategoriaServiceTest {

    private static final String PROVIDER = "kl.club.service.Service.Provider.CategoriaProvider#";

    @Mock
    private CategoriaRepository categoriaRepository;
    @InjectMocks
    private CategoriaService categoriaService;

    @Nested
    @DisplayName("listar()")
    class listar {

        @Test
        @DisplayName("Deve converter todas as categorias, ativas e inativas")
        void deveConverterTodasAsCategorias() {
            // given
            List<Categoria> categorias = List.of(
                    CategoriaProvider.categoria(1, "Bebidas", true),
                    CategoriaProvider.categoria(2, "Sobremesas", false));
            Mockito.when(categoriaRepository.findAll()).thenReturn(categorias);

            // when
            List<CategoriaResponseDTO> resultado = categoriaService.listar();

            // then
            Assertions.assertEquals(2, resultado.size());
            Assertions.assertEquals("Bebidas", resultado.get(0).nome());
            Assertions.assertFalse(resultado.get(1).ativo());
        }

        @Test
        @DisplayName("Deve devolver lista vazia quando não há categorias")
        void deveDevolverListaVazia() {
            // given
            Mockito.when(categoriaRepository.findAll()).thenReturn(List.of());

            // when
            List<CategoriaResponseDTO> resultado = categoriaService.listar();

            // then
            Assertions.assertTrue(resultado.isEmpty());
        }
    }

    @Nested
    @DisplayName("cadastrar()")
    class cadastrar {

        @Test
        @DisplayName("Deve salvar a categoria com o nome do DTO e devolver a resposta")
        void deveSalvarCategoria() {
            // given
            Mockito.when(categoriaRepository.existsByNome("Bebidas")).thenReturn(false);
            Mockito.when(categoriaRepository.save(ArgumentMatchers.any(Categoria.class)))
                    .thenAnswer(invocation -> {
                        Categoria salva = invocation.getArgument(0);
                        salva.setIdCategoria(7);
                        return salva;
                    });

            // when
            CategoriaResponseDTO resultado = categoriaService.cadastrar(CategoriaProvider.request("Bebidas"));

            // then
            Assertions.assertEquals(7, resultado.idCategoria());
            Assertions.assertEquals("Bebidas", resultado.nome());
            Mockito.verify(categoriaRepository, Mockito.times(1)).save(ArgumentMatchers.any(Categoria.class));
        }

        @Test
        @DisplayName("Deve recusar nome já em uso sem salvar")
        void deveRecusarNomeEmUso() {
            // given
            Mockito.when(categoriaRepository.existsByNome("Bebidas")).thenReturn(true);

            // when
            CategoriaNomeExistenteException excecao = Assertions.assertThrows(
                    CategoriaNomeExistenteException.class,
                    () -> categoriaService.cadastrar(CategoriaProvider.request("Bebidas")));

            // then
            Assertions.assertEquals("CATEGORIA_NOME_EXISTENTE", excecao.getCodigo());
            Mockito.verify(categoriaRepository, Mockito.times(0)).save(ArgumentMatchers.any(Categoria.class));
        }
    }

    @Nested
    @DisplayName("atualizar()")
    class atualizar {

        @Test
        @DisplayName("Deve alterar o nome e salvar")
        void deveAlterarNome() {
            // given
            Categoria categoria = CategoriaProvider.categoria(1, "Bebidas", true);
            Mockito.when(categoriaRepository.findById(1)).thenReturn(Optional.of(categoria));
            Mockito.when(categoriaRepository.existsByNomeAndIdCategoriaNot("Bebidas Geladas", 1)).thenReturn(false);
            Mockito.when(categoriaRepository.save(categoria)).thenReturn(categoria);

            // when
            CategoriaResponseDTO resultado = categoriaService.atualizar(1, CategoriaProvider.request("Bebidas Geladas"));

            // then
            Assertions.assertEquals("Bebidas Geladas", resultado.nome());
            Mockito.verify(categoriaRepository, Mockito.times(1)).save(categoria);
        }

        @Test
        @DisplayName("Deve aceitar o mesmo nome da própria categoria")
        void deveAceitarMesmoNomeDaPropriaCategoria() {
            // given
            Categoria categoria = CategoriaProvider.categoria(1, "Bebidas", true);
            Mockito.when(categoriaRepository.findById(1)).thenReturn(Optional.of(categoria));
            Mockito.when(categoriaRepository.existsByNomeAndIdCategoriaNot("Bebidas", 1)).thenReturn(false);
            Mockito.when(categoriaRepository.save(categoria)).thenReturn(categoria);

            // when
            CategoriaResponseDTO resultado = categoriaService.atualizar(1, CategoriaProvider.request("Bebidas"));

            // then
            Assertions.assertEquals("Bebidas", resultado.nome());
            Mockito.verify(categoriaRepository, Mockito.times(1)).save(categoria);
        }

        @Test
        @DisplayName("Deve recusar nome de outra categoria sem salvar")
        void deveRecusarNomeDeOutraCategoria() {
            // given
            Categoria categoria = CategoriaProvider.categoria(1, "Bebidas", true);
            Mockito.when(categoriaRepository.findById(1)).thenReturn(Optional.of(categoria));
            Mockito.when(categoriaRepository.existsByNomeAndIdCategoriaNot("Sobremesas", 1)).thenReturn(true);

            // when
            CategoriaNomeExistenteException excecao = Assertions.assertThrows(
                    CategoriaNomeExistenteException.class,
                    () -> categoriaService.atualizar(1, CategoriaProvider.request("Sobremesas")));

            // then
            Assertions.assertEquals("CATEGORIA_NOME_EXISTENTE", excecao.getCodigo());
            Mockito.verify(categoriaRepository, Mockito.times(0)).save(ArgumentMatchers.any(Categoria.class));
        }

        @Test
        @DisplayName("Deve falhar com CATEGORIA_NAO_ENCONTRADA sem checar o nome")
        void deveFalharQuandoCategoriaNaoExiste() {
            // given
            Mockito.when(categoriaRepository.findById(99)).thenReturn(Optional.empty());

            // when
            CategoriaNaoEncontradaException excecao = Assertions.assertThrows(
                    CategoriaNaoEncontradaException.class,
                    () -> categoriaService.atualizar(99, CategoriaProvider.request("Qualquer")));

            // then
            Assertions.assertEquals("CATEGORIA_NAO_ENCONTRADA", excecao.getCodigo());
            Mockito.verify(categoriaRepository, Mockito.times(0))
                    .existsByNomeAndIdCategoriaNot(ArgumentMatchers.anyString(), ArgumentMatchers.anyInt());
            Mockito.verify(categoriaRepository, Mockito.times(0)).save(ArgumentMatchers.any(Categoria.class));
        }
    }

    @Nested
    @DisplayName("alterarAtivo()")
    class alterarAtivo {

        @ParameterizedTest
        @MethodSource(PROVIDER + "valoresAtivo")
        @DisplayName("Deve ativar e desativar a categoria e salvar")
        void deveAtivarEDesativar(Boolean valor) {
            // given
            Categoria categoria = CategoriaProvider.categoria(1, "Bebidas", !valor);
            Mockito.when(categoriaRepository.findById(1)).thenReturn(Optional.of(categoria));
            Mockito.when(categoriaRepository.save(categoria)).thenReturn(categoria);

            // when
            CategoriaResponseDTO resultado = categoriaService.alterarAtivo(1, CategoriaProvider.ativo(valor));

            // then
            Assertions.assertEquals(valor, resultado.ativo());
            Mockito.verify(categoriaRepository, Mockito.times(1)).save(categoria);
        }

        @Test
        @DisplayName("Deve falhar com CATEGORIA_NAO_ENCONTRADA sem salvar")
        void deveFalharQuandoCategoriaNaoExiste() {
            // given
            Mockito.when(categoriaRepository.findById(99)).thenReturn(Optional.empty());

            // when
            CategoriaNaoEncontradaException excecao = Assertions.assertThrows(
                    CategoriaNaoEncontradaException.class,
                    () -> categoriaService.alterarAtivo(99, CategoriaProvider.ativo(false)));

            // then
            Assertions.assertEquals("CATEGORIA_NAO_ENCONTRADA", excecao.getCodigo());
            Mockito.verify(categoriaRepository, Mockito.times(0)).save(ArgumentMatchers.any(Categoria.class));
        }
    }
}
