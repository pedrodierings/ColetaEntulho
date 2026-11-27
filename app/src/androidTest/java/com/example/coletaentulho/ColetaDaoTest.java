package com.example.coletaentulho;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.coletaentulho.data.AppDatabase;
import com.example.coletaentulho.data.Coleta;
import com.example.coletaentulho.data.ColetaDao;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

/**
 * Teste de integração com Room em memória (Quadro 11 — T06).
 */
@RunWith(AndroidJUnit4.class)
public class ColetaDaoTest {

    private AppDatabase db;
    private ColetaDao dao;

    @Before
    public void criarBancoEmMemoria() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        dao = db.coletaDao();
    }

    @After
    public void fecharBanco() {
        db.close();
    }

    @Test
    public void t06_insercaoConsultaEBloqueioAtomicoDeConflitoNoRoom() {
        Coleta c1 = new Coleta(
                "Dona Marlene", "(47) 99999-0001", "Rua das Flores, 123",
                "Centro", "Alvenaria", "Até 10 sacos",
                "2026-12-01", "09:00", "01/12/2026 às 09:00", Coleta.STATUS_RECEBIDA
        );

        long id1 = dao.inserirSeDisponivel(c1);
        assertTrue(id1 > 0);

        // Consulta por data e bairro
        List<Coleta> coletasCentro = dao.getColetasByDataAndBairroSync("2026-12-01", "Centro");
        assertEquals(1, coletasCentro.size());
        assertEquals("Dona Marlene", coletasCentro.get(0).getNome());

        // Horário ocupado retornado corretamente
        List<String> ocupados = dao.getHorariosOcupadosSync("2026-12-01", "Centro");
        assertEquals(1, ocupados.size());
        assertTrue(ocupados.contains("09:00"));

        // Conflito no mesmo bairro, data e horário deve ser recusado (-1L)
        Coleta conflito = new Coleta(
                "Rafael", "(47) 99999-0002", "Av. Brasil, 50",
                "Centro", "Madeira", "De 10 a 30 sacos",
                "2026-12-01", "09:00", "01/12/2026 às 09:00", Coleta.STATUS_RECEBIDA
        );
        assertEquals(-1L, dao.inserirSeDisponivel(conflito));

        // Mesmo horário e data em outro bairro deve ser aceito
        Coleta outroBairro = new Coleta(
                "Rafael", "(47) 99999-0002", "Rua das Palmeiras, 80",
                "Perequê", "Madeira", "De 10 a 30 sacos",
                "2026-12-01", "09:00", "01/12/2026 às 09:00", Coleta.STATUS_RECEBIDA
        );
        assertTrue(dao.inserirSeDisponivel(outroBairro) > 0);

        // Mesmo horário e bairro em outra data deve ser aceito
        Coleta outraData = new Coleta(
                "Rafael", "(47) 99999-0002", "Av. Brasil, 50",
                "Centro", "Madeira", "De 10 a 30 sacos",
                "2026-12-02", "09:00", "02/12/2026 às 09:00", Coleta.STATUS_RECEBIDA
        );
        assertTrue(dao.inserirSeDisponivel(outraData) > 0);

        // Cancelar o agendamento libera novamente o horário
        dao.updateStatus((int) id1, Coleta.STATUS_CANCELADA);
        List<String> ocupadosAposCancelamento = dao.getHorariosOcupadosSync("2026-12-01", "Centro");
        assertFalse(ocupadosAposCancelamento.contains("09:00"));
        assertTrue(dao.inserirSeDisponivel(conflito) > 0);
    }
}
