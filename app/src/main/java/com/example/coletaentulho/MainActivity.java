package com.example.coletaentulho;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.coletaentulho.data.Coleta;
import com.example.coletaentulho.viewmodel.ColetaViewModel;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private Coleta proximaColetaAtual;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        aplicarInsetsBarraSistema();

        ColetaViewModel viewModel = new ViewModelProvider(this, new ColetaViewModel.Factory(this))
                .get(ColetaViewModel.class);

        MaterialButton btnNovaSolicitacao = findViewById(R.id.btnNovaSolicitacao);
        MaterialButton btnMinhasSolicitacoes = findViewById(R.id.btnMinhasSolicitacoes);
        MaterialButton btnAgendaEmpresa = findViewById(R.id.btnAgendaEmpresa);
        View btnNotificacoes = findViewById(R.id.btnNotificacoes);

        View sectionProximaColeta = findViewById(R.id.sectionProximaColeta);
        TextView tvProximaProtocolo = findViewById(R.id.tvProximaProtocolo);
        TextView tvProximaDataTurno = findViewById(R.id.tvProximaDataTurno);
        View pillProximaStatus = findViewById(R.id.pillProximaStatus);
        ImageView ivProximaStatusIcon = findViewById(R.id.ivProximaStatusIcon);
        TextView tvProximaStatus = findViewById(R.id.tvProximaStatus);
        TextView tvProximaEndereco = findViewById(R.id.tvProximaEndereco);
        TextView tvProximaVolume = findViewById(R.id.tvProximaVolume);
        View tvVerComprovante = findViewById(R.id.tvVerComprovante);
        TextView tvVerComprovanteLabel = findViewById(R.id.tvVerComprovanteLabel);

        btnNovaSolicitacao.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, SolicitarColetaActivity.class)));

        btnMinhasSolicitacoes.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, MinhasSolicitacoesActivity.class)));

        btnAgendaEmpresa.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, AgendaEmpresaActivity.class)));

        btnNotificacoes.setOnClickListener(v -> new AlertDialog.Builder(MainActivity.this)
                .setTitle("Serviço Gratuito — Itajaí/SC")
                .setMessage("• O agendamento de coleta de entulho é 100% gratuito e sem necessidade de login.\n\n"
                        + "• Recolhemos restos de obra, galhos e podas (até 2 m³ por pedido).\n\n"
                        + "• Deixe o entulho na calçada até as 07h30 do dia agendado, sem obstruir a passagem.")
                .setPositiveButton("Entendido", null)
                .show());

        tvVerComprovante.setOnClickListener(v -> {
            if (proximaColetaAtual != null) {
                mostrarComprovanteDialog(proximaColetaAtual);
            } else {
                startActivity(new Intent(MainActivity.this, SolicitarColetaActivity.class));
            }
        });

        // Seção "Próxima coleta" sempre visível na Tela Inicial
        sectionProximaColeta.setVisibility(View.VISIBLE);

        // Atualiza dinamicamente a contagem e o card "Próxima coleta"
        viewModel.getTodasColetas().observe(this, coletas -> {
            int total = coletas != null ? coletas.size() : 0;
            btnMinhasSolicitacoes.setText("Minhas solicitações (" + total + ")");

            proximaColetaAtual = encontrarProximaColetaAtiva(coletas);
            if (proximaColetaAtual == null) {
                tvProximaProtocolo.setText("Sem protocolo ativo");
                tvProximaDataTurno.setText("Nenhuma coleta agendada");
                pillProximaStatus.setBackgroundResource(R.drawable.bg_pill_mint);
                ivProximaStatusIcon.setVisibility(View.GONE);
                tvProximaStatus.setText("Disponível");
                tvProximaEndereco.setText("Agende uma coleta gratuita para acompanhar data, turno e protocolo aqui.");
                tvProximaVolume.setText("Volume: até 2 m³");
                tvVerComprovanteLabel.setText("Agendar agora");
            } else {
                tvProximaProtocolo.setText(proximaColetaAtual.getProtocoloFormatado());
                String dataCurta = ColetaViewModel.formatarDataCurta(proximaColetaAtual.getDataColeta());
                tvProximaDataTurno.setText(dataCurta + " • " + proximaColetaAtual.getTurnoCurto());
                pillProximaStatus.setBackgroundResource(R.drawable.bg_pill_mint);
                ivProximaStatusIcon.setVisibility(View.VISIBLE);
                tvProximaStatus.setText(formatarStatusCurto(proximaColetaAtual.getStatus()));
                tvProximaEndereco.setText(proximaColetaAtual.getEnderecoCompleto());
                tvProximaVolume.setText(formatarVolumeCurto(proximaColetaAtual.getQuantidade()));
                tvVerComprovanteLabel.setText("Ver comprovante");
            }
        });
    }

    private void aplicarInsetsBarraSistema() {
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(false);

        View header = findViewById(R.id.headerMain);
        View scroll = findViewById(R.id.scrollHome);
        if (header == null || scroll == null) {
            return;
        }
        final int headerPaddingTop = header.getPaddingTop();
        final int scrollPaddingBottom = scroll.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(header, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(
                    v.getPaddingLeft(),
                    headerPaddingTop + bars.top,
                    v.getPaddingRight(),
                    v.getPaddingBottom());
            return windowInsets;
        });

        ViewCompat.setOnApplyWindowInsetsListener(scroll, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(
                    v.getPaddingLeft(),
                    v.getPaddingTop(),
                    v.getPaddingRight(),
                    scrollPaddingBottom + bars.bottom);
            return windowInsets;
        });
    }

    private Coleta encontrarProximaColetaAtiva(List<Coleta> coletas) {
        if (coletas == null || coletas.isEmpty()) {
            return null;
        }
        for (Coleta c : coletas) {
            if (!Coleta.STATUS_CANCELADA.equals(c.getStatus())
                    && !Coleta.STATUS_REALIZADA.equals(c.getStatus())) {
                return c;
            }
        }
        return null;
    }

    private String formatarStatusCurto(String status) {
        if (Coleta.STATUS_AGENDADA.equals(status) || Coleta.STATUS_RECEBIDA.equals(status)) {
            return "Agendada";
        }
        return status != null ? status : "Agendada";
    }

    private String formatarVolumeCurto(String quantidade) {
        if (quantidade == null || quantidade.trim().isEmpty()) {
            return "Volume: até 1 m³";
        }
        String q = quantidade.trim();
        if (q.startsWith("Até 1 m³")) {
            return "Volume: até 1 m³";
        }
        if (q.startsWith("1 a 2 m³")) {
            return "Volume: 1 a 2 m³";
        }
        return "Volume: " + q;
    }

    private void mostrarComprovanteDialog(Coleta coleta) {
        String resumo = "Protocolo: " + coleta.getProtocoloFormatado() + "\n"
                + "Status: " + coleta.getStatus() + "\n\n"
                + "Data e turno: " + ColetaViewModel.formatarDataExibicao(coleta.getDataColeta())
                + " • " + coleta.getTurnoRotulo() + "\n"
                + "Horário reservado: " + coleta.getHorario() + "\n"
                + "Endereço: " + coleta.getEnderecoCompleto() + "\n"
                + "Solicitante: " + coleta.getNome() + " • " + coleta.getTelefone() + "\n"
                + "Material: " + coleta.getTipoEntulho() + "\n"
                + "Volume: " + coleta.getQuantidade();

        new AlertDialog.Builder(this)
                .setTitle("Comprovante da Coleta")
                .setMessage(resumo)
                .setPositiveButton("Fechar", null)
                .setNeutralButton("Ver todas", (d, w) ->
                        startActivity(new Intent(MainActivity.this, MinhasSolicitacoesActivity.class)))
                .show();
    }
}
