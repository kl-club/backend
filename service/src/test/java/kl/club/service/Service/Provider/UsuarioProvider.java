package kl.club.service.Service.Provider;

import kl.club.service.Model.DTO.UsuarioAtualizacaoRequestDTO;
import kl.club.service.Model.DTO.UsuarioAutenticacaoRequestDTO;
import kl.club.service.Model.DTO.UsuarioRequestDTO;
import kl.club.service.Model.Entity.Categoria;
import kl.club.service.Model.Entity.ItemPedido;
import kl.club.service.Model.Entity.Pedido;
import kl.club.service.Model.Entity.Produto;
import kl.club.service.Model.Entity.Usuario;
import kl.club.service.Model.enums.FormaPagamento;
import kl.club.service.Model.enums.Modalidade;
import kl.club.service.Model.enums.StatusPedido;
import org.junit.jupiter.params.provider.Arguments;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.stream.Stream;

/** Dados de teste da UsuarioService: fábricas de entidades/DTOs e fontes de @MethodSource. */
public final class UsuarioProvider {

    public static final String CPF = "52998224725";
    public static final String TELEFONE = "11900000000";

    private UsuarioProvider() {
    }

    // ----- Fábricas de dados -----

    public static Usuario usuario(Integer id) {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(id);
        usuario.setNome("Cliente Teste");
        usuario.setCpf(CPF);
        usuario.setTelefone(TELEFONE);
        usuario.setPedidos(new ArrayList<>());
        return usuario;
    }

    /** Usuário com um pedido (com um item) para cada id informado. */
    public static Usuario usuarioComPedidos(Integer id, Integer... idsPedidos) {
        Usuario usuario = usuario(id);
        for (Integer idPedido : idsPedidos) {
            Pedido pedido = pedido(idPedido);
            pedido.setUsuario(usuario);
            usuario.getPedidos().add(pedido);
        }
        return usuario;
    }

    /** Pedido PAGO de R$ 25,00 e 26 pontos, com um item de 2 unidades. */
    public static Pedido pedido(Integer id) {
        Pedido pedido = new Pedido(id, LocalDateTime.of(2026, 11, 20, 12, 0), Modalidade.LOCAL,
                StatusPedido.PAGO, FormaPagamento.PIX, new BigDecimal("25.00"), 26, null, null);
        Categoria categoria = new Categoria();
        categoria.setIdCategoria(1);
        categoria.setNome("Bebidas");
        categoria.setAtivo(true);
        Produto produto = new Produto();
        produto.setIdProduto(1);
        produto.setCategoria(categoria);
        produto.setNome("Suco de Laranja");
        produto.setPreco(new BigDecimal("12.50"));
        produto.setPontuacao(13);
        pedido.adicionarItem(new ItemPedido(id * 10, pedido, produto, 2, new BigDecimal("12.50"), 13));
        return pedido;
    }

    public static UsuarioRequestDTO cadastroRequest() {
        return new UsuarioRequestDTO("Cliente Teste", CPF, TELEFONE);
    }

    public static UsuarioAutenticacaoRequestDTO loginRequest(String cpf) {
        return new UsuarioAutenticacaoRequestDTO(cpf);
    }

    public static UsuarioAtualizacaoRequestDTO atualizacao(String nome, String telefone) {
        return new UsuarioAtualizacaoRequestDTO(nome, telefone);
    }

    // ----- Fontes de @MethodSource -----

    /** cpf, telefone: nenhum dos dois informado de verdade. */
    public static Stream<Arguments> cpfETelefoneVazios() {
        return Stream.of(
                Arguments.of(null, null),
                Arguments.of("", null),
                Arguments.of(null, ""),
                Arguments.of("  ", "  ")
        );
    }

    /** nome, telefone: pelo menos um informado. */
    public static Stream<Arguments> atualizacoesValidas() {
        return Stream.of(
                Arguments.of("Novo Nome", null),
                Arguments.of(null, "11911111111"),
                Arguments.of("Novo Nome", "11911111111")
        );
    }
}
