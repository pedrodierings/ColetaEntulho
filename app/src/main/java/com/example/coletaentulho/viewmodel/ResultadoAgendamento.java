package com.example.coletaentulho.viewmodel;

import com.example.coletaentulho.data.Coleta;

public class ResultadoAgendamento {

    public enum Tipo {
        SUCESSO,
        ERRO_VALIDACAO,
        ERRO_CONFLITO,
        ERRO_DATA_PASSADA
    }

    private final Tipo tipo;
    private final String mensagem;
    private final long idGerado;
    private final Coleta coleta;

    private ResultadoAgendamento(Tipo tipo, String mensagem, long idGerado, Coleta coleta) {
        this.tipo = tipo;
        this.mensagem = mensagem;
        this.idGerado = idGerado;
        this.coleta = coleta;
    }

    public static ResultadoAgendamento sucesso(long idGerado, Coleta coleta) {
        return new ResultadoAgendamento(Tipo.SUCESSO, "Agendamento realizado com sucesso!", idGerado, coleta);
    }

    public static ResultadoAgendamento erroValidacao(String mensagem) {
        return new ResultadoAgendamento(Tipo.ERRO_VALIDACAO, mensagem, -1L, null);
    }

    public static ResultadoAgendamento erroConflito(String mensagem) {
        return new ResultadoAgendamento(Tipo.ERRO_CONFLITO, mensagem, -1L, null);
    }

    public static ResultadoAgendamento erroDataPassada(String mensagem) {
        return new ResultadoAgendamento(Tipo.ERRO_DATA_PASSADA, mensagem, -1L, null);
    }

    public boolean isSucesso() {
        return tipo == Tipo.SUCESSO;
    }

    public boolean isConflito() {
        return tipo == Tipo.ERRO_CONFLITO;
    }

    public Tipo getTipo() {
        return tipo;
    }

    public String getMensagem() {
        return mensagem;
    }

    public long getIdGerado() {
        return idGerado;
    }

    public Coleta getColeta() {
        return coleta;
    }
}
