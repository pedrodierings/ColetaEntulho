package com.example.coletaentulho;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.coletaentulho.data.Coleta;
import com.example.coletaentulho.viewmodel.ColetaViewModel;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * US10: Tela de consulta da agenda do dia para a equipe/empresa de coleta (Persona Carla).
 * Permite visualizar pedidos organizados por data, horário e bairro, além de atualizar o status.
 */
public class AgendaEmpresaActivity extends AppCompatActivity {

    private static final String TODOS_OS_BAIRROS = "Todos os bairros";

    private ColetaViewModel viewModel;
    private Calendar dataAtual = Calendar.getInstance();
    private final SimpleDateFormat sdfIso = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    private final SimpleDateFormat sdfBr = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

    private MaterialButton btnSelecionarData, btnDiaAnterior, btnDiaProximo;
    private Spinner spFiltroBairro;
    private TextView tvMetricTotal, tvMetricPendentes, tvMetricConcluidas;
    private RecyclerView rvAgendaEmpresa;
    private LinearLayout layoutVazioEmpresa;
    private AgendaEmpresaAdapter adapter;

    private LiveData<List<Coleta>> fonteAtual;
    private final Observer<List<Coleta>> observerAgenda = this::atualizarInterface;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_agenda_empresa);

        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(false);

        View header = findViewById(R.id.headerEmpresa);
        View root = findViewById(R.id.rootEmpresa);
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

        ImageView btnBack = findViewById(R.id.btnBackEmpresa);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        btnSelecionarData = findViewById(R.id.btnSelecionarDataEmpresa);
        btnDiaAnterior = findViewById(R.id.btnDiaAnterior);
        btnDiaProximo = findViewById(R.id.btnDiaProximo);
        spFiltroBairro = findViewById(R.id.spFiltroBairroEmpresa);
        tvMetricTotal = findViewById(R.id.tvMetricTotal);
        tvMetricPendentes = findViewById(R.id.tvMetricPendentes);
        tvMetricConcluidas = findViewById(R.id.tvMetricConcluidas);
        rvAgendaEmpresa = findViewById(R.id.rvAgendaEmpresa);
        layoutVazioEmpresa = findViewById(R.id.layoutVazioEmpresa);

        adapter = new AgendaEmpresaAdapter((coleta, novoStatus) -> {
            viewModel.atualizarStatus(coleta.getId(), novoStatus);
            String msg = Coleta.STATUS_CANCELADA.equals(novoStatus)
                    ? "Coleta cancelada. Horário liberado."
                    : "Status atualizado para: " + novoStatus;
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        });
        rvAgendaEmpresa.setLayoutManager(new LinearLayoutManager(this));
        rvAgendaEmpresa.setAdapter(adapter);

        setupFiltroBairro();
        setupNavegacaoData();
        atualizarTextoDataEConsultar();
    }

    private void setupFiltroBairro() {
        List<String> opcoes = new ArrayList<>();
        opcoes.add(TODOS_OS_BAIRROS);
        for (int i = 1; i < ColetaViewModel.BAIRROS_ITAJAI.length; i++) {
            opcoes.add(ColetaViewModel.BAIRROS_ITAJAI[i]);
        }

        ArrayAdapter<String> adapterBairro = new ArrayAdapter<>(this, R.layout.item_spinner, opcoes);
        adapterBairro.setDropDownViewResource(R.layout.item_spinner_dropdown);
        spFiltroBairro.setAdapter(adapterBairro);
        spFiltroBairro.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                consultarAgenda();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Sem ação
            }
        });
    }

    private void setupNavegacaoData() {
        btnDiaAnterior.setOnClickListener(v -> {
            dataAtual.add(Calendar.DAY_OF_MONTH, -1);
            atualizarTextoDataEConsultar();
        });

        btnDiaProximo.setOnClickListener(v -> {
            dataAtual.add(Calendar.DAY_OF_MONTH, 1);
            atualizarTextoDataEConsultar();
        });

        btnSelecionarData.setOnClickListener(v -> {
            DatePickerDialog picker = new DatePickerDialog(
                    this,
                    (view, year, month, dayOfMonth) -> {
                        dataAtual.set(year, month, dayOfMonth);
                        atualizarTextoDataEConsultar();
                    },
                    dataAtual.get(Calendar.YEAR),
                    dataAtual.get(Calendar.MONTH),
                    dataAtual.get(Calendar.DAY_OF_MONTH)
            );
            picker.show();
        });
    }

    private void atualizarTextoDataEConsultar() {
        String iso = sdfIso.format(dataAtual.getTime());
        String br = sdfBr.format(dataAtual.getTime());
        String label = iso.equals(ColetaViewModel.hojeIso()) ? br + " (Hoje)" : br;
        btnSelecionarData.setText(label);
        consultarAgenda();
    }

    private void consultarAgenda() {
        if (fonteAtual != null) {
            fonteAtual.removeObserver(observerAgenda);
        }

        String dataIso = sdfIso.format(dataAtual.getTime());
        String bairro = spFiltroBairro.getSelectedItem() != null
                ? spFiltroBairro.getSelectedItem().toString()
                : TODOS_OS_BAIRROS;

        if (TODOS_OS_BAIRROS.equals(bairro)) {
            fonteAtual = viewModel.getColetasByData(dataIso);
        } else {
            fonteAtual = viewModel.getColetasByDataAndBairro(dataIso, bairro);
        }

        fonteAtual.observe(this, observerAgenda);
    }

    private void atualizarInterface(List<Coleta> coletas) {
        List<Coleta> lista = coletas != null ? coletas : new ArrayList<>();

        int totalAtivas = 0;
        int pendentes = 0;
        int concluidas = 0;

        for (Coleta c : lista) {
            if (Coleta.STATUS_CANCELADA.equalsIgnoreCase(c.getStatus())) {
                continue;
            }
            totalAtivas++;
            if (Coleta.STATUS_REALIZADA.equalsIgnoreCase(c.getStatus())) {
                concluidas++;
            } else {
                pendentes++;
            }
        }

        tvMetricTotal.setText(String.valueOf(totalAtivas));
        tvMetricPendentes.setText(String.valueOf(pendentes));
        tvMetricConcluidas.setText(String.valueOf(concluidas));

        adapter.setLista(lista);

        if (lista.isEmpty()) {
            layoutVazioEmpresa.setVisibility(View.VISIBLE);
            rvAgendaEmpresa.setVisibility(View.GONE);
        } else {
            layoutVazioEmpresa.setVisibility(View.GONE);
            rvAgendaEmpresa.setVisibility(View.VISIBLE);
        }
    }
}
