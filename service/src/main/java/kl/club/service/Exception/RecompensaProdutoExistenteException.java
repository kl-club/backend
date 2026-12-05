package kl.club.service.Exception;

public class RecompensaProdutoExistenteException extends NegocioException {
    public RecompensaProdutoExistenteException() {
        super("RECOMPENSA_JA_CADASTRADA", "Já existe uma recompensa para esse produto");
    }
}
