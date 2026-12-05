package kl.club.service.Model.Mapper;

import kl.club.service.Model.DTO.RecompensaRequestDTO;
import kl.club.service.Model.DTO.RecompensaResponseDTO;
import kl.club.service.Model.Entity.Produto;
import kl.club.service.Model.Entity.Recompensa;

import java.util.ArrayList;
import java.util.List;

public final class RecompensaMapper {

    private RecompensaMapper() {
    }

    public static RecompensaResponseDTO toResponse(Recompensa recompensa) {
        return new RecompensaResponseDTO(
                recompensa.getIdRecompensa(),
                ProdutoMapper.toResponse(recompensa.getProduto()),
                recompensa.getPontosNecessarios(),
                recompensa.getAtivo());
    }

    public static List<RecompensaResponseDTO> toResponse(List<Recompensa> recompensas) {

        List<RecompensaResponseDTO> recompensasResponse = new ArrayList<>();

        for (Recompensa recompensa : recompensas) {
            recompensasResponse.add(toResponse(recompensa));
        }

        return recompensasResponse;
    }

    public static Recompensa toEntity(RecompensaRequestDTO dto, Produto produto) {

        Recompensa recompensa = new Recompensa();

        recompensa.setProduto(produto);
        recompensa.setPontosNecessarios(dto.pontosNecessarios());

        return recompensa;
    }
}
