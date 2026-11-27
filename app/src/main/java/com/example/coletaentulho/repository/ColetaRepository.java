package com.example.coletaentulho.repository;

import androidx.lifecycle.LiveData;

import com.example.coletaentulho.data.Coleta;
import com.example.coletaentulho.data.ColetaDao;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ColetaRepository {

    public interface Callback<T> {
        void onResult(T result);
    }

    private final ColetaDao coletaDao;
    private final ExecutorService executorService;

    public ColetaRepository(ColetaDao coletaDao) {
        this(coletaDao, Executors.newSingleThreadExecutor());
    }

    public ColetaRepository(ColetaDao coletaDao, ExecutorService executorService) {
        this.coletaDao = coletaDao;
        this.executorService = executorService;
    }

    public LiveData<List<Coleta>> getAllColetas() {
        return coletaDao.getAllColetas();
    }

    public LiveData<List<Coleta>> getColetasByData(String dataColeta) {
        return coletaDao.getColetasByData(dataColeta);
    }

    public LiveData<List<Coleta>> getColetasByDataAndBairro(String dataColeta, String bairro) {
        return coletaDao.getColetasByDataAndBairro(dataColeta, bairro);
    }

    public LiveData<Coleta> getColetaById(int id) {
        return coletaDao.getColetaById(id);
    }

    public List<String> getHorariosOcupadosSync(String dataColeta, String bairro) {
        List<String> ocupados = coletaDao.getHorariosOcupadosSync(dataColeta, bairro);
        return ocupados != null ? ocupados : Collections.emptyList();
    }

    public long inserirSeDisponivelSync(Coleta coleta) {
        return coletaDao.inserirSeDisponivel(coleta);
    }

    public void atualizarStatusAsync(int id, String novoStatus) {
        executorService.execute(() -> coletaDao.updateStatus(id, novoStatus));
    }

    public void executarEmBackground(Runnable tarefa) {
        executorService.execute(tarefa);
    }
}
