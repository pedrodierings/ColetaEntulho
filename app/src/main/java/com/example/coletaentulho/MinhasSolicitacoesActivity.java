package com.example.coletaentulho;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.coletaentulho.data.Coleta;
import com.example.coletaentulho.viewmodel.ColetaViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

public class MinhasSolicitacoesActivity extends AppCompatActivity {

    private ColetaViewModel viewModel;
    private RecyclerView rvMinhasSolicitacoes;
    private LinearLayout layoutVazio;
    private ColetaAdapter adapter;
    private List<Coleta> todasColetas = new ArrayList<>();
    private ChipGroup chipGroupFiltros;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_minhas_solicitacoes);

        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(false);

        View header = findViewById(R.id.headerMinhas);
        View root = findViewById(R.id.rootMinhas);
        if (header != null && root != null) {
            final int headerTop = header.getPaddingTop();
            final int rootBottom = root.getPaddingBottom();
            ViewCompat.setOnApplyWindowInsetsListener(header, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(v.getPaddingLeft(), headerTop + bars.top, v.getPaddingRight(), v.getPaddingBottom());
                return insets;
            });
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), rootBottom + bars.bottom);
                return insets;
            });
        }

        viewModel = new ViewModelProvider(this, new ColetaViewModel.Factory(this))
                .get(ColetaViewModel.class);

        ImageView btnBack = findViewById(R.id.btnBackMinhas);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        rvMinhasSolicitacoes = findViewById(R.id.rvMinhasSolicitacoes);
        layoutVazio = findViewById(R.id.layoutVazio);
        chipGroupFiltros = findViewById(R.id.chipGroupFiltros);
        MaterialButton btnNova = findViewById(R.id.btnNovaSolicitacaoVazio);

        if (btnNova != null) {
            btnNova.setOnClickListener(v -> {
                startActivity(new Intent(MinhasSolicitacoesActivity.this, SolicitarColetaActivity.class));
                finish();
            });
        }

        adapter = new ColetaAdapter(this::mostrarDetalhesDialog);
        rvMinhasSolicitacoes.setLayoutManager(new LinearLayoutManager(this));
        rvMinhasSolicitacoes.setAdapter(adapter);

        carregarDados();
        setupFiltros();
    }

    private void carregarDados() {
        viewModel.getTodasColetas().observe(this, coletas -> {
            todasColetas = coletas != null ? coletas : new ArrayList<>();
            filtrarLista();
        });
    }

    private void setupFiltros() {
        if (chipGroupFiltros != null) {
            chipGroupFiltros.setOnCheckedChangeListener((group, checkedId) -> filtrarLista());
        }
    }

    private void filtrarLista() {
        int checkedId = chipGroupFiltros.getCheckedChipId();
        List<Coleta> filtradas = new ArrayList<>();

        if (checkedId == R.id.chipEmAnalise) {
            for (Coleta c : todasColetas) {
                if (Coleta.STATUS_RECEBIDA.equalsIgnoreCase(c.getStatus())
                        || Coleta.STATUS_EM_ANALISE.equalsIgnoreCase(c.getStatus())
                        || "Pendente".equalsIgnoreCase(c.getStatus())) {
                    filtradas.add(c);
                }
            }
        } else if (checkedId == R.id.chipAgendadas) {
            for (Coleta c : todasColetas) {
                if (Coleta.STATUS_AGENDADA.equalsIgnoreCase(c.getStatus())) {
                    filtradas.add(c);
                }
            }
        } else if (checkedId == R.id.chipConcluidas) {
            for (Coleta c : todasColetas) {
                if (Coleta.STATUS_REALIZADA.equalsIgnoreCase(c.getStatus())
                        || "Concluída".equalsIgnoreCase(c.getStatus())) {
                    filtradas.add(c);
                }
            }
        } else if (checkedId == R.id.chipCanceladas) {
            for (Coleta c : todasColetas) {
                if (Coleta.STATUS_CANCELADA.equalsIgnoreCase(c.getStatus())) {
                    filtradas.add(c);
                }
            }
        } else {
            filtradas.addAll(todasColetas);
        }

        adapter.setLista(filtradas);

        if (filtradas.isEmpty()) {
            layoutVazio.setVisibility(View.VISIBLE);
            rvMinhasSolicitacoes.setVisibility(View.GONE);
        } else {
            layoutVazio.setVisibility(View.GONE);
            rvMinhasSolicitacoes.setVisibility(View.VISIBLE);
        }
    }

    private void mostrarDetalhesDialog(Coleta coleta) {
        String mensagem = "Status: " + coleta.getStatus() + "\n\n" +
                "Solicitante: " + coleta.getNome() + "\n" +
                "Telefone: " + coleta.getTelefone() + "\n" +
                "Endereço: " + coleta.getEnderecoCompleto() + "\n" +
                "Material: " + coleta.getTipoEntulho() + "\n" +
                "Volume: " + coleta.getQuantidade() + "\n" +
                "Data e horário: " + coleta.getDataSolicitacao();

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("Solicitação " + coleta.getProtocoloFormatado())
                .setMessage(mensagem)
                .setPositiveButton("Fechar", null);

        boolean podeCancelar = !Coleta.STATUS_REALIZADA.equalsIgnoreCase(coleta.getStatus())
                && !Coleta.STATUS_CANCELADA.equalsIgnoreCase(coleta.getStatus());

        if (podeCancelar) {
            builder.setNegativeButton("Cancelar coleta", (dialog, which) -> {
                viewModel.atualizarStatus(coleta.getId(), Coleta.STATUS_CANCELADA);
                Toast.makeText(this, "Solicitação cancelada. Horário liberado para o bairro.", Toast.LENGTH_SHORT).show();
            });
        }

        builder.show();
    }
}
