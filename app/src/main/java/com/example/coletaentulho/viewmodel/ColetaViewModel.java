package com.example.coletaentulho.viewmodel;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.coletaentulho.data.AppDatabase;
import com.example.coletaentulho.data.Coleta;
import com.example.coletaentulho.repository.ColetaRepository;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ColetaViewModel extends ViewModel {

    public static final String BAIRRO_SELECIONE = "Selecione o bairro";

    // Limites de entrada para impedir estouro de caixas de texto e garantir consistência
    public static final int MIN_NOME_LENGTH = 3;
    public static final int MAX_NOME_LENGTH = 60;
    public static final int MIN_ENDERECO_LENGTH = 5;
    public static final int MAX_ENDERECO_LENGTH = 100;
    public static final int MIN_TELEFONE_DIGITS = 10;
    public static final int MAX_TELEFONE_DIGITS = 11;
    public static final int MAX_TELEFONE_LENGTH = 15;

    public static final String[] BAIRROS_ITAJAI = {
            BAIRRO_SELECIONE,
            "Barra do Rio",
            "Cabeçudas",
            "Canhanduba",
            "Carvalho",
            "Centro",
            "Cidade Nova",
            "Cordeiros",
            "Dom Bosco",
            "Espinheiros",
            "Fazenda",
            "Fazendinha",
            "Imaruí",
            "Itaipava",
            "Jardim Esperança",
            "Limoeiro",
            "Murta",
            "Nossa Senhora das Graças",
            "Praia Brava",
            "Ressacada",
            "Salseiros",
            "Santa Regina",
            "São João",
            "São Judas",
            "São Vicente",
            "Vila Operária",
            "Zona Rural"
    };

    public static final String[] TIPOS_MATERIAL = {
            "Alvenaria / Concreto / Tijolos",
            "Madeira / Móveis velhos",
            "Restos de poda / Galhos",
            "Gesso / Drywall",
            "Metais / Sucata",
            "Resíduos misturados de obra",
            "Outros materiais recicláveis"
    };

    /**
     * Grade padrão de horários (08:00 às 17:00, intervalos de 1 hora — 10 horários por dia),
     * dividida em Turno Manhã (08h–12h: 5 vagas) e Turno Tarde (13h–17h: 5 vagas).
     */
    public static final List<String> HORARIOS_MANHA = Collections.unmodifiableList(Arrays.asList(
            "08:00", "09:00", "10:00", "11:00", "12:00"
    ));

    public static final List<String> HORARIOS_TARDE = Collections.unmodifiableList(Arrays.asList(
            "13:00", "14:00", "15:00", "16:00", "17:00"
    ));

    public static final List<String> GRADE_HORARIOS = Collections.unmodifiableList(Arrays.asList(
            "08:00", "09:00", "10:00", "11:00", "12:00",
            "13:00", "14:00", "15:00", "16:00", "17:00"
    ));

    private static final String[] MESES_CURTOS = {
            "jan", "fev", "mar", "abr", "mai", "jun",
            "jul", "ago", "set", "out", "nov", "dez"
    };

    private static final String[] MESES_LONGOS = {
            "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
            "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
    };

    private final ColetaRepository repository;

    private final MutableLiveData<List<String>> horariosLivres = new MutableLiveData<>();
    private final MutableLiveData<Set<String>> diasLotadosMes = new MutableLiveData<>(new HashSet<>());
    private final MutableLiveData<ResultadoAgendamento> resultadoAgendamento = new MutableLiveData<>();

    public ColetaViewModel(ColetaRepository repository) {
        this.repository = repository;
    }

    public LiveData<List<String>> getHorariosLivres() {
        return horariosLivres;
    }

    public LiveData<Set<String>> getDiasLotadosMes() {
        return diasLotadosMes;
    }

    public LiveData<ResultadoAgendamento> getResultadoAgendamento() {
        return resultadoAgendamento;
    }

    public void limparResultadoAgendamento() {
        resultadoAgendamento.setValue(null);
    }

    public LiveData<List<Coleta>> getTodasColetas() {
        return repository.getAllColetas();
    }

    public LiveData<List<Coleta>> getColetasByData(String dataIso) {
        return repository.getColetasByData(dataIso);
    }

    public LiveData<List<Coleta>> getColetasByDataAndBairro(String dataIso, String bairro) {
        return repository.getColetasByDataAndBairro(dataIso, bairro);
    }

    public LiveData<Coleta> getColetaById(int id) {
        return repository.getColetaById(id);
    }

    public void atualizarStatus(int id, String novoStatus) {
        repository.atualizarStatusAsync(id, novoStatus);
    }

    /**
     * Regra de negócio (US03): retorna apenas os horários da grade (08:00 a 17:00)
     * que ainda estão livres para a data (yyyy-MM-dd) e bairro informados.
     */
    public List<String> calcularHorariosLivres(String dataIso, String bairro) {
        if (isBlank(dataIso) || !isBairroValido(bairro)) {
            return new ArrayList<>(GRADE_HORARIOS);
        }
        List<String> ocupados = repository.getHorariosOcupadosSync(dataIso.trim(), bairro.trim());
        Set<String> ocupadosSet = new HashSet<>(ocupados);

        List<String> livres = new ArrayList<>();
        for (String horario : GRADE_HORARIOS) {
            if (!ocupadosSet.contains(horario)) {
                livres.add(horario);
            }
        }
        return livres;
    }

    public void carregarHorariosLivres(String dataIso, String bairro) {
        repository.executarEmBackground(() -> {
            List<String> livres = calcularHorariosLivres(dataIso, bairro);
            horariosLivres.postValue(livres);
        });
    }

    /**
     * Verifica quais dias do mês (1..maxDay) estão com todas as 10 vagas ocupadas para o bairro.
     */
    public void carregarDiasLotadosMes(int ano, int mesZeroBased, String bairro) {
        repository.executarEmBackground(() -> {
            Set<String> lotados = new HashSet<>();
            if (isBairroValido(bairro)) {
                java.util.Calendar cal = java.util.Calendar.getInstance();
                cal.set(ano, mesZeroBased, 1);
                int diasNoMes = cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
                String bairroLimpo = bairro.trim();
                for (int dia = 1; dia <= diasNoMes; dia++) {
                    String dataIso = String.format(Locale.US, "%04d-%02d-%02d", ano, mesZeroBased + 1, dia);
                    List<String> ocupados = repository.getHorariosOcupadosSync(dataIso, bairroLimpo);
                    if (ocupados != null && ocupados.size() >= GRADE_HORARIOS.size()) {
                        lotados.add(dataIso);
                    }
                }
            }
            diasLotadosMes.postValue(lotados);
        });
    }

    public static List<String> filtrarHorariosPorTurno(List<String> livres, boolean manha) {
        List<String> resultado = new ArrayList<>();
        if (livres == null) {
            return resultado;
        }
        List<String> referencia = manha ? HORARIOS_MANHA : HORARIOS_TARDE;
        for (String h : livres) {
            if (referencia.contains(h)) {
                resultado.add(h);
            }
        }
        return resultado;
    }

    public static String nomeMesAno(int ano, int mesZeroBased) {
        if (mesZeroBased < 0 || mesZeroBased > 11) {
            return String.valueOf(ano);
        }
        return MESES_LONGOS[mesZeroBased] + " " + ano;
    }

    public static String formatarDataCurta(String dataIso) {
        if (isBlank(dataIso)) {
            return "";
        }
        String[] partes = dataIso.trim().split("-");
        if (partes.length == 3) {
            try {
                int dia = Integer.parseInt(partes[2]);
                int mes = Integer.parseInt(partes[1]) - 1;
                if (mes >= 0 && mes < 12) {
                    return dia + " " + MESES_CURTOS[mes] + " " + partes[0];
                }
            } catch (NumberFormatException ignored) {
                // fallback abaixo
            }
        }
        return formatarDataExibicao(dataIso);
    }

    public static String formatarDiaMesCurto(String dataIso) {
        if (isBlank(dataIso)) {
            return "";
        }
        String[] partes = dataIso.trim().split("-");
        if (partes.length == 3) {
            try {
                int dia = Integer.parseInt(partes[2]);
                int mes = Integer.parseInt(partes[1]) - 1;
                if (mes >= 0 && mes < 12) {
                    return dia + " " + MESES_CURTOS[mes];
                }
            } catch (NumberFormatException ignored) {
                // fallback abaixo
            }
        }
        return formatarDataExibicao(dataIso);
    }

    /**
     * Regra de negócio (US06): verifica se a data informada (yyyy-MM-dd) é anterior à data atual.
     */
    public static boolean isDataPassada(String dataIso, String hojeIso) {
        if (isBlank(dataIso) || isBlank(hojeIso)) {
            return true;
        }
        return dataIso.trim().compareTo(hojeIso.trim()) < 0;
    }

    /**
     * Regra de negócio (US05): valida se o bairro foi escolhido explicitamente da lista.
     */
    public static boolean isBairroValido(String bairro) {
        if (isBlank(bairro)) {
            return false;
        }
        String limpo = bairro.trim();
        return !BAIRRO_SELECIONE.equalsIgnoreCase(limpo);
    }

    public static String hojeIso() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public static String formatarDataExibicao(String dataIso) {
        if (isBlank(dataIso)) {
            return "";
        }
        String[] partes = dataIso.trim().split("-");
        if (partes.length == 3) {
            return partes[2] + "/" + partes[1] + "/" + partes[0];
        }
        return dataIso;
    }

    /**
     * Remove quebras de linha, espaços nas pontas e múltiplos espaços consecutivos.
     */
    public static String sanitizarTexto(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replaceAll("[\\r\\n\\t]+", " ")
                .replaceAll("\\s{2,}", " ")
                .trim();
    }

    /**
     * Extrai apenas os dígitos numéricos de uma string.
     */
    public static String extrairDigitos(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replaceAll("\\D+", "");
    }

    /**
     * Formata dígitos brasileiros como (XX) XXXX-XXXX ou (XX) XXXXX-XXXX.
     * Também suporta digitação parcial em tempo real na máscara.
     */
    public static String formatarTelefone(String raw) {
        String digitos = extrairDigitos(raw);
        if (digitos.length() > MAX_TELEFONE_DIGITS) {
            digitos = digitos.substring(0, MAX_TELEFONE_DIGITS);
        }
        int len = digitos.length();
        if (len == 0) {
            return "";
        }
        if (len <= 2) {
            return "(" + digitos;
        }
        if (len <= 6) {
            return "(" + digitos.substring(0, 2) + ") " + digitos.substring(2);
        }
        if (len <= 10) {
            return "(" + digitos.substring(0, 2) + ") "
                    + digitos.substring(2, 6) + "-" + digitos.substring(6);
        }
        return "(" + digitos.substring(0, 2) + ") "
                + digitos.substring(2, 7) + "-" + digitos.substring(7);
    }

    public static String validarNome(String nome) {
        String limpo = sanitizarTexto(nome);
        if (limpo.isEmpty()) {
            return "Informe seu nome completo.";
        }
        if (limpo.length() < MIN_NOME_LENGTH) {
            return "Nome muito curto (mínimo de " + MIN_NOME_LENGTH + " caracteres).";
        }
        if (limpo.length() > MAX_NOME_LENGTH) {
            return "Nome muito longo (máximo de " + MAX_NOME_LENGTH + " caracteres).";
        }
        if (limpo.matches(".*\\d.*")) {
            return "O nome não deve conter números.";
        }
        if (!limpo.matches(".*\\p{L}.*")) {
            return "Informe um nome válido.";
        }
        return null;
    }

    public static String validarEndereco(String endereco) {
        String limpo = sanitizarTexto(endereco);
        if (limpo.isEmpty()) {
            return "Informe o endereço da coleta.";
        }
        if (limpo.length() < MIN_ENDERECO_LENGTH) {
            return "Endereço muito curto (informe rua e número).";
        }
        if (limpo.length() > MAX_ENDERECO_LENGTH) {
            return "Endereço muito longo (máximo de " + MAX_ENDERECO_LENGTH + " caracteres).";
        }
        return null;
    }

    public static String validarTelefone(String telefone) {
        String digitos = extrairDigitos(telefone);
        if (digitos.isEmpty()) {
            return "Informe seu telefone para contato.";
        }
        if (digitos.length() < MIN_TELEFONE_DIGITS || digitos.length() > MAX_TELEFONE_DIGITS) {
            return "Informe um telefone válido com DDD (10 ou 11 dígitos).";
        }
        return null;
    }

    /**
     * Regra de negócio completa (US01–US06): valida campos obrigatórios, limites de entrada,
     * bairro explícito, bloqueio de datas passadas e conflito de horário no mesmo bairro/data.
     */
    public ResultadoAgendamento validarESalvarSync(String nome,
                                                   String endereco,
                                                   String bairro,
                                                   String telefone,
                                                   String material,
                                                   String quantidade,
                                                   String dataIso,
                                                   String horario,
                                                   String hojeIso) {
        String erroNome = validarNome(nome);
        if (erroNome != null) {
            return ResultadoAgendamento.erroValidacao(erroNome);
        }
        String erroEndereco = validarEndereco(endereco);
        if (erroEndereco != null) {
            return ResultadoAgendamento.erroValidacao(erroEndereco);
        }
        if (!isBairroValido(bairro)) {
            return ResultadoAgendamento.erroValidacao("Selecione o bairro da coleta.");
        }
        String erroTelefone = validarTelefone(telefone);
        if (erroTelefone != null) {
            return ResultadoAgendamento.erroValidacao(erroTelefone);
        }
        if (isBlank(dataIso)) {
            return ResultadoAgendamento.erroValidacao("Selecione uma data para a coleta.");
        }
        if (isDataPassada(dataIso, hojeIso)) {
            return ResultadoAgendamento.erroDataPassada("Não é possível agendar em datas passadas.");
        }
        if (isBlank(horario) || !GRADE_HORARIOS.contains(horario.trim())) {
            return ResultadoAgendamento.erroValidacao("Selecione um horário disponível válido.");
        }

        String nomeLimpo = sanitizarTexto(nome);
        String enderecoLimpo = sanitizarTexto(endereco);
        String bairroLimpo = bairro.trim();
        String telefoneFormatado = formatarTelefone(telefone);
        String dataLimpa = dataIso.trim();
        String horarioLimpo = horario.trim();
        String dataExibicao = formatarDataExibicao(dataLimpa) + " às " + horarioLimpo;

        Coleta novaColeta = new Coleta(
                nomeLimpo,
                telefoneFormatado,
                enderecoLimpo,
                bairroLimpo,
                isBlank(material) ? "Alvenaria / Concreto / Tijolos" : material.trim(),
                isBlank(quantidade) ? "Até 10 sacos de entulho" : quantidade.trim(),
                dataLimpa,
                horarioLimpo,
                dataExibicao,
                Coleta.STATUS_RECEBIDA
        );

        long id = repository.inserirSeDisponivelSync(novaColeta);
        if (id == -1L) {
            return ResultadoAgendamento.erroConflito(
                    "O horário " + horarioLimpo + " já está ocupado no bairro " + bairroLimpo +
                            " em " + formatarDataExibicao(dataLimpa) + ". Escolha outro horário livre."
            );
        }

        novaColeta.setId((int) id);
        return ResultadoAgendamento.sucesso(id, novaColeta);
    }

    public void salvarAgendamento(String nome,
                                  String endereco,
                                  String bairro,
                                  String telefone,
                                  String material,
                                  String quantidade,
                                  String dataIso,
                                  String horario) {
        repository.executarEmBackground(() -> {
            ResultadoAgendamento resultado = validarESalvarSync(
                    nome, endereco, bairro, telefone, material, quantidade,
                    dataIso, horario, hojeIso()
            );
            resultadoAgendamento.postValue(resultado);
            if (!resultado.isSucesso() && resultado.isConflito()) {
                horariosLivres.postValue(calcularHorariosLivres(dataIso, bairro));
            }
        });
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static class Factory implements ViewModelProvider.Factory {
        private final Context appContext;

        public Factory(Context context) {
            this.appContext = context.getApplicationContext();
        }

        @NonNull
        @Override
        @SuppressWarnings("unchecked")
        public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
            if (modelClass.isAssignableFrom(ColetaViewModel.class)) {
                AppDatabase db = AppDatabase.getInstance(appContext);
                ColetaRepository repo = new ColetaRepository(db.coletaDao());
                return (T) new ColetaViewModel(repo);
            }
            throw new IllegalArgumentException("Unknown ViewModel class: " + modelClass.getName());
        }
    }
}
