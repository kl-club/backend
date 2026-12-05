package kl.club.service.Service;

import kl.club.service.Exception.ComboIndisponivelException;
import kl.club.service.Exception.ComboInvalidoException;
import kl.club.service.Exception.ComboNaoEncontradoException;
import kl.club.service.Exception.ParametroInvalidoException;
import kl.club.service.Exception.PedidoNaoEncontradoException;
import kl.club.service.Exception.PontosInsuficientesException;
import kl.club.service.Exception.RecompensaIndisponivelException;
import kl.club.service.Exception.RecompensaNaoEncontradaException;
import kl.club.service.Exception.RecompensaSemClienteException;
import kl.club.service.Exception.ProdutoIndisponivelException;
import kl.club.service.Exception.ProdutoNaoEncontradoException;
import kl.club.service.Exception.ProdutoRepetidoException;
import kl.club.service.Exception.TransicaoStatusInvalidaException;
import kl.club.service.Exception.UsuarioNaoEncontradoException;
import kl.club.service.Model.DTO.HistoricoFiltroDTO;
import kl.club.service.Model.DTO.ItemComboRequestDTO;
import kl.club.service.Model.DTO.ItemPedidoRequestDTO;
import kl.club.service.Model.DTO.ItemRecompensaRequestDTO;
import kl.club.service.Model.DTO.PaginaResponseDTO;
import kl.club.service.Model.DTO.PedidoHistoricoResponseDTO;
import kl.club.service.Model.DTO.PedidoRequestDTO;
import kl.club.service.Model.DTO.PedidoResponseDTO;
import kl.club.service.Model.Entity.Combo;
import kl.club.service.Model.Entity.ItemPedido;
import kl.club.service.Model.Entity.PedidoCombo;
import kl.club.service.Model.Entity.Pedido;
import kl.club.service.Model.Entity.Produto;
import kl.club.service.Model.Entity.Recompensa;
import kl.club.service.Model.Entity.Usuario;
import kl.club.service.Model.Mapper.ComboMapper;
import kl.club.service.Model.Mapper.ItemPedidoMapper;
import kl.club.service.Model.Mapper.PedidoMapper;
import kl.club.service.Model.enums.StatusPedido;
import kl.club.service.Repository.ComboRepository;
import kl.club.service.Repository.PedidoRepository;
import kl.club.service.Repository.ProdutoRepository;
import kl.club.service.Repository.RecompensaRepository;
import kl.club.service.Repository.UsuarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class PedidoService {

    /** O "dia do pedido" é sempre o de São Paulo, independente do fuso do servidor. */
    static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private static final int TAMANHO_MAXIMO_PAGINA = 50;

    /** Ordem de fila (mais antigos primeiro): colunas de novos, em preparo e prontos. */
    private static final Sort ORDEM_FILA = Sort.by(Sort.Direction.ASC, "dataHora", "idPedido");

    /** Mais recentes primeiro: coluna de concluídos e histórico. */
    private static final Sort ORDEM_MAIS_RECENTES = Sort.by(Sort.Direction.DESC, "dataHora", "idPedido");

    private final PedidoRepository pedidoRepository;
    private final ProdutoRepository produtoRepository;
    private final UsuarioRepository usuarioRepository;
    private final RecompensaRepository recompensaRepository;
    private final ComboRepository comboRepository;

    public PedidoService(PedidoRepository pedidoRepository, ProdutoRepository produtoRepository,
                         UsuarioRepository usuarioRepository, RecompensaRepository recompensaRepository,
                         ComboRepository comboRepository) {
        this.pedidoRepository = pedidoRepository;
        this.produtoRepository = produtoRepository;
        this.usuarioRepository = usuarioRepository;
        this.recompensaRepository = recompensaRepository;
        this.comboRepository = comboRepository;
    }

    /**
     * Cria o pedido e os itens em uma transação. Preço, total, pontos, status e data
     * são sempre calculados aqui, nunca recebidos do cliente.
     * <p>
     * As recompensas (troca de pontos) entram como itens de preço 0 que não geram pontos. Os pontos
     * gastos são debitados na mesma transação, com o cliente travado para não gastar o saldo duas vezes.
     * Um pedido de valor total 0 (só recompensas) nasce PAGO, pois não há o que cobrar.
     */
    @Transactional
    public PedidoResponseDTO criar(PedidoRequestDTO requestDTO) {

        List<ItemPedidoRequestDTO> itensPagos = requestDTO.itens() == null ? List.of() : requestDTO.itens();
        List<ItemRecompensaRequestDTO> itensRecompensa =
                requestDTO.recompensas() == null ? List.of() : requestDTO.recompensas();

        List<ItemComboRequestDTO> itensCombo = requestDTO.combos() == null ? List.of() : requestDTO.combos();

        if (itensPagos.isEmpty() && itensCombo.isEmpty() && itensRecompensa.isEmpty()) {
            throw new ParametroInvalidoException("O pedido deve ter pelo menos 1 item, 1 combo ou 1 recompensa");
        }

        Usuario usuario = itensRecompensa.isEmpty()
                ? buscarUsuario(requestDTO.idUsuario())
                : buscarUsuarioParaTrocarPontos(requestDTO.idUsuario());

        validarProdutosRepetidos(itensPagos);
        validarRecompensasRepetidas(itensRecompensa);
        validarCombosRepetidos(itensCombo);

        Map<Integer, Produto> produtos = buscarProdutosDisponiveis(itensPagos);
        Map<Integer, Recompensa> recompensas = buscarRecompensasDisponiveis(itensRecompensa);
        Map<Integer, Combo> combos = buscarCombosDisponiveis(itensCombo);

        Pedido pedido = PedidoMapper.toEntity(requestDTO);
        pedido.setUsuario(usuario);
        pedido.setDataHora(LocalDateTime.now(FUSO).truncatedTo(ChronoUnit.SECONDS));

        BigDecimal valorTotal = BigDecimal.ZERO;
        int pontos = 0;

        for (ItemPedidoRequestDTO itemDTO : itensPagos) {
            ItemPedido item = ItemPedidoMapper.toEntity(produtos.get(itemDTO.idProduto()), itemDTO.quantidade());
            pedido.adicionarItem(item);

            valorTotal = valorTotal.add(item.calcularValorTotal());
            pontos += item.calcularPontos();
        }

        for (ItemComboRequestDTO itemDTO : itensCombo) {
            PedidoCombo vendido = ComboMapper.toPedidoCombo(combos.get(itemDTO.idCombo()), itemDTO.quantidade());
            pedido.adicionarCombo(vendido);

            valorTotal = valorTotal.add(vendido.calcularValorTotal());
            pontos += vendido.calcularPontos();
        }

        long pontosGastos = 0;

        for (ItemRecompensaRequestDTO itemDTO : itensRecompensa) {
            Recompensa recompensa = recompensas.get(itemDTO.idRecompensa());
            pedido.adicionarItem(ItemPedidoMapper.toRecompensaEntity(recompensa, itemDTO.quantidade()));

            pontosGastos += (long) recompensa.getPontosNecessarios() * itemDTO.quantidade();
        }

        if (pontosGastos > 0) {
            validarSaldo(usuario.getIdUsuario(), pontosGastos);
        }

        pedido.setValorTotal(valorTotal.setScale(2, RoundingMode.HALF_UP));
        // Pedido sem cliente não gera pontos
        pedido.setPontosGerados(usuario == null ? 0 : pontos);
        pedido.setPontosGastos((int) pontosGastos);
        // Total 0 (só recompensas): nada a cobrar, então nasce PAGO mesmo em DINHEIRO
        pedido.setStatusPedido(pedido.getValorTotal().signum() == 0
                ? StatusPedido.PAGO
                : requestDTO.formaPagamento().statusInicial());

        return PedidoMapper.toResponse(pedidoRepository.save(pedido));
    }

    @Transactional(readOnly = true)
    public PedidoResponseDTO buscarPorId(Integer id) {

        Pedido pedido = pedidoRepository.buscarPorIdComItens(id)
                .orElseThrow(PedidoNaoEncontradoException::new);

        return PedidoMapper.toResponse(pedido);
    }

    /** Lista da gestão em ordem de fila: pedidos de hoje nos status informados, mais antigos primeiro. */
    @Transactional(readOnly = true)
    public List<PedidoResponseDTO> listarDoDia(List<StatusPedido> status) {
        return listarDoDia(status, ORDEM_FILA);
    }

    /**
     * Coluna de concluídos da gestão: pedidos CONCLUIDO de hoje, mais recentes primeiro.
     * Ordena pela data do pedido (não há data de conclusão no schema).
     */
    @Transactional(readOnly = true)
    public List<PedidoResponseDTO> listarConcluidosDoDia() {
        return listarDoDia(List.of(StatusPedido.CONCLUIDO), ORDEM_MAIS_RECENTES);
    }

    private List<PedidoResponseDTO> listarDoDia(List<StatusPedido> status, Sort ordem) {

        LocalDateTime inicioDoDia = LocalDate.now(FUSO).atStartOfDay();

        return pedidoRepository.buscarPorStatusNoPeriodo(status, inicioDoDia, inicioDoDia.plusDays(1), ordem)
                .stream()
                .map(PedidoMapper::toResponse)
                .toList();
    }

    /** Move o pedido uma etapa adiante. O próximo status é definido pelo back-end. */
    @Transactional
    public PedidoResponseDTO avancar(Integer id) {

        Pedido pedido = buscarParaAtualizar(id);
        StatusPedido statusAtual = pedido.getStatusPedido();

        StatusPedido proximoStatus = statusAtual.proximo()
                .orElseThrow(() -> new TransicaoStatusInvalidaException(statusAtual == StatusPedido.CANCELADO
                        ? "O pedido #" + id + " foi cancelado e não pode avançar"
                        : "O pedido #" + id + " já foi concluído e não pode avançar"));

        pedido.setStatusPedido(proximoStatus);

        return PedidoMapper.toResponse(pedido);
    }

    /**
     * Cancela um pedido PENDENTE ou PAGO. Os pontos ganhos deixam de contar no saldo do cliente e os
     * pontos gastos em recompensas voltam a ele (pontos_gerados e pontos_gastos não mudam, o saldo
     * ignora pedido CANCELADO). Sem estorno de pagamento: ainda não há integração de pagamentos.
     */
    @Transactional
    public PedidoResponseDTO cancelar(Integer id) {

        Pedido pedido = buscarParaAtualizar(id);
        StatusPedido statusAtual = pedido.getStatusPedido();

        if (!statusAtual.podeSerCancelado()) {
            throw new TransicaoStatusInvalidaException(statusAtual == StatusPedido.CANCELADO
                    ? "O pedido #" + id + " já foi cancelado"
                    : "O pedido #" + id + " está " + statusAtual
                    + " e não pode ser cancelado. Só pedidos PENDENTE ou PAGO podem ser cancelados");
        }

        pedido.setStatusPedido(StatusPedido.CANCELADO);

        return PedidoMapper.toResponse(pedido);
    }

    /**
     * Histórico paginado com filtros opcionais e combináveis, incluindo pedidos de todos os status.
     * Sem ordenarPor: mais recentes primeiro. Com ordenarPor=valor: pelo valor total, com desempate
     * pelo mais recente.
     */
    @Transactional(readOnly = true)
    public PaginaResponseDTO<PedidoHistoricoResponseDTO> listarHistorico(HistoricoFiltroDTO filtro) {

        validarFiltroHistorico(filtro);

        Sort ordenacao = ORDEM_MAIS_RECENTES;

        if (filtro.ordenarPor() != null) {
            Sort.Direction direcao = "asc".equals(filtro.direcao()) ? Sort.Direction.ASC : Sort.Direction.DESC;
            ordenacao = Sort.by(direcao, "valorTotal").and(ORDEM_MAIS_RECENTES);
        }

        String nomeUsuario = filtro.nomeUsuario() == null || filtro.nomeUsuario().isBlank()
                ? null
                : filtro.nomeUsuario().trim();
        LocalDateTime inicio = filtro.dataInicio() == null ? null : filtro.dataInicio().atStartOfDay();
        // dataFim é inclusiva: vai até o início do dia seguinte
        LocalDateTime fim = filtro.dataFim() == null ? null : filtro.dataFim().plusDays(1).atStartOfDay();

        Page<Pedido> pagina = pedidoRepository.buscarHistorico(
                filtro.idPedido(), nomeUsuario, inicio, fim, filtro.modalidade(),
                PageRequest.of(filtro.pagina() - 1, filtro.tamanho(), ordenacao));

        // Carrega itens e produtos dos pedidos da página em uma consulta só
        List<Integer> idsPedidos = pagina.getContent().stream().map(Pedido::getIdPedido).toList();
        if (!idsPedidos.isEmpty()) {
            pedidoRepository.buscarPedidosComItens(idsPedidos);
        }

        List<PedidoHistoricoResponseDTO> conteudo = pagina.getContent()
                .stream()
                .map(PedidoMapper::toHistoricoResponse)
                .toList();

        return new PaginaResponseDTO<>(conteudo, filtro.pagina(), filtro.tamanho(),
                pagina.getTotalElements(), pagina.getTotalPages());
    }

    /** Regras de paginação da API: pagina a partir de 1 e tamanho de 1 a 50. */
    static void validarPaginacao(Integer pagina, Integer tamanho) {

        if (pagina < 1) {
            throw new ParametroInvalidoException("A página deve ser no mínimo 1");
        }

        if (tamanho < 1 || tamanho > TAMANHO_MAXIMO_PAGINA) {
            throw new ParametroInvalidoException("O tamanho deve ser de 1 a " + TAMANHO_MAXIMO_PAGINA);
        }
    }

    private void validarFiltroHistorico(HistoricoFiltroDTO filtro) {

        validarPaginacao(filtro.pagina(), filtro.tamanho());

        if (filtro.dataInicio() != null && filtro.dataFim() != null && filtro.dataInicio().isAfter(filtro.dataFim())) {
            throw new ParametroInvalidoException("A data inicial não pode ser depois da data final");
        }

        if (filtro.ordenarPor() != null && !"valor".equals(filtro.ordenarPor())) {
            throw new ParametroInvalidoException("O ordenarPor só aceita: valor");
        }

        if (filtro.direcao() != null && !"asc".equals(filtro.direcao()) && !"desc".equals(filtro.direcao())) {
            throw new ParametroInvalidoException("A direcao só aceita: asc, desc");
        }
    }

    private Pedido buscarParaAtualizar(Integer id) {
        return pedidoRepository.buscarParaAtualizar(id)
                .orElseThrow(PedidoNaoEncontradoException::new);
    }

    private Usuario buscarUsuario(Integer idUsuario) {

        if (idUsuario == null) {
            return null;
        }

        return usuarioRepository.findById(idUsuario)
                .orElseThrow(UsuarioNaoEncontradoException::new);
    }

    /** Para trocar pontos o cliente é obrigatório. A linha dele é travada até o fim da transação. */
    private Usuario buscarUsuarioParaTrocarPontos(Integer idUsuario) {

        if (idUsuario == null) {
            throw new RecompensaSemClienteException();
        }

        return usuarioRepository.buscarParaAtualizar(idUsuario)
                .orElseThrow(UsuarioNaoEncontradoException::new);
    }

    /** Cada recompensa deve aparecer uma única vez, com a quantidade desejada. */
    private void validarRecompensasRepetidas(List<ItemRecompensaRequestDTO> itens) {

        Set<Integer> idsRecompensas = new HashSet<>();

        for (ItemRecompensaRequestDTO item : itens) {
            if (!idsRecompensas.add(item.idRecompensa())) {
                throw new ParametroInvalidoException("A recompensa " + item.idRecompensa()
                        + " aparece mais de uma vez no pedido. Informe cada recompensa uma única vez, com a quantidade desejada");
            }
        }
    }

    /** Busca todas as recompensas de uma vez e garante que existem, estão ativas e com o produto disponível. */
    private Map<Integer, Recompensa> buscarRecompensasDisponiveis(List<ItemRecompensaRequestDTO> itens) {

        Map<Integer, Recompensa> recompensas = new HashMap<>();

        if (itens.isEmpty()) {
            return recompensas;
        }

        List<Integer> idsRecompensas = itens.stream()
                .map(ItemRecompensaRequestDTO::idRecompensa)
                .toList();

        for (Recompensa recompensa : recompensaRepository.buscarPorIdsComProduto(idsRecompensas)) {
            recompensas.put(recompensa.getIdRecompensa(), recompensa);
        }

        for (Integer idRecompensa : idsRecompensas) {
            Recompensa recompensa = recompensas.get(idRecompensa);

            if (recompensa == null) {
                throw new RecompensaNaoEncontradaException();
            }

            if (!Boolean.TRUE.equals(recompensa.getAtivo())
                    || !Boolean.TRUE.equals(recompensa.getProduto().getDisponibilidade())) {
                throw new RecompensaIndisponivelException(recompensa.getProduto().getNome());
            }
        }

        return recompensas;
    }

    /**
     * Confere o saldo: pontos ganhos (fora de PENDENTE e CANCELADO) menos pontos gastos (fora de CANCELADO).
     * Mesma regra do UsuarioService.
     */
    private void validarSaldo(Integer idUsuario, long pontosNecessarios) {

        long ganhos = pedidoRepository.somarPontosPorUsuario(
                idUsuario, List.of(StatusPedido.CANCELADO, StatusPedido.PENDENTE));
        long gastos = pedidoRepository.somarPontosGastosPorUsuario(idUsuario, StatusPedido.CANCELADO);
        long saldo = ganhos - gastos;

        if (pontosNecessarios > saldo) {
            throw new PontosInsuficientesException(saldo, pontosNecessarios);
        }
    }

    /** Cada combo deve aparecer uma única vez, com a quantidade desejada. */
    private void validarCombosRepetidos(List<ItemComboRequestDTO> itens) {

        Set<Integer> idsCombos = new HashSet<>();

        for (ItemComboRequestDTO item : itens) {
            if (!idsCombos.add(item.idCombo())) {
                throw new ComboInvalidoException("O combo " + item.idCombo()
                        + " aparece mais de uma vez no pedido. Informe cada combo uma única vez, com a quantidade desejada");
            }
        }
    }

    /** Garante que os combos existem, estão ativos e com todos os produtos disponíveis. */
    private Map<Integer, Combo> buscarCombosDisponiveis(List<ItemComboRequestDTO> itens) {

        Map<Integer, Combo> combos = new HashMap<>();

        if (itens.isEmpty()) {
            return combos;
        }

        List<Integer> idsCombos = itens.stream()
                .map(ItemComboRequestDTO::idCombo)
                .toList();

        for (Combo combo : comboRepository.findAllById(idsCombos)) {
            combos.put(combo.getIdCombo(), combo);
        }

        for (Integer idCombo : idsCombos) {
            Combo combo = combos.get(idCombo);

            if (combo == null) {
                throw new ComboNaoEncontradoException();
            }

            // Como nos produtos, a categoria não é verificada
            if (!combo.estaDisponivel()) {
                throw new ComboIndisponivelException(combo.getNome());
            }
        }

        return combos;
    }

    /** Cada produto deve aparecer uma única vez, com a quantidade desejada. */
    private void validarProdutosRepetidos(List<ItemPedidoRequestDTO> itens) {

        Set<Integer> idsProdutos = new HashSet<>();

        for (ItemPedidoRequestDTO item : itens) {
            if (!idsProdutos.add(item.idProduto())) {
                throw new ProdutoRepetidoException(item.idProduto());
            }
        }
    }

    /** Busca todos os produtos de uma vez e garante que existem e estão disponíveis. */
    private Map<Integer, Produto> buscarProdutosDisponiveis(List<ItemPedidoRequestDTO> itens) {

        if (itens.isEmpty()) {
            return new HashMap<>();
        }

        List<Integer> idsProdutos = itens.stream()
                .map(ItemPedidoRequestDTO::idProduto)
                .toList();

        Map<Integer, Produto> produtos = new HashMap<>();
        for (Produto produto : produtoRepository.findAllById(idsProdutos)) {
            produtos.put(produto.getIdProduto(), produto);
        }

        for (Integer idProduto : idsProdutos) {
            Produto produto = produtos.get(idProduto);

            if (produto == null) {
                throw new ProdutoNaoEncontradoException(idProduto);
            }

            // A categoria não é verificada: produto disponível de categoria inativa pode ser pedido
            if (!Boolean.TRUE.equals(produto.getDisponibilidade())) {
                throw new ProdutoIndisponivelException(produto.getNome());
            }
        }

        return produtos;
    }
}
