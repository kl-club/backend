package kl.club.service.Exception;

public class ComboNomeExistenteException extends NegocioException {
    public ComboNomeExistenteException() {
        super("COMBO_NOME_EXISTENTE", "Já existe um combo com esse nome");
    }
}
