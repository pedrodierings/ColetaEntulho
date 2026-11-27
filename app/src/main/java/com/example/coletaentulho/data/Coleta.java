package com.example.coletaentulho.data;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "coletas",
        indices = {@Index(value = {"dataColeta", "bairro", "horario"})}
)
public class Coleta {

    public static final String STATUS_RECEBIDA = "Solicitação recebida";
    public static final String STATUS_EM_ANALISE = "Em análise";
    public static final String STATUS_AGENDADA = "Coleta agendada";
    public static final String STATUS_REALIZADA = "Coleta realizada";
    public static final String STATUS_CANCELADA = "Cancelada";

    @PrimaryKey(autoGenerate = true)
    private int id;

    private String nome;
    private String telefone;
    private String endereco;
    private String bairro;
    private String tipoEntulho;
    private String quantidade;
    private String dataColeta;      // Formato ISO: yyyy-MM-dd
    private String horario;         // Formato: HH:mm (08:00 a 17:00)
    private String dataSolicitacao; // Formato legível: dd/MM/yyyy às HH:mm
    private String status;

    public Coleta(String nome,
                  String telefone,
                  String endereco,
                  String bairro,
                  String tipoEntulho,
                  String quantidade,
                  String dataColeta,
                  String horario,
                  String dataSolicitacao,
                  String status) {
        this.nome = nome;
        this.telefone = telefone;
        this.endereco = endereco;
        this.bairro = bairro;
        this.tipoEntulho = tipoEntulho;
        this.quantidade = quantidade;
        this.dataColeta = dataColeta;
        this.horario = horario;
        this.dataSolicitacao = dataSolicitacao;
        this.status = status;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }

    public String getEndereco() { return endereco; }
    public void setEndereco(String endereco) { this.endereco = endereco; }

    public String getBairro() { return bairro; }
    public void setBairro(String bairro) { this.bairro = bairro; }

    public String getTipoEntulho() { return tipoEntulho; }
    public void setTipoEntulho(String tipoEntulho) { this.tipoEntulho = tipoEntulho; }

    public String getQuantidade() { return quantidade; }
    public void setQuantidade(String quantidade) { this.quantidade = quantidade; }

    public String getDataColeta() { return dataColeta; }
    public void setDataColeta(String dataColeta) { this.dataColeta = dataColeta; }

    public String getHorario() { return horario; }
    public void setHorario(String horario) { this.horario = horario; }

    public String getDataSolicitacao() { return dataSolicitacao; }
    public void setDataSolicitacao(String dataSolicitacao) { this.dataSolicitacao = dataSolicitacao; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getProtocoloFormatado() {
        return String.format(java.util.Locale.US, "#CE-2026-%04d", id);
    }

    public String getTurnoCurto() {
        if (horario != null && (horario.startsWith("08") || horario.startsWith("09")
                || horario.startsWith("10") || horario.startsWith("11") || horario.startsWith("12"))) {
            return "Manhã";
        }
        return "Tarde";
    }

    public String getTurnoRotulo() {
        return "Manhã".equals(getTurnoCurto()) ? "Manhã (08h–12h)" : "Tarde (13h–17h)";
    }

    public String getEnderecoCompleto() {
        if (bairro == null || bairro.trim().isEmpty()) {
            return endereco != null ? endereco : "";
        }
        return (endereco != null ? endereco : "") + " — " + bairro + ", Itajaí/SC";
    }
}
