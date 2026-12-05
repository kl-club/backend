package kl.club.service.Repository;

import kl.club.service.Model.Entity.Recompensa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RecompensaRepository extends JpaRepository<Recompensa, Integer> {

    boolean existsByProduto_IdProduto(Integer idProduto);
    boolean existsByProduto_IdProdutoAndIdRecompensaNot(Integer idProduto, Integer idRecompensa);

    // Menores custos primeiro, para o totem montar as faixas de pontos
    @Query("""
            SELECT r FROM Recompensa r
            JOIN FETCH r.produto p
            JOIN FETCH p.categoria
            WHERE (:ativo IS NULL OR r.ativo = :ativo)
            ORDER BY r.pontosNecessarios ASC, r.idRecompensa ASC
            """)
    List<Recompensa> listar(@Param("ativo") Boolean ativo);

    @Query("""
            SELECT r FROM Recompensa r
            JOIN FETCH r.produto p
            JOIN FETCH p.categoria
            WHERE r.idRecompensa = :id
            """)
    Optional<Recompensa> buscarPorIdComProduto(@Param("id") Integer id);

    @Query("""
            SELECT r FROM Recompensa r
            JOIN FETCH r.produto p
            JOIN FETCH p.categoria
            WHERE r.idRecompensa IN :ids
            """)
    List<Recompensa> buscarPorIdsComProduto(@Param("ids") Collection<Integer> ids);
}
