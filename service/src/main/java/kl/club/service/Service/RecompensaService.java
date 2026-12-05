package kl.club.service.Service;

import kl.club.service.Exception.ProdutoNaoEncontradoException;
import kl.club.service.Exception.RecompensaNaoEncontradaException;
import kl.club.service.Exception.RecompensaProdutoExistenteException;
import kl.club.service.Model.DTO.RecompensaAtivoRequestDTO;
import kl.club.service.Model.DTO.RecompensaRequestDTO;
import kl.club.service.Model.DTO.RecompensaResponseDTO;
import kl.club.service.Model.Entity.Produto;
import kl.club.service.Model.Entity.Recompensa;
import kl.club.service.Model.Mapper.RecompensaMapper;
import kl.club.service.Repository.ProdutoRepository;
import kl.club.service.Repository.RecompensaRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RecompensaService {

    private final RecompensaRepository recompensaRepository;
    private final ProdutoRepository produtoRepository;

    public RecompensaService(RecompensaRepository recompensaRepository, ProdutoRepository produtoRepository) {
        this.recompensaRepository = recompensaRepository;
        this.produtoRepository = produtoRepository;
    }

    public List<RecompensaResponseDTO> listar(Boolean ativo) {
        return RecompensaMapper.toResponse(recompensaRepository.listar(ativo));
    }

    public RecompensaResponseDTO buscar(Integer id) {
        return RecompensaMapper.toResponse(buscarPorId(id));
    }

    public RecompensaResponseDTO cadastrar(RecompensaRequestDTO requestDTO) {

        Produto produto = buscarProduto(requestDTO.idProduto());

        if (recompensaRepository.existsByProduto_IdProduto(requestDTO.idProduto())) {
            throw new RecompensaProdutoExistenteException();
        }

        Recompensa recompensaCadastrar = RecompensaMapper.toEntity(requestDTO, produto);

        return RecompensaMapper.toResponse(recompensaRepository.save(recompensaCadastrar));
    }

    public RecompensaResponseDTO atualizar(Integer id, RecompensaRequestDTO requestDTO) {

        Recompensa recompensa = buscarPorId(id);
        Produto produto = buscarProduto(requestDTO.idProduto());

        if (recompensaRepository.existsByProduto_IdProdutoAndIdRecompensaNot(requestDTO.idProduto(), id)) {
            throw new RecompensaProdutoExistenteException();
        }

        recompensa.setProduto(produto);
        recompensa.setPontosNecessarios(requestDTO.pontosNecessarios());

        return RecompensaMapper.toResponse(recompensaRepository.save(recompensa));
    }

    public RecompensaResponseDTO alterarAtivo(Integer id, RecompensaAtivoRequestDTO requestDTO) {

        Recompensa recompensa = buscarPorId(id);

        recompensa.setAtivo(requestDTO.ativo());

        return RecompensaMapper.toResponse(recompensaRepository.save(recompensa));
    }

    private Recompensa buscarPorId(Integer id) {
        return recompensaRepository.buscarPorIdComProduto(id)
                .orElseThrow(RecompensaNaoEncontradaException::new);
    }

    private Produto buscarProduto(Integer idProduto) {
        return produtoRepository.findById(idProduto)
                .orElseThrow(() -> new ProdutoNaoEncontradoException(idProduto));
    }
}
