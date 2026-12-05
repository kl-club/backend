package kl.club.service.Repository;

import kl.club.service.Model.Entity.Combo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ComboRepository extends JpaRepository<Combo, Integer> {

    boolean existsByNome(String nome);
    boolean existsByNomeAndIdComboNot(String nome, Integer idCombo);

    // Os produtos de cada combo são carregados em lote (@BatchSize em Combo.produtos)
    @Query("""
            SELECT c FROM Combo c
            JOIN FETCH c.categoria categoria
            WHERE (:idCategoria IS NULL OR categoria.idCategoria = :idCategoria)
            AND (:ativo IS NULL OR c.ativo = :ativo)
            ORDER BY c.nome ASC
            """)
    List<Combo> listar(@Param("idCategoria") Integer idCategoria, @Param("ativo") Boolean ativo);
}
