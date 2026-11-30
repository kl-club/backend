package kl.club.service.Service.Provider;

import kl.club.service.Model.DTO.CategoriaAtivoRequestDTO;
import kl.club.service.Model.DTO.CategoriaRequestDTO;
import kl.club.service.Model.Entity.Categoria;

import java.util.stream.Stream;

/** Dados de teste da CategoriaService: fábricas de entidades/DTOs e fontes de @MethodSource. */
public final class CategoriaProvider {

    private CategoriaProvider() {
    }

    // ----- Fábricas de dados -----

    public static Categoria categoria(Integer id, String nome, Boolean ativo) {
        return new Categoria(id, nome, ativo);
    }

    public static CategoriaRequestDTO request(String nome) {
        return new CategoriaRequestDTO(nome);
    }

    public static CategoriaAtivoRequestDTO ativo(Boolean valor) {
        return new CategoriaAtivoRequestDTO(valor);
    }

    // ----- Fontes de @MethodSource -----

    public static Stream<Boolean> valoresAtivo() {
        return Stream.of(true, false);
    }
}
