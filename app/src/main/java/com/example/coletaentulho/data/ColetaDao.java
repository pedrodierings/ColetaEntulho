package com.example.coletaentulho.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

@Dao
public interface ColetaDao {

    @Insert
    long insert(Coleta coleta);

    @Query("SELECT * FROM coletas ORDER BY id DESC")
    LiveData<List<Coleta>> getAllColetas();

    @Query("SELECT * FROM coletas WHERE dataColeta = :dataColeta ORDER BY horario ASC, bairro ASC")
    LiveData<List<Coleta>> getColetasByData(String dataColeta);

    @Query("SELECT * FROM coletas WHERE dataColeta = :dataColeta AND bairro = :bairro ORDER BY horario ASC")
    LiveData<List<Coleta>> getColetasByDataAndBairro(String dataColeta, String bairro);

    @Query("SELECT * FROM coletas WHERE dataColeta = :dataColeta AND bairro = :bairro ORDER BY horario ASC")
    List<Coleta> getColetasByDataAndBairroSync(String dataColeta, String bairro);

    @Query("SELECT horario FROM coletas WHERE dataColeta = :dataColeta AND bairro = :bairro AND status != 'Cancelada'")
    List<String> getHorariosOcupadosSync(String dataColeta, String bairro);

    @Query("SELECT COUNT(*) FROM coletas WHERE dataColeta = :dataColeta AND bairro = :bairro AND horario = :horario AND status != 'Cancelada'")
    int countConflitoSync(String dataColeta, String bairro, String horario);

    @Query("SELECT * FROM coletas WHERE id = :id LIMIT 1")
    LiveData<Coleta> getColetaById(int id);

    @Query("UPDATE coletas SET status = :novoStatus WHERE id = :id")
    void updateStatus(int id, String novoStatus);

    @Delete
    void delete(Coleta coleta);

    /**
     * Verifica conflito e insere de forma atômica em uma única transação Room.
     * Retorna -1L caso o horário já esteja ocupado no mesmo bairro e data.
     */
    @Transaction
    default long inserirSeDisponivel(Coleta coleta) {
        int conflitos = countConflitoSync(
                coleta.getDataColeta(),
                coleta.getBairro(),
                coleta.getHorario()
        );
        if (conflitos > 0) {
            return -1L;
        }
        return insert(coleta);
    }
}
