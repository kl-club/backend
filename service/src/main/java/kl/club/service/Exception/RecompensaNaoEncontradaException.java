package kl.club.service.Exception;

public class RecompensaNaoEncontradaException extends NegocioException {
    public RecompensaNaoEncontradaException() {
        super("RECOMPENSA_NAO_ENCONTRADA", "Recompensa não encontrada");
    }
}
