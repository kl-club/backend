package kl.club.service.Exception;

public class ComboIndisponivelException extends NegocioException {
    public ComboIndisponivelException(String nome) {
        super("COMBO_INDISPONIVEL", "O combo " + nome + " está indisponível");
    }
}
