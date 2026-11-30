package kl.club.service.Service;

import kl.club.service.Exception.CredenciaisInvalidasException;
import kl.club.service.Exception.FuncionarioEmailExistenteException;
import kl.club.service.Exception.FuncionarioNaoEncontradoException;
import kl.club.service.Exception.SenhaAtualInvalidaException;
import kl.club.service.Model.DTO.FuncionarioResponseDTO;
import kl.club.service.Model.Entity.Funcionario;
import kl.club.service.Model.enums.NivelFuncionario;
import kl.club.service.Repository.FuncionarioRepository;
import kl.club.service.Service.Provider.FuncionarioProvider;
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
class FuncionarioServiceTest {

    private static final String PROVIDER = "kl.club.service.Service.Provider.FuncionarioProvider#";
    private static final String EMAIL = "juliana.ribeiro@klclub.com.br";

    @Mock
    private FuncionarioRepository funcionarioRepository;
    @InjectMocks
    private FuncionarioService funcionarioService;

    @Nested
    @DisplayName("listar()")
    class listar {

        @Test
        @DisplayName("Deve converter todos os funcionários, ativos e inativos")
        void deveConverterTodos() {
            // given
            List<Funcionario> funcionarios = List.of(
                    FuncionarioProvider.funcionario(1, EMAIL, "Senha@123", NivelFuncionario.ADMINISTRADOR, true),
                    FuncionarioProvider.funcionario(2, "outro@klclub.com.br", "Senha@123", NivelFuncionario.OPERACIONAL, false));
            Mockito.when(funcionarioRepository.findAll()).thenReturn(funcionarios);

            // when
            List<FuncionarioResponseDTO> resultado = funcionarioService.listar();

            // then
            Assertions.assertEquals(2, resultado.size());
            Assertions.assertFalse(resultado.get(1).ativo());
        }
    }

    @Nested
    @DisplayName("cadastrar()")
    class cadastrar {

        @ParameterizedTest
        @MethodSource(PROVIDER + "niveis")
        @DisplayName("Deve salvar os dados do DTO, aceitando os dois níveis")
        void deveSalvarComNivel(NivelFuncionario nivel) {
            // given
            Mockito.when(funcionarioRepository.existsByEmail(EMAIL)).thenReturn(false);
            Mockito.when(funcionarioRepository.save(ArgumentMatchers.any(Funcionario.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            // when
            FuncionarioResponseDTO resultado = funcionarioService.cadastrar(FuncionarioProvider.request(EMAIL, nivel));

            // then
            Assertions.assertEquals(EMAIL, resultado.email());
            Assertions.assertEquals(nivel, resultado.nivel());
            Mockito.verify(funcionarioRepository, Mockito.times(1)).save(ArgumentMatchers.any(Funcionario.class));
        }

        @Test
        @DisplayName("Deve recusar email em uso sem salvar")
        void deveRecusarEmailEmUso() {
            // given
            Mockito.when(funcionarioRepository.existsByEmail(EMAIL)).thenReturn(true);

            // when
            FuncionarioEmailExistenteException excecao = Assertions.assertThrows(
                    FuncionarioEmailExistenteException.class,
                    () -> funcionarioService.cadastrar(FuncionarioProvider.request(EMAIL, NivelFuncionario.OPERACIONAL)));

            // then
            Assertions.assertEquals("FUNCIONARIO_EMAIL_EXISTENTE", excecao.getCodigo());
            Mockito.verify(funcionarioRepository, Mockito.times(0)).save(ArgumentMatchers.any(Funcionario.class));
        }
    }

    @Nested
    @DisplayName("atualizar()")
    class atualizar {

        @Test
        @DisplayName("Deve alterar nome, email e nível, sem mexer na senha")
        void deveAlterarSemMexerNaSenha() {
            // given
            Funcionario funcionario = FuncionarioProvider.funcionario(1, EMAIL, "Senha@123", NivelFuncionario.OPERACIONAL, true);
            Mockito.when(funcionarioRepository.findById(1)).thenReturn(Optional.of(funcionario));
            Mockito.when(funcionarioRepository.existsByEmailAndIdFuncionarioNot("novo@klclub.com.br", 1)).thenReturn(false);
            Mockito.when(funcionarioRepository.save(funcionario)).thenReturn(funcionario);

            // when
            FuncionarioResponseDTO resultado = funcionarioService.atualizar(1,
                    FuncionarioProvider.atualizacao("novo@klclub.com.br", NivelFuncionario.ADMINISTRADOR));

            // then
            Assertions.assertEquals("Juliana Nova", resultado.nome());
            Assertions.assertEquals("novo@klclub.com.br", resultado.email());
            Assertions.assertEquals(NivelFuncionario.ADMINISTRADOR, resultado.nivel());
            Assertions.assertEquals("Senha@123", funcionario.getSenha());
        }

        @Test
        @DisplayName("Deve aceitar o mesmo email do próprio funcionário")
        void deveAceitarMesmoEmail() {
            // given
            Funcionario funcionario = FuncionarioProvider.funcionario(1, EMAIL, "Senha@123", NivelFuncionario.OPERACIONAL, true);
            Mockito.when(funcionarioRepository.findById(1)).thenReturn(Optional.of(funcionario));
            Mockito.when(funcionarioRepository.existsByEmailAndIdFuncionarioNot(EMAIL, 1)).thenReturn(false);
            Mockito.when(funcionarioRepository.save(funcionario)).thenReturn(funcionario);

            // when
            FuncionarioResponseDTO resultado = funcionarioService.atualizar(1,
                    FuncionarioProvider.atualizacao(EMAIL, NivelFuncionario.OPERACIONAL));

            // then
            Assertions.assertEquals(EMAIL, resultado.email());
            Mockito.verify(funcionarioRepository, Mockito.times(1)).save(funcionario);
        }

        @Test
        @DisplayName("Deve recusar email de outro funcionário sem salvar")
        void deveRecusarEmailDeOutro() {
            // given
            Funcionario funcionario = FuncionarioProvider.funcionario(1, EMAIL, "Senha@123", NivelFuncionario.OPERACIONAL, true);
            Mockito.when(funcionarioRepository.findById(1)).thenReturn(Optional.of(funcionario));
            Mockito.when(funcionarioRepository.existsByEmailAndIdFuncionarioNot("outro@klclub.com.br", 1)).thenReturn(true);

            // when
            FuncionarioEmailExistenteException excecao = Assertions.assertThrows(
                    FuncionarioEmailExistenteException.class,
                    () -> funcionarioService.atualizar(1,
                            FuncionarioProvider.atualizacao("outro@klclub.com.br", NivelFuncionario.OPERACIONAL)));

            // then
            Assertions.assertEquals("FUNCIONARIO_EMAIL_EXISTENTE", excecao.getCodigo());
            Mockito.verify(funcionarioRepository, Mockito.times(0)).save(ArgumentMatchers.any(Funcionario.class));
        }

        @Test
        @DisplayName("Deve falhar com FUNCIONARIO_NAO_ENCONTRADO quando não existe")
        void deveFalharQuandoNaoExiste() {
            // given
            Mockito.when(funcionarioRepository.findById(99)).thenReturn(Optional.empty());

            // when
            FuncionarioNaoEncontradoException excecao = Assertions.assertThrows(
                    FuncionarioNaoEncontradoException.class,
                    () -> funcionarioService.atualizar(99,
                            FuncionarioProvider.atualizacao(EMAIL, NivelFuncionario.OPERACIONAL)));

            // then
            Assertions.assertEquals("FUNCIONARIO_NAO_ENCONTRADO", excecao.getCodigo());
        }
    }

    @Nested
    @DisplayName("desativar()")
    class desativar {

        @Test
        @DisplayName("Deve marcar ativo como falso e salvar (falso delete)")
        void deveMarcarComoInativo() {
            // given
            Funcionario funcionario = FuncionarioProvider.funcionario(1, EMAIL, "Senha@123", NivelFuncionario.OPERACIONAL, true);
            Mockito.when(funcionarioRepository.findById(1)).thenReturn(Optional.of(funcionario));

            // when
            funcionarioService.desativar(1);

            // then
            Assertions.assertFalse(funcionario.getAtivo());
            Mockito.verify(funcionarioRepository, Mockito.times(1)).save(funcionario);
        }

        @Test
        @DisplayName("Deve falhar com FUNCIONARIO_NAO_ENCONTRADO sem salvar")
        void deveFalharQuandoNaoExiste() {
            // given
            Mockito.when(funcionarioRepository.findById(99)).thenReturn(Optional.empty());

            // when
            FuncionarioNaoEncontradoException excecao = Assertions.assertThrows(
                    FuncionarioNaoEncontradoException.class,
                    () -> funcionarioService.desativar(99));

            // then
            Assertions.assertEquals("FUNCIONARIO_NAO_ENCONTRADO", excecao.getCodigo());
            Mockito.verify(funcionarioRepository, Mockito.times(0)).save(ArgumentMatchers.any(Funcionario.class));
        }
    }

    @Nested
    @DisplayName("trocarSenha()")
    class trocarSenha {

        @Test
        @DisplayName("Deve gravar a nova senha quando a atual confere")
        void deveGravarNovaSenha() {
            // given
            Funcionario funcionario = FuncionarioProvider.funcionario(1, EMAIL, "Senha@123", NivelFuncionario.OPERACIONAL, true);
            Mockito.when(funcionarioRepository.findById(1)).thenReturn(Optional.of(funcionario));

            // when
            funcionarioService.trocarSenha(1, FuncionarioProvider.senha("Senha@123", "NovaSenha@456"));

            // then
            Assertions.assertEquals("NovaSenha@456", funcionario.getSenha());
            Mockito.verify(funcionarioRepository, Mockito.times(1)).save(funcionario);
        }

        @Test
        @DisplayName("Deve recusar senha atual errada sem alterar nem salvar")
        void deveRecusarSenhaAtualErrada() {
            // given
            Funcionario funcionario = FuncionarioProvider.funcionario(1, EMAIL, "Senha@123", NivelFuncionario.OPERACIONAL, true);
            Mockito.when(funcionarioRepository.findById(1)).thenReturn(Optional.of(funcionario));

            // when
            SenhaAtualInvalidaException excecao = Assertions.assertThrows(
                    SenhaAtualInvalidaException.class,
                    () -> funcionarioService.trocarSenha(1, FuncionarioProvider.senha("errada", "NovaSenha@456")));

            // then
            Assertions.assertEquals("SENHA_ATUAL_INVALIDA", excecao.getCodigo());
            Assertions.assertEquals("Senha@123", funcionario.getSenha());
            Mockito.verify(funcionarioRepository, Mockito.times(0)).save(ArgumentMatchers.any(Funcionario.class));
        }

        @Test
        @DisplayName("Deve falhar com FUNCIONARIO_NAO_ENCONTRADO quando não existe")
        void deveFalharQuandoNaoExiste() {
            // given
            Mockito.when(funcionarioRepository.findById(99)).thenReturn(Optional.empty());

            // when
            FuncionarioNaoEncontradoException excecao = Assertions.assertThrows(
                    FuncionarioNaoEncontradoException.class,
                    () -> funcionarioService.trocarSenha(99, FuncionarioProvider.senha("Senha@123", "NovaSenha@456")));

            // then
            Assertions.assertEquals("FUNCIONARIO_NAO_ENCONTRADO", excecao.getCodigo());
        }
    }

    @Nested
    @DisplayName("login()")
    class login {

        @Test
        @DisplayName("Deve devolver o funcionário quando email, senha e status conferem")
        void deveDevolverFuncionario() {
            // given
            Funcionario funcionario = FuncionarioProvider.funcionario(1, EMAIL, "Senha@123", NivelFuncionario.ADMINISTRADOR, true);
            Mockito.when(funcionarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(funcionario));

            // when
            FuncionarioResponseDTO resultado = funcionarioService.login(FuncionarioProvider.login(EMAIL, "Senha@123"));

            // then
            Assertions.assertEquals(1, resultado.idFuncionario());
            Assertions.assertEquals(NivelFuncionario.ADMINISTRADOR, resultado.nivel());
        }

        @Test
        @DisplayName("Deve falhar com CREDENCIAIS_INVALIDAS quando o email não existe")
        void deveFalharComEmailInexistente() {
            // given
            Mockito.when(funcionarioRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

            // when
            CredenciaisInvalidasException excecao = Assertions.assertThrows(
                    CredenciaisInvalidasException.class,
                    () -> funcionarioService.login(FuncionarioProvider.login(EMAIL, "Senha@123")));

            // then
            Assertions.assertEquals("CREDENCIAIS_INVALIDAS", excecao.getCodigo());
            Assertions.assertEquals("Email ou senha inválidos", excecao.getMessage());
        }

        @ParameterizedTest
        @MethodSource(PROVIDER + "loginsInvalidos")
        @DisplayName("Deve falhar com a mesma mensagem para senha errada ou funcionário desativado")
        void deveFalharSemRevelarQualDadoErrou(String senhaTentada, Boolean ativo) {
            // given
            Funcionario funcionario = FuncionarioProvider.funcionario(1, EMAIL, "Senha@123", NivelFuncionario.OPERACIONAL, ativo);
            Mockito.when(funcionarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(funcionario));

            // when
            CredenciaisInvalidasException excecao = Assertions.assertThrows(
                    CredenciaisInvalidasException.class,
                    () -> funcionarioService.login(FuncionarioProvider.login(EMAIL, senhaTentada)));

            // then
            Assertions.assertEquals("CREDENCIAIS_INVALIDAS", excecao.getCodigo());
            Assertions.assertEquals("Email ou senha inválidos", excecao.getMessage());
        }
    }

    @Nested
    @DisplayName("Resposta sem senha")
    class respostaSemSenha {

        @Test
        @DisplayName("Deve não ter componente de senha em FuncionarioResponseDTO")
        void naoDeveTerSenha() {
            // when
            boolean temSenha = java.util.Arrays.stream(FuncionarioResponseDTO.class.getRecordComponents())
                    .anyMatch(componente -> componente.getName().equalsIgnoreCase("senha"));

            // then
            Assertions.assertFalse(temSenha);
        }
    }
}
