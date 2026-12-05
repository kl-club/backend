package kl.club.service.Exception;

public class RecompensaSemClienteException extends NegocioException {
    public RecompensaSemClienteException() {
        super("RECOMPENSA_EXIGE_CLIENTE", "Para trocar pontos por recompensas é preciso informar o cliente");
    }
}
