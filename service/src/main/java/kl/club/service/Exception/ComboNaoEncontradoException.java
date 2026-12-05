package kl.club.service.Exception;

public class ComboNaoEncontradoException extends NegocioException {
    public ComboNaoEncontradoException() {
        super("COMBO_NAO_ENCONTRADO", "Combo não encontrado");
    }
}
