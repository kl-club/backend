package kl.club.service.Exception;

public class ComboInvalidoException extends NegocioException {
    public ComboInvalidoException(String mensagem) {
        super("COMBO_INVALIDO", mensagem);
    }
}
