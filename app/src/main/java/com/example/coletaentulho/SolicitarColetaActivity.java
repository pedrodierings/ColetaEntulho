package com.example.coletaentulho;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ViewFlipper;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.location.LocationManagerCompat;
import androidx.core.os.CancellationSignal;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.coletaentulho.data.Coleta;
import com.example.coletaentulho.viewmodel.ColetaViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputLayout;

import java.io.IOException;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SolicitarColetaActivity extends AppCompatActivity {

    private static final String VOLUME_PEQUENO = "Até 1 m³ (sacos)";
    private static final String VOLUME_GRANDE = "1 a 2 m³ (caçamba pequena)";
    private static final long LOCATION_TIMEOUT_MS = 10_000L;

    private ColetaViewModel viewModel;

    private ViewFlipper viewFlipper;
    private TextView tvHeaderTitle;
    private View btnBackHeader;
    private View btnCloseHeader;

    // 3-Step Indicator Views
    private TextView stepCircle1, stepCircle2, stepCircle3;
    private TextView stepText1, stepText2, stepText3;
    private View stepLine1, stepLine2;

    // Passo 1 Views
    private TextInputLayout tilEndereco, tilNome, tilTelefone;
    private EditText etEndereco, etNome, etTelefone;
    private View btnUsarLocalizacao;
    private TextView tvUsarLocalizacao;
    private Spinner spBairro, spMaterial;
    private TextView tvErroBairro;
    private View chipVolumePequeno, chipVolumeGrande;
    private ImageView ivCheckVolPequeno, ivCheckVolGrande;
    private TextView tvVolPequeno, tvVolGrande;
    private MaterialButton btnPasso1Continuar;
    private String volumeSelecionado = VOLUME_PEQUENO;

    // Passo 2 Views (Calendário em Português + Turnos)
    private ImageView btnMesAnterior, btnMesProximo;
    private TextView tvMesAno, tvBairroSelecionadoInfo;
    private RecyclerView rvCalendarioDias;
    private CalendarDayAdapter calendarAdapter;
    private View cardTurnoManha, cardTurnoTarde;
    private TextView tvVagasManha, tvVagasTarde, tvResumoSelecionadoRodape;
    private ImageView ivRadioManha, ivRadioTarde;
    private MaterialButton btnPasso2Confirmar;

    private final Calendar mesExibido = Calendar.getInstance();
    private String dataSelecionadaIso;
    private boolean turnoManhaSelecionado = true;
    private List<String> horariosLivresManha = new ArrayList<>();
    private List<String> horariosLivresTarde = new ArrayList<>();
    private Set<String> diasLotadosMesAtual = new HashSet<>();

    // Passo 3 Views (Confirmação)
    private View pillProtocolo;
    private TextView tvFinalProtocolo, tvFinalData, tvFinalEndereco, tvFinalSolicitante,
            tvFinalMaterial, tvFinalVolume;
    private MaterialButton btnVerSolicitacoesFinal, btnVoltarInicioFinal;
    private String protocoloSalvo = "";

    // Geolocalização real (GPS / Rede + Geocoder)
    private final ExecutorService geocodeExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private CancellationSignal locationCancellationSignal;
    private Runnable locationTimeoutRunnable;
    private boolean buscandoLocalizacao = false;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean fine = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION));
                boolean coarse = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                if (fine || coarse) {
                    obterLocalizacaoAtual();
                } else {
                    Toast.makeText(
                            this,
                            "Permissão de localização negada. Digite seu endereço manualmente.",
                            Toast.LENGTH_LONG
                    ).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_solicitar_coleta);

        aplicarInsetsBarraSistema();

        viewModel = new ViewModelProvider(this, new ColetaViewModel.Factory(this))
                .get(ColetaViewModel.class);

        initViews();
        setupInputTreatment();
        setupSpinners();
        setupVolumeChips();
        setupCustomCalendar();
        setupObservers();
        setupListeners();
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                voltarPasso();
            }
        });
        updateStepIndicator(0);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cancelarBuscaLocalizacaoPendente();
        geocodeExecutor.shutdownNow();
    }

    private void aplicarInsetsBarraSistema() {
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(true);

        View header = findViewById(R.id.headerSolicitar);
        View root = findViewById(R.id.rootSolicitar);
        if (header == null || root == null) {
            return;
        }
        final int headerTop = header.getPaddingTop();
        final int rootBottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(header, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), headerTop + bars.top, v.getPaddingRight(), v.getPaddingBottom());
            return windowInsets;
        });

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), rootBottom + bars.bottom);
            return windowInsets;
        });
    }

    private void initViews() {
        viewFlipper = findViewById(R.id.viewFlipperSteps);
        tvHeaderTitle = findViewById(R.id.tvHeaderTitle);
        btnBackHeader = findViewById(R.id.btnBackHeader);
        btnCloseHeader = findViewById(R.id.btnCloseHeader);

        // Stepper 3 passos
        stepCircle1 = findViewById(R.id.stepCircle1);
        stepCircle2 = findViewById(R.id.stepCircle2);
        stepCircle3 = findViewById(R.id.stepCircle3);
        stepText1 = findViewById(R.id.stepText1);
        stepText2 = findViewById(R.id.stepText2);
        stepText3 = findViewById(R.id.stepText3);
        stepLine1 = findViewById(R.id.stepLine1);
        stepLine2 = findViewById(R.id.stepLine2);

        // Passo 1
        tilEndereco = findViewById(R.id.tilEndereco);
        tilNome = findViewById(R.id.tilNome);
        tilTelefone = findViewById(R.id.tilTelefone);
        etEndereco = findViewById(R.id.etEndereco);
        etNome = findViewById(R.id.etNome);
        etTelefone = findViewById(R.id.etTelefone);
        btnUsarLocalizacao = findViewById(R.id.btnUsarLocalizacao);
        tvUsarLocalizacao = findViewById(R.id.tvUsarLocalizacao);
        spBairro = findViewById(R.id.spBairro);
        spMaterial = findViewById(R.id.spMaterial);
        tvErroBairro = findViewById(R.id.tvErroBairro);
        chipVolumePequeno = findViewById(R.id.chipVolumePequeno);
        chipVolumeGrande = findViewById(R.id.chipVolumeGrande);
        ivCheckVolPequeno = findViewById(R.id.ivCheckVolPequeno);
        ivCheckVolGrande = findViewById(R.id.ivCheckVolGrande);
        tvVolPequeno = findViewById(R.id.tvVolPequeno);
        tvVolGrande = findViewById(R.id.tvVolGrande);
        btnPasso1Continuar = findViewById(R.id.btnPasso1Continuar);

        // Passo 2
        btnMesAnterior = findViewById(R.id.btnMesAnterior);
        btnMesProximo = findViewById(R.id.btnMesProximo);
        tvMesAno = findViewById(R.id.tvMesAno);
        tvBairroSelecionadoInfo = findViewById(R.id.tvBairroSelecionadoInfo);
        rvCalendarioDias = findViewById(R.id.rvCalendarioDias);
        cardTurnoManha = findViewById(R.id.cardTurnoManha);
        cardTurnoTarde = findViewById(R.id.cardTurnoTarde);
        tvVagasManha = findViewById(R.id.tvVagasManha);
        tvVagasTarde = findViewById(R.id.tvVagasTarde);
        ivRadioManha = findViewById(R.id.ivRadioManha);
        ivRadioTarde = findViewById(R.id.ivRadioTarde);
        tvResumoSelecionadoRodape = findViewById(R.id.tvResumoSelecionadoRodape);
        btnPasso2Confirmar = findViewById(R.id.btnPasso2Confirmar);

        // Passo 3 (Confirmação)
        pillProtocolo = findViewById(R.id.pillProtocolo);
        tvFinalProtocolo = findViewById(R.id.tvFinalProtocolo);
        tvFinalData = findViewById(R.id.tvFinalData);
        tvFinalEndereco = findViewById(R.id.tvFinalEndereco);
        tvFinalSolicitante = findViewById(R.id.tvFinalSolicitante);
        tvFinalMaterial = findViewById(R.id.tvFinalMaterial);
        tvFinalVolume = findViewById(R.id.tvFinalVolume);
        btnVerSolicitacoesFinal = findViewById(R.id.btnVerSolicitacoesFinal);
        btnVoltarInicioFinal = findViewById(R.id.btnVoltarInicioFinal);
    }

    /**
     * Configura limites de caracteres, filtros contra caracteres inválidos/quebras de linha
     * e máscara automática de telefone brasileiro.
     */
    private void setupInputTreatment() {
        InputFilter nomeCharFilter = (source, start, end, dest, dstart, dend) -> {
            StringBuilder permitido = new StringBuilder();
            boolean alterado = false;
            for (int i = start; i < end; i++) {
                char c = source.charAt(i);
                if (Character.isLetter(c) || c == ' ' || c == '\'' || c == '-' || c == '.') {
                    permitido.append(c);
                } else {
                    alterado = true;
                }
            }
            return alterado ? permitido.toString() : null;
        };
        etNome.setFilters(new InputFilter[]{
                nomeCharFilter,
                new InputFilter.LengthFilter(ColetaViewModel.MAX_NOME_LENGTH)
        });
        etNome.addTextChangedListener(new SimpleAfterTextWatcher(() -> tilNome.setError(null)));

        InputFilter semQuebraLinhaFilter = (source, start, end, dest, dstart, dend) -> {
            StringBuilder limpo = new StringBuilder();
            boolean alterado = false;
            for (int i = start; i < end; i++) {
                char c = source.charAt(i);
                if (c == '\n' || c == '\r' || c == '\t') {
                    limpo.append(' ');
                    alterado = true;
                } else if (!Character.isISOControl(c)) {
                    limpo.append(c);
                } else {
                    alterado = true;
                }
            }
            return alterado ? limpo.toString() : null;
        };
        etEndereco.setFilters(new InputFilter[]{
                semQuebraLinhaFilter,
                new InputFilter.LengthFilter(ColetaViewModel.MAX_ENDERECO_LENGTH)
        });
        etEndereco.addTextChangedListener(new SimpleAfterTextWatcher(() -> tilEndereco.setError(null)));

        etTelefone.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(ColetaViewModel.MAX_TELEFONE_LENGTH)
        });
        etTelefone.addTextChangedListener(new TextWatcher() {
            private boolean isFormatting;

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // Sem ação
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Sem ação
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (isFormatting) {
                    return;
                }
                tilTelefone.setError(null);
                String atual = s.toString();
                String formatado = ColetaViewModel.formatarTelefone(atual);
                if (!atual.equals(formatado)) {
                    isFormatting = true;
                    s.replace(0, s.length(), formatado);
                    isFormatting = false;
                }
            }
        });
    }

    private void setupSpinners() {
        ArrayAdapter<String> adapterBairros = new ArrayAdapter<>(
                this, R.layout.item_spinner, ColetaViewModel.BAIRROS_ITAJAI
        );
        adapterBairros.setDropDownViewResource(R.layout.item_spinner_dropdown);
        spBairro.setAdapter(adapterBairros);
        spBairro.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0) {
                    tvErroBairro.setVisibility(View.GONE);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Sem ação
            }
        });

        ArrayAdapter<String> adapterMateriais = new ArrayAdapter<>(
                this, R.layout.item_spinner, ColetaViewModel.TIPOS_MATERIAL
        );
        adapterMateriais.setDropDownViewResource(R.layout.item_spinner_dropdown);
        spMaterial.setAdapter(adapterMateriais);
    }

    private void setupVolumeChips() {
        atualizarVisualChipsVolume();
        chipVolumePequeno.setOnClickListener(v -> {
            volumeSelecionado = VOLUME_PEQUENO;
            atualizarVisualChipsVolume();
        });
        chipVolumeGrande.setOnClickListener(v -> {
            volumeSelecionado = VOLUME_GRANDE;
            atualizarVisualChipsVolume();
        });
    }

    private void atualizarVisualChipsVolume() {
        boolean isPequeno = VOLUME_PEQUENO.equals(volumeSelecionado);
        int primary = ContextCompat.getColor(this, R.color.primary);
        int textPrimary = ContextCompat.getColor(this, R.color.text_primary);

        chipVolumePequeno.setBackgroundResource(
                isPequeno ? R.drawable.bg_chip_volume_selected : R.drawable.bg_chip_volume_unselected
        );
        ivCheckVolPequeno.setVisibility(isPequeno ? View.VISIBLE : View.GONE);
        tvVolPequeno.setTextColor(isPequeno ? primary : textPrimary);

        chipVolumeGrande.setBackgroundResource(
                !isPequeno ? R.drawable.bg_chip_volume_selected : R.drawable.bg_chip_volume_unselected
        );
        ivCheckVolGrande.setVisibility(!isPequeno ? View.VISIBLE : View.GONE);
        tvVolGrande.setTextColor(!isPequeno ? primary : textPrimary);
    }

    private void setupCustomCalendar() {
        mesExibido.set(Calendar.DAY_OF_MONTH, 1);
        mesExibido.set(Calendar.HOUR_OF_DAY, 0);
        mesExibido.set(Calendar.MINUTE, 0);
        mesExibido.set(Calendar.SECOND, 0);
        mesExibido.set(Calendar.MILLISECOND, 0);

        dataSelecionadaIso = ColetaViewModel.hojeIso();

        rvCalendarioDias.setLayoutManager(new GridLayoutManager(this, 7));
        calendarAdapter = new CalendarDayAdapter(dateIso -> {
            dataSelecionadaIso = dateIso;
            renderizarGradeCalendario();
            atualizarHorariosLivresParaSelecaoAtual();
        });
        rvCalendarioDias.setAdapter(calendarAdapter);
        renderizarGradeCalendario();
    }

    private void renderizarGradeCalendario() {
        int ano = mesExibido.get(Calendar.YEAR);
        int mes = mesExibido.get(Calendar.MONTH);
        tvMesAno.setText(ColetaViewModel.nomeMesAno(ano, mes));

        // US06: desabilita botão de mês anterior se já estamos no mês atual
        Calendar hojeCal = Calendar.getInstance();
        boolean podeVoltarMes = (ano > hojeCal.get(Calendar.YEAR))
                || (ano == hojeCal.get(Calendar.YEAR) && mes > hojeCal.get(Calendar.MONTH));
        btnMesAnterior.setEnabled(podeVoltarMes);
        btnMesAnterior.setAlpha(podeVoltarMes ? 1.0f : 0.3f);

        String hojeIso = ColetaViewModel.hojeIso();

        Calendar primeiroDia = Calendar.getInstance();
        primeiroDia.set(ano, mes, 1, 0, 0, 0);
        int primeiroDiaSemana = primeiroDia.get(Calendar.DAY_OF_WEEK); // Calendar.SUNDAY = 1
        int totalDiasMes = primeiroDia.getActualMaximum(Calendar.DAY_OF_MONTH);

        List<CalendarDayAdapter.DayItem> cells = new ArrayList<>();
        for (int i = 1; i < primeiroDiaSemana; i++) {
            cells.add(new CalendarDayAdapter.DayItem(0, "", true, false));
        }

        for (int dia = 1; dia <= totalDiasMes; dia++) {
            String iso = String.format(Locale.US, "%04d-%02d-%02d", ano, mes + 1, dia);
            boolean passado = ColetaViewModel.isDataPassada(iso, hojeIso);
            boolean lotado = diasLotadosMesAtual.contains(iso);
            boolean selecionado = iso.equals(dataSelecionadaIso);
            cells.add(new CalendarDayAdapter.DayItem(dia, iso, passado || lotado, selecionado));
        }

        calendarAdapter.setDays(cells);
    }

    private void setupObservers() {
        viewModel.getDiasLotadosMes().observe(this, lotados -> {
            diasLotadosMesAtual = lotados != null ? lotados : new HashSet<>();
            renderizarGradeCalendario();
        });

        // US03: Atualiza vagas livres de Manhã (08h-12h) e Tarde (13h-17h) para o bairro e data
        viewModel.getHorariosLivres().observe(this, livres -> {
            horariosLivresManha = ColetaViewModel.filtrarHorariosPorTurno(livres, true);
            horariosLivresTarde = ColetaViewModel.filtrarHorariosPorTurno(livres, false);

            int vagasManha = horariosLivresManha.size();
            int vagasTarde = horariosLivresTarde.size();

            tvVagasManha.setText(formatarTextoVagas(vagasManha));
            tvVagasTarde.setText(formatarTextoVagas(vagasTarde));

            // Se o turno selecionado esgotou, alterna automaticamente para o outro se disponível
            if (turnoManhaSelecionado && vagasManha == 0 && vagasTarde > 0) {
                turnoManhaSelecionado = false;
            } else if (!turnoManhaSelecionado && vagasTarde == 0 && vagasManha > 0) {
                turnoManhaSelecionado = true;
            }

            atualizarVisualTurnos();
        });

        // US04 & US07: Reage ao salvamento atômico e vai para a Tela 4 (Confirmação)
        viewModel.getResultadoAgendamento().observe(this, resultado -> {
            if (resultado == null) {
                return;
            }
            btnPasso2Confirmar.setEnabled(true);

            if (resultado.isSucesso() && resultado.getColeta() != null) {
                Coleta salva = resultado.getColeta();
                protocoloSalvo = salva.getProtocoloFormatado();
                tvFinalProtocolo.setText("Protocolo " + protocoloSalvo);
                tvFinalData.setText(ColetaViewModel.formatarDataExibicao(salva.getDataColeta())
                        + " • " + salva.getTurnoRotulo());
                tvFinalEndereco.setText(salva.getEnderecoCompleto());
                tvFinalSolicitante.setText(salva.getNome() + " • " + salva.getTelefone());
                tvFinalMaterial.setText(salva.getTipoEntulho());
                tvFinalVolume.setText(salva.getQuantidade());

                viewFlipper.setDisplayedChild(2);
                updateStepIndicator(2);
            } else if (resultado.isConflito()) {
                new AlertDialog.Builder(this)
                        .setTitle("Turno indisponível")
                        .setMessage(resultado.getMensagem())
                        .setPositiveButton("Escolher outra opção", (dialog, which) ->
                                atualizarHorariosLivresParaSelecaoAtual())
                        .show();
            } else {
                new AlertDialog.Builder(this)
                        .setTitle("Atenção")
                        .setMessage(resultado.getMensagem())
                        .setPositiveButton("OK", null)
                        .show();
            }

            viewModel.limparResultadoAgendamento();
        });
    }

    private String formatarTextoVagas(int vagas) {
        if (vagas <= 0) {
            return "Lotado neste dia";
        }
        if (vagas == 1) {
            return "1 vaga disponível neste dia";
        }
        return vagas + " vagas disponíveis neste dia";
    }

    private void atualizarVisualTurnos() {
        int primary = ContextCompat.getColor(this, R.color.primary);
        int textSecondary = ContextCompat.getColor(this, R.color.text_secondary);
        int statusRed = ContextCompat.getColor(this, R.color.status_red);

        boolean manhaDisponivel = !horariosLivresManha.isEmpty();
        boolean tardeDisponivel = !horariosLivresTarde.isEmpty();

        cardTurnoManha.setEnabled(manhaDisponivel);
        cardTurnoManha.setAlpha(manhaDisponivel ? 1.0f : 0.55f);
        cardTurnoManha.setBackgroundResource(
                turnoManhaSelecionado && manhaDisponivel
                        ? R.drawable.bg_shift_selected : R.drawable.bg_shift_unselected
        );
        ivRadioManha.setImageResource(
                turnoManhaSelecionado && manhaDisponivel
                        ? R.drawable.ic_radio_checked : R.drawable.ic_radio_unchecked
        );
        tvVagasManha.setTextColor(!manhaDisponivel ? statusRed : (turnoManhaSelecionado ? primary : textSecondary));

        cardTurnoTarde.setEnabled(tardeDisponivel);
        cardTurnoTarde.setAlpha(tardeDisponivel ? 1.0f : 0.55f);
        cardTurnoTarde.setBackgroundResource(
                !turnoManhaSelecionado && tardeDisponivel
                        ? R.drawable.bg_shift_selected : R.drawable.bg_shift_unselected
        );
        ivRadioTarde.setImageResource(
                !turnoManhaSelecionado && tardeDisponivel
                        ? R.drawable.ic_radio_checked : R.drawable.ic_radio_unchecked
        );
        tvVagasTarde.setTextColor(!tardeDisponivel ? statusRed : (!turnoManhaSelecionado ? primary : textSecondary));

        boolean temVaga = (turnoManhaSelecionado && manhaDisponivel) || (!turnoManhaSelecionado && tardeDisponivel);
        btnPasso2Confirmar.setEnabled(temVaga);
        btnPasso2Confirmar.setAlpha(temVaga ? 1.0f : 0.5f);

        String diaMes = ColetaViewModel.formatarDiaMesCurto(dataSelecionadaIso);
        if (!temVaga) {
            tvResumoSelecionadoRodape.setText(diaMes + " • Sem vagas disponíveis");
        } else {
            String turnoLabel = turnoManhaSelecionado ? "Manhã (08h–12h)" : "Tarde (13h–17h)";
            tvResumoSelecionadoRodape.setText(diaMes + " • " + turnoLabel);
        }
    }

    private void atualizarHorariosLivresParaSelecaoAtual() {
        String bairro = getBairroSelecionado();
        if (ColetaViewModel.isBairroValido(bairro) && dataSelecionadaIso != null) {
            viewModel.carregarHorariosLivres(dataSelecionadaIso, bairro);
            viewModel.carregarDiasLotadosMes(
                    mesExibido.get(Calendar.YEAR),
                    mesExibido.get(Calendar.MONTH),
                    bairro
            );
        }
    }

    private String getBairroSelecionado() {
        Object item = spBairro.getSelectedItem();
        return item != null ? item.toString() : "";
    }

    private String getMaterialSelecionado() {
        Object item = spMaterial.getSelectedItem();
        return item != null ? item.toString() : ColetaViewModel.TIPOS_MATERIAL[0];
    }

    private void setupListeners() {
        btnBackHeader.setOnClickListener(v -> voltarPasso());
        btnCloseHeader.setOnClickListener(v -> finish());

        btnUsarLocalizacao.setOnClickListener(v -> iniciarBuscaLocalizacao());

        btnPasso1Continuar.setOnClickListener(v -> {
            String endereco = ColetaViewModel.sanitizarTexto(etEndereco.getText().toString());
            String bairro = getBairroSelecionado();
            String nome = ColetaViewModel.sanitizarTexto(etNome.getText().toString());
            String telefone = ColetaViewModel.formatarTelefone(etTelefone.getText().toString());

            tilEndereco.setError(null);
            tilNome.setError(null);
            tilTelefone.setError(null);
            tvErroBairro.setVisibility(View.GONE);

            String erroEndereco = ColetaViewModel.validarEndereco(endereco);
            if (erroEndereco != null) {
                tilEndereco.setError(erroEndereco);
                etEndereco.requestFocus();
                return;
            }
            if (!ColetaViewModel.isBairroValido(bairro)) {
                tvErroBairro.setVisibility(View.VISIBLE);
                spBairro.requestFocus();
                return;
            }
            String erroNome = ColetaViewModel.validarNome(nome);
            if (erroNome != null) {
                tilNome.setError(erroNome);
                etNome.requestFocus();
                return;
            }
            String erroTelefone = ColetaViewModel.validarTelefone(telefone);
            if (erroTelefone != null) {
                tilTelefone.setError(erroTelefone);
                etTelefone.requestFocus();
                return;
            }

            if (!endereco.equals(etEndereco.getText().toString())) {
                etEndereco.setText(endereco);
            }
            if (!nome.equals(etNome.getText().toString())) {
                etNome.setText(nome);
            }

            tvBairroSelecionadoInfo.setText(bairro);
            viewFlipper.setDisplayedChild(1);
            updateStepIndicator(1);
            atualizarHorariosLivresParaSelecaoAtual();
        });

        btnMesAnterior.setOnClickListener(v -> {
            mesExibido.add(Calendar.MONTH, -1);
            renderizarGradeCalendario();
            viewModel.carregarDiasLotadosMes(
                    mesExibido.get(Calendar.YEAR),
                    mesExibido.get(Calendar.MONTH),
                    getBairroSelecionado()
            );
        });

        btnMesProximo.setOnClickListener(v -> {
            mesExibido.add(Calendar.MONTH, 1);
            renderizarGradeCalendario();
            viewModel.carregarDiasLotadosMes(
                    mesExibido.get(Calendar.YEAR),
                    mesExibido.get(Calendar.MONTH),
                    getBairroSelecionado()
            );
        });

        cardTurnoManha.setOnClickListener(v -> {
            if (!horariosLivresManha.isEmpty()) {
                turnoManhaSelecionado = true;
                atualizarVisualTurnos();
            }
        });

        cardTurnoTarde.setOnClickListener(v -> {
            if (!horariosLivresTarde.isEmpty()) {
                turnoManhaSelecionado = false;
                atualizarVisualTurnos();
            }
        });

        btnPasso2Confirmar.setOnClickListener(v -> {
            List<String> vagasTurno = turnoManhaSelecionado ? horariosLivresManha : horariosLivresTarde;
            if (vagasTurno.isEmpty()) {
                return;
            }
            btnPasso2Confirmar.setEnabled(false);

            String horarioEscolhido = vagasTurno.get(0);
            viewModel.salvarAgendamento(
                    ColetaViewModel.sanitizarTexto(etNome.getText().toString()),
                    ColetaViewModel.sanitizarTexto(etEndereco.getText().toString()),
                    getBairroSelecionado(),
                    ColetaViewModel.formatarTelefone(etTelefone.getText().toString()),
                    getMaterialSelecionado(),
                    volumeSelecionado,
                    dataSelecionadaIso,
                    horarioEscolhido
            );
        });

        pillProtocolo.setOnClickListener(v -> {
            if (!protocoloSalvo.isEmpty()) {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(ClipData.newPlainText("Protocolo", protocoloSalvo));
                    Toast.makeText(this, "Protocolo " + protocoloSalvo + " copiado!", Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnVerSolicitacoesFinal.setOnClickListener(v -> {
            startActivity(new Intent(SolicitarColetaActivity.this, MinhasSolicitacoesActivity.class));
            finish();
        });

        btnVoltarInicioFinal.setOnClickListener(v -> finish());
    }

    // ==================== GEOLOCALIZAÇÃO REAL (GPS / REDE + GEOCODER) ====================

    private void iniciarBuscaLocalizacao() {
        if (buscandoLocalizacao) {
            return;
        }
        boolean fineGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean coarseGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;

        if (!fineGranted && !coarseGranted) {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
            return;
        }
        obterLocalizacaoAtual();
    }

    @SuppressLint("MissingPermission")
    private void obterLocalizacaoAtual() {
        LocationManager locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (locationManager == null) {
            Toast.makeText(this, "Serviço de localização indisponível no aparelho.", Toast.LENGTH_SHORT).show();
            return;
        }

        String provider = escolherMelhorProvider(locationManager);
        if (provider == null) {
            Toast.makeText(
                    this,
                    "Ative o GPS / Localização nas configurações do aparelho e tente novamente.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        definirEstadoBuscaLocalizacao(true);
        cancelarBuscaLocalizacaoPendente();
        locationCancellationSignal = new CancellationSignal();

        locationTimeoutRunnable = () -> {
            if (!buscandoLocalizacao) {
                return;
            }
            cancelarBuscaLocalizacaoPendente();
            Location fallback = obterUltimaLocalizacaoConhecida(locationManager);
            if (fallback != null) {
                converterCoordenadasEmEndereco(fallback);
            } else {
                definirEstadoBuscaLocalizacao(false);
                Toast.makeText(
                        this,
                        "Não foi possível obter o sinal de GPS agora. Tente novamente ou digite o endereço.",
                        Toast.LENGTH_LONG
                ).show();
            }
        };
        mainHandler.postDelayed(locationTimeoutRunnable, LOCATION_TIMEOUT_MS);

        try {
            LocationManagerCompat.getCurrentLocation(
                    locationManager,
                    provider,
                    locationCancellationSignal,
                    ContextCompat.getMainExecutor(this),
                    location -> {
                        if (!buscandoLocalizacao) {
                            return;
                        }
                        cancelarBuscaLocalizacaoPendente();
                        Location resolvida = location != null ? location : obterUltimaLocalizacaoConhecida(locationManager);
                        if (resolvida != null) {
                            converterCoordenadasEmEndereco(resolvida);
                        } else {
                            definirEstadoBuscaLocalizacao(false);
                            Toast.makeText(
                                    this,
                                    "Localização indisponível no momento. Verifique o GPS ou digite manualmente.",
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }
            );
        } catch (Exception e) {
            cancelarBuscaLocalizacaoPendente();
            Location fallback = obterUltimaLocalizacaoConhecida(locationManager);
            if (fallback != null) {
                converterCoordenadasEmEndereco(fallback);
            } else {
                definirEstadoBuscaLocalizacao(false);
                Toast.makeText(this, "Erro ao consultar localização. Digite seu endereço manualmente.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private String escolherMelhorProvider(LocationManager lm) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && lm.getAllProviders().contains(LocationManager.FUSED_PROVIDER)
                && lm.isProviderEnabled(LocationManager.FUSED_PROVIDER)) {
            return LocationManager.FUSED_PROVIDER;
        }
        if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            return LocationManager.GPS_PROVIDER;
        }
        if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            return LocationManager.NETWORK_PROVIDER;
        }
        return null;
    }

    @SuppressLint("MissingPermission")
    private Location obterUltimaLocalizacaoConhecida(LocationManager lm) {
        Location melhor = null;
        for (String p : lm.getProviders(true)) {
            try {
                Location candidate = lm.getLastKnownLocation(p);
                if (candidate == null) {
                    continue;
                }
                if (melhor == null || candidate.getTime() > melhor.getTime()) {
                    melhor = candidate;
                }
            } catch (SecurityException ignored) {
                // ignora provider sem permissão
            }
        }
        return melhor;
    }

    private void converterCoordenadasEmEndereco(Location location) {
        if (!Geocoder.isPresent()) {
            aplicarCoordenadasSemGeocoder(location);
            return;
        }

        Geocoder geocoder = new Geocoder(this, Locale.forLanguageTag("pt-BR"));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 1, new Geocoder.GeocodeListener() {
                @Override
                public void onGeocode(@NonNull List<Address> addresses) {
                    mainHandler.post(() -> {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (addresses != null && !addresses.isEmpty()) {
                            aplicarEnderecoObtido(addresses.get(0));
                        } else {
                            aplicarCoordenadasSemGeocoder(location);
                        }
                    });
                }

                @Override
                public void onError(String errorMessage) {
                    mainHandler.post(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            aplicarCoordenadasSemGeocoder(location);
                        }
                    });
                }
            });
        } else {
            geocodeExecutor.execute(() -> {
                Address encontrado = null;
                try {
                    @SuppressWarnings("deprecation")
                    List<Address> list = geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 1);
                    if (list != null && !list.isEmpty()) {
                        encontrado = list.get(0);
                    }
                } catch (IOException ignored) {
                    // tratado no fallback abaixo
                }
                final Address resultado = encontrado;
                mainHandler.post(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (resultado != null) {
                        aplicarEnderecoObtido(resultado);
                    } else {
                        aplicarCoordenadasSemGeocoder(location);
                    }
                });
            });
        }
    }

    private void aplicarEnderecoObtido(Address address) {
        definirEstadoBuscaLocalizacao(false);

        String rua = address.getThoroughfare();
        String numero = address.getSubThoroughfare();
        String enderecoMontado;

        if (rua != null && !rua.trim().isEmpty()) {
            enderecoMontado = (numero != null && !numero.trim().isEmpty())
                    ? rua.trim() + ", " + numero.trim()
                    : rua.trim();
        } else if (address.getAddressLine(0) != null && !address.getAddressLine(0).trim().isEmpty()) {
            String linha = address.getAddressLine(0);
            int idx = linha.indexOf(" - ");
            enderecoMontado = idx > 0 ? linha.substring(0, idx) : linha;
        } else {
            enderecoMontado = String.format(Locale.US, "Lat %.5f, Lng %.5f",
                    address.getLatitude(), address.getLongitude());
        }

        enderecoMontado = ColetaViewModel.sanitizarTexto(enderecoMontado);
        if (enderecoMontado.length() > ColetaViewModel.MAX_ENDERECO_LENGTH) {
            enderecoMontado = enderecoMontado.substring(0, ColetaViewModel.MAX_ENDERECO_LENGTH).trim();
        }

        etEndereco.setText(enderecoMontado);
        tilEndereco.setError(null);

        int idxBairro = encontrarIndiceBairroItajai(address.getSubLocality(), address.getAddressLine(0));
        if (idxBairro > 0) {
            spBairro.setSelection(idxBairro);
            tvErroBairro.setVisibility(View.GONE);
            Toast.makeText(
                    this,
                    "Localização preenchida (" + ColetaViewModel.BAIRROS_ITAJAI[idxBairro] + ", Itajaí/SC)",
                    Toast.LENGTH_SHORT
            ).show();
        } else {
            Toast.makeText(
                    this,
                    "Endereço obtido pelo GPS! Selecione seu bairro em Itajaí/SC.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void aplicarCoordenadasSemGeocoder(Location location) {
        definirEstadoBuscaLocalizacao(false);
        String coords = String.format(Locale.US, "Localização GPS (%.5f, %.5f)",
                location.getLatitude(), location.getLongitude());
        etEndereco.setText(coords);
        tilEndereco.setError(null);
        Toast.makeText(
                this,
                "Coordenadas obtidas! Sem internet para buscar o nome da rua — complete o endereço e o bairro.",
                Toast.LENGTH_LONG
        ).show();
    }

    private int encontrarIndiceBairroItajai(String subLocality, String addressLine) {
        String alvoPrincipal = normalizarParaComparacao(subLocality);
        if (!alvoPrincipal.isEmpty()) {
            for (int i = 1; i < ColetaViewModel.BAIRROS_ITAJAI.length; i++) {
                String candidato = normalizarParaComparacao(ColetaViewModel.BAIRROS_ITAJAI[i]);
                if (candidato.equals(alvoPrincipal) || alvoPrincipal.contains(candidato) || candidato.contains(alvoPrincipal)) {
                    return i;
                }
            }
        }
        String linhaNorm = normalizarParaComparacao(addressLine);
        if (!linhaNorm.isEmpty()) {
            for (int i = 1; i < ColetaViewModel.BAIRROS_ITAJAI.length; i++) {
                String candidato = normalizarParaComparacao(ColetaViewModel.BAIRROS_ITAJAI[i]);
                if (linhaNorm.contains(candidato)) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static String normalizarParaComparacao(String texto) {
        if (texto == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(texto, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    private void definirEstadoBuscaLocalizacao(boolean carregando) {
        buscandoLocalizacao = carregando;
        btnUsarLocalizacao.setEnabled(!carregando);
        btnUsarLocalizacao.setAlpha(carregando ? 0.65f : 1.0f);
        if (tvUsarLocalizacao != null) {
            tvUsarLocalizacao.setText(carregando ? "Buscando localização..." : "Usar minha localização atual");
        }
    }

    private void cancelarBuscaLocalizacaoPendente() {
        if (locationTimeoutRunnable != null) {
            mainHandler.removeCallbacks(locationTimeoutRunnable);
            locationTimeoutRunnable = null;
        }
        if (locationCancellationSignal != null) {
            locationCancellationSignal.cancel();
            locationCancellationSignal = null;
        }
    }

    // ==================== STEPPER ====================

    private void updateStepIndicator(int stepIndex) {
        int colorPrimary = ContextCompat.getColor(this, R.color.primary);
        int colorSecondary = ContextCompat.getColor(this, R.color.text_secondary);
        int colorWhite = ContextCompat.getColor(this, R.color.white);
        int colorLineInactive = 0xFFD6DDD8;

        // Reset padrão
        stepCircle1.setBackgroundResource(R.drawable.bg_circle_inactive);
        stepCircle2.setBackgroundResource(R.drawable.bg_circle_inactive);
        stepCircle3.setBackgroundResource(R.drawable.bg_circle_inactive);

        stepCircle1.setText("1");
        stepCircle2.setText("2");
        stepCircle3.setText("3");

        stepCircle1.setTextColor(colorSecondary);
        stepCircle2.setTextColor(colorSecondary);
        stepCircle3.setTextColor(colorSecondary);

        stepText1.setTextColor(colorSecondary);
        stepText2.setTextColor(colorSecondary);
        stepText3.setTextColor(colorSecondary);

        stepLine1.setBackgroundColor(colorLineInactive);
        stepLine2.setBackgroundColor(colorLineInactive);

        if (stepIndex == 0) {
            tvHeaderTitle.setText("Nova solicitação");
            btnBackHeader.setVisibility(View.VISIBLE);
            btnCloseHeader.setVisibility(View.INVISIBLE);

            stepCircle1.setBackgroundResource(R.drawable.bg_circle_active);
            stepCircle1.setTextColor(colorWhite);
            stepText1.setTextColor(colorPrimary);
        } else if (stepIndex == 1) {
            tvHeaderTitle.setText("Data e turno");
            btnBackHeader.setVisibility(View.VISIBLE);
            btnCloseHeader.setVisibility(View.INVISIBLE);

            stepCircle1.setBackgroundResource(R.drawable.bg_step_done);
            stepCircle1.setText("✓");
            stepCircle1.setTextColor(colorPrimary);
            stepText1.setTextColor(colorPrimary);
            stepLine1.setBackgroundColor(colorPrimary);

            stepCircle2.setBackgroundResource(R.drawable.bg_circle_active);
            stepCircle2.setTextColor(colorWhite);
            stepText2.setTextColor(colorPrimary);
        } else {
            tvHeaderTitle.setText("Confirmação");
            btnBackHeader.setVisibility(View.INVISIBLE);
            btnCloseHeader.setVisibility(View.VISIBLE);

            stepCircle1.setBackgroundResource(R.drawable.bg_step_done);
            stepCircle1.setText("✓");
            stepCircle1.setTextColor(colorPrimary);
            stepText1.setTextColor(colorPrimary);
            stepLine1.setBackgroundColor(colorPrimary);

            stepCircle2.setBackgroundResource(R.drawable.bg_step_done);
            stepCircle2.setText("✓");
            stepCircle2.setTextColor(colorPrimary);
            stepText2.setTextColor(colorPrimary);
            stepLine2.setBackgroundColor(colorPrimary);

            stepCircle3.setBackgroundResource(R.drawable.bg_circle_active);
            stepCircle3.setText("✓");
            stepCircle3.setTextColor(colorWhite);
            stepText3.setTextColor(colorPrimary);
        }
    }

    private void voltarPasso() {
        int current = viewFlipper.getDisplayedChild();
        if (current == 1) {
            viewFlipper.setDisplayedChild(0);
            updateStepIndicator(0);
        } else {
            finish();
        }
    }

    /**
     * Exposto para validação em testes instrumentados (T09).
     */
    public boolean isDataPassadaBloqueadaNoCalendario() {
        Calendar hoje = Calendar.getInstance();
        hoje.add(Calendar.DAY_OF_MONTH, -1);
        String ontemIso = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(hoje.getTime());
        return ColetaViewModel.isDataPassada(ontemIso, ColetaViewModel.hojeIso())
                && !btnMesAnterior.isEnabled();
    }

    private static class SimpleAfterTextWatcher implements TextWatcher {
        private final Runnable onAfterChange;

        SimpleAfterTextWatcher(Runnable onAfterChange) {
            this.onAfterChange = onAfterChange;
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            // Sem ação
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            // Sem ação
        }

        @Override
        public void afterTextChanged(Editable s) {
            onAfterChange.run();
        }
    }
}
