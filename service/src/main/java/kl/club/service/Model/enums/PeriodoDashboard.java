package kl.club.service.Model.enums;

/**
 * Períodos aceitos pelo dashboard, no horário de São Paulo:
 * HOJE (o dia), ONTEM (o dia anterior inteiro), SEMANA (da segunda-feira até hoje),
 * MES (do dia 1 até hoje) e ANO (de 1º de janeiro até hoje).
 * Valor fora do enum retorna 400 PARAMETRO_INVALIDO.
 */
public enum PeriodoDashboard {
    HOJE,
    ONTEM,
    SEMANA,
    MES,
    ANO
}
