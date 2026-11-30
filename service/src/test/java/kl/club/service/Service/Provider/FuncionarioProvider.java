package kl.club.service.Service.Provider;

import kl.club.service.Model.DTO.FuncionarioAtualizacaoRequestDTO;
import kl.club.service.Model.DTO.FuncionarioLoginRequestDTO;
import kl.club.service.Model.DTO.FuncionarioRequestDTO;
import kl.club.service.Model.DTO.FuncionarioSenhaRequestDTO;
import kl.club.service.Model.Entity.Funcionario;
import kl.club.service.Model.enums.NivelFuncionario;
import org.junit.jupiter.params.provider.Arguments;

import java.util.stream.Stream;

/** Dados de teste da FuncionarioService: fábricas de entidades/DTOs e fontes de @MethodSource. */
public final class FuncionarioProvider {

    private FuncionarioProvider() {
    }

    // ----- Fábricas de dados -----

    public static Funcionario funcionario(Integer id, String email, String senha, NivelFuncionario nivel, Boolean ativo) {
        Funcionario funcionario = new Funcionario();
        funcionario.setIdFuncionario(id);
        funcionario.setNome("Juliana Ribeiro");
        funcionario.setEmail(email);
        funcionario.setSenha(senha);
        funcionario.setNivel(nivel);
        funcionario.setAtivo(ativo);
        return funcionario;
    }

    public static FuncionarioRequestDTO request(String email, NivelFuncionario nivel) {
        return new FuncionarioRequestDTO("Juliana Ribeiro", email, "Senha@123", nivel);
    }

    public static FuncionarioAtualizacaoRequestDTO atualizacao(String email, NivelFuncionario nivel) {
        return new FuncionarioAtualizacaoRequestDTO("Juliana Nova", email, nivel);
    }

    public static FuncionarioSenhaRequestDTO senha(String senhaAtual, String novaSenha) {
        return new FuncionarioSenhaRequestDTO(senhaAtual, novaSenha);
    }

    public static FuncionarioLoginRequestDTO login(String email, String senha) {
        return new FuncionarioLoginRequestDTO(email, senha);
    }

    // ----- Fontes de @MethodSource -----

    public static Stream<NivelFuncionario> niveis() {
        return Stream.of(NivelFuncionario.ADMINISTRADOR, NivelFuncionario.OPERACIONAL);
    }

    /** Logins que devem falhar com a mesma mensagem: {senha tentada, funcionário ativo}. */
    public static Stream<Arguments> loginsInvalidos() {
        return Stream.of(
                Arguments.of("SenhaErrada@1", true),
                Arguments.of("Senha@123", false));
    }
}
