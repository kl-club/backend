package kl.club.service.Exception;

public class RecompensaIndisponivelException extends NegocioException {
    public RecompensaIndisponivelException(String nomeProduto) {
        super("RECOMPENSA_INDISPONIVEL", "A recompensa " + nomeProduto + " está indisponível");
    }
}
