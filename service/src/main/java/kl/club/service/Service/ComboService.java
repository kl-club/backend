package kl.club.service.Service;

import kl.club.service.Exception.CategoriaNaoEncontradaException;
import kl.club.service.Exception.ComboInvalidoException;
import kl.club.service.Exception.ComboNaoEncontradoException;
import kl.club.service.Exception.ComboNomeExistenteException;
import kl.club.service.Exception.ProdutoNaoEncontradoException;
import kl.club.service.Model.DTO.ComboAtivoRequestDTO;
import kl.club.service.Model.DTO.ComboProdutoRequestDTO;
import kl.club.service.Model.DTO.ComboRequestDTO;
import kl.club.service.Model.DTO.ComboResponseDTO;
import kl.club.service.Model.Entity.Categoria;
import kl.club.service.Model.Entity.Combo;
import kl.club.service.Model.Entity.ComboProduto;
import kl.club.service.Model.Entity.Produto;
import kl.club.service.Model.Mapper.ComboMapper;
import kl.club.service.Repository.CategoriaRepository;
import kl.club.service.Repository.ComboRepository;
import kl.club.service.Repository.ProdutoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ComboService {

    private static final int UNIDADES_MINIMAS = 2;

    private final ComboRepository comboRepository;
    private final ProdutoRepository produtoRepository;
    private final CategoriaRepository categoriaRepository;

    public ComboService(ComboRepository comboRepository, ProdutoRepository produtoRepository,
                        CategoriaRepository categoriaRepository) {
        this.comboRepository = comboRepository;
        this.produtoRepository = produtoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    @Transactional(readOnly = true)
    public List<ComboResponseDTO> listar(Integer categoria, Boolean ativo) {
        return ComboMapper.toResponse(comboRepository.listar(categoria, ativo));
    }

    @Transactional(readOnly = true)
    public ComboResponseDTO buscar(Integer id) {
        return ComboMapper.toResponse(buscarPorId(id));
    }

    @Transactional
    public ComboResponseDTO cadastrar(ComboRequestDTO requestDTO) {

        validarComposicao(requestDTO.produtos());
        Categoria categoria = buscarCategoria(requestDTO.idCategoria());

        if (comboRepository.existsByNome(requestDTO.nome())) {
            throw new ComboNomeExistenteException();
        }

        Combo combo = ComboMapper.toEntity(requestDTO, categoria);
        definirProdutos(combo, requestDTO.produtos());

        return ComboMapper.toResponse(comboRepository.save(combo));
    }

    @Transactional
    public ComboResponseDTO atualizar(Integer id, ComboRequestDTO requestDTO) {

        Combo combo = buscarPorId(id);
        validarComposicao(requestDTO.produtos());
        Categoria categoria = buscarCategoria(requestDTO.idCategoria());

        if (comboRepository.existsByNomeAndIdComboNot(requestDTO.nome(), id)) {
            throw new ComboNomeExistenteException();
        }

        ComboMapper.copiar(requestDTO, categoria, combo);
        definirProdutos(combo, requestDTO.produtos());

        return ComboMapper.toResponse(comboRepository.save(combo));
    }

    @Transactional
    public ComboResponseDTO alterarAtivo(Integer id, ComboAtivoRequestDTO requestDTO) {

        Combo combo = buscarPorId(id);

        combo.setAtivo(requestDTO.ativo());

        return ComboMapper.toResponse(comboRepository.save(combo));
    }

    /** Cada produto uma única vez, e pelo menos 2 unidades no total. */
    private void validarComposicao(List<ComboProdutoRequestDTO> produtos) {

        long distintos = produtos.stream().map(ComboProdutoRequestDTO::idProduto).distinct().count();

        if (distintos < produtos.size()) {
            throw new ComboInvalidoException(
                    "Cada produto deve aparecer uma única vez no combo, com a quantidade desejada");
        }

        if (produtos.stream().mapToInt(ComboProdutoRequestDTO::quantidade).sum() < UNIDADES_MINIMAS) {
            throw new ComboInvalidoException("O combo deve ter pelo menos " + UNIDADES_MINIMAS + " unidades");
        }
    }

    /*
     * Ajusta a composição aproveitando as linhas que já existem. Apagar tudo e inserir de novo violaria a
     * constraint única (combo, produto), porque o Hibernate insere antes de apagar.
     */
    private void definirProdutos(Combo combo, List<ComboProdutoRequestDTO> pedidos) {

        Map<Integer, ComboProduto> atuais = new HashMap<>();
        for (ComboProduto item : combo.getProdutos()) {
            atuais.put(item.getProduto().getIdProduto(), item);
        }

        List<Integer> ids = pedidos.stream().map(ComboProdutoRequestDTO::idProduto).toList();
        combo.getProdutos().removeIf(item -> !ids.contains(item.getProduto().getIdProduto()));

        for (ComboProdutoRequestDTO pedido : pedidos) {
            ComboProduto existente = atuais.get(pedido.idProduto());

            if (existente != null) {
                existente.setQuantidade(pedido.quantidade());
                continue;
            }

            // Produto indisponível é aceito: o combo fica indisponível até ele voltar
            Produto produto = produtoRepository.findById(pedido.idProduto())
                    .orElseThrow(() -> new ProdutoNaoEncontradoException(pedido.idProduto()));

            ComboProduto item = new ComboProduto();
            item.setProduto(produto);
            item.setQuantidade(pedido.quantidade());
            combo.adicionarProduto(item);
        }
    }

    private Combo buscarPorId(Integer id) {
        return comboRepository.findById(id)
                .orElseThrow(ComboNaoEncontradoException::new);
    }

    private Categoria buscarCategoria(Integer idCategoria) {
        return categoriaRepository.findById(idCategoria)
                .orElseThrow(CategoriaNaoEncontradaException::new);
    }
}
