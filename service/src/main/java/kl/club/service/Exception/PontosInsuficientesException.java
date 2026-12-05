package kl.club.service.Exception;

public class PontosInsuficientesException extends NegocioException {
    public PontosInsuficientesException(long saldo, long necessarios) {
        super("PONTOS_INSUFICIENTES",
                "Pontos insuficientes: o saldo é de " + saldo + " e as recompensas custam " + necessarios);
    }
}
