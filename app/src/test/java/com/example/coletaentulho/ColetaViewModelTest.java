package com.example.coletaentulho;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.coletaentulho.data.Coleta;
import com.example.coletaentulho.repository.ColetaRepository;
import com.example.coletaentulho.viewmodel.ColetaViewModel;
import com.example.coletaentulho.viewmodel.ResultadoAgendamento;

import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Testes unitários das regras de negócio do ViewModel (Quadro 11 — T01 a T05 e T09).
 */
public class ColetaViewModelTest {

    private ColetaRepository repositoryMock;
    private ColetaViewModel viewModel;

    private static final String HOJE = "2026-11-26";
    private static final String AMANHA = "2026-11-27";
    private static final String ONTEM = "2026-11-25";

    @Before
    public void setUp() {
        repositoryMock = mock(ColetaRepository.class);
        viewModel = new ColetaViewModel(repositoryMock);
    }

    @Test
    public void t01_horariosLivresDeUmaDataSemAgendamentos() {
        when(repositoryMock.getHorariosOcupadosSync(AMANHA, "Centro"))
                .thenReturn(Collections.emptyList());

        List<String> livres = viewModel.calcularHorariosLivres(AMANHA, "Centro");

        assertEquals(10, livres.size());
        assertEquals("08:00", livres.get(0));
        assertEquals("17:00", livres.get(9));
    }

    @Test
    public void t02_horarioOcupadoNaoEExibidoNoMesmoBairroEData() {
        when(repositoryMock.getHorariosOcupadosSync(AMANHA, "Centro"))
                .thenReturn(Arrays.asList("09:00", "14:00"));
        when(repositoryMock.getHorariosOcupadosSync(AMANHA, "Fazenda"))
                .thenReturn(Collections.emptyList());

        List<String> livresCentro = viewModel.calcularHorariosLivres(AMANHA, "Centro");
        List<String> livresFazenda = viewModel.calcularHorariosLivres(AMANHA, "Fazenda");

        assertEquals(8, livresCentro.size());
        assertFalse(livresCentro.contains("09:00"));
        assertFalse(livresCentro.contains("14:00"));
        assertTrue(livresCentro.contains("08:00"));

        // Mesmo horário continua disponível em outro bairro
        assertEquals(10, livresFazenda.size());
        assertTrue(livresFazenda.contains("09:00"));
    }

    @Test
    public void t03_agendamentoEmConflitoERecusado() {
        when(repositoryMock.inserirSeDisponivelSync(any(Coleta.class))).thenReturn(-1L);

        ResultadoAgendamento resultado = viewModel.validarESalvarSync(
                "Dona Marlene",
                "Rua das Flores, 123",
                "Centro",
                "(47) 99999-9999",
                "Alvenaria / Concreto / Tijolos",
                "Até 10 sacos de entulho",
                AMANHA,
                "09:00",
                HOJE
        );

        assertFalse(resultado.isSucesso());
        assertTrue(resultado.isConflito());
        assertEquals(ResultadoAgendamento.Tipo.ERRO_CONFLITO, resultado.getTipo());
    }

    @Test
    public void t04_camposObrigatoriosVaziosSaoRecusados() {
        // Nome vazio
        ResultadoAgendamento r1 = viewModel.validarESalvarSync(
                "", "Rua A, 10", "Centro", "47999999999", "Alvenaria", "10 sacos", AMANHA, "08:00", HOJE
        );
        assertEquals(ResultadoAgendamento.Tipo.ERRO_VALIDACAO, r1.getTipo());

        // Endereço vazio
        ResultadoAgendamento r2 = viewModel.validarESalvarSync(
                "Rafael", "   ", "Centro", "47999999999", "Alvenaria", "10 sacos", AMANHA, "08:00", HOJE
        );
        assertEquals(ResultadoAgendamento.Tipo.ERRO_VALIDACAO, r2.getTipo());

        // Bairro não selecionado (item padrão do Spinner)
        ResultadoAgendamento r3 = viewModel.validarESalvarSync(
                "Rafael", "Rua A, 10", ColetaViewModel.BAIRRO_SELECIONE, "47999999999", "Alvenaria", "10 sacos", AMANHA, "08:00", HOJE
        );
        assertEquals(ResultadoAgendamento.Tipo.ERRO_VALIDACAO, r3.getTipo());

        // Telefone vazio
        ResultadoAgendamento r4 = viewModel.validarESalvarSync(
                "Rafael", "Rua A, 10", "Centro", "", "Alvenaria", "10 sacos", AMANHA, "08:00", HOJE
        );
        assertEquals(ResultadoAgendamento.Tipo.ERRO_VALIDACAO, r4.getTipo());

        verify(repositoryMock, never()).inserirSeDisponivelSync(any(Coleta.class));
    }

    @Test
    public void t05_identificacaoCorretaDoBairroIndependenteDoFormatoDoEndereco() {
        when(repositoryMock.inserirSeDisponivelSync(any(Coleta.class))).thenReturn(1L);

        // Cenário PC08 (endereço com vírgula e número) e PC09 (sem vírgula), resolvidos pela US05
        ResultadoAgendamento rComVirgula = viewModel.validarESalvarSync(
                "Dona Marlene",
                "Rua das Flores, 123",
                "Centro",
                "(47) 99999-1111",
                "Alvenaria / Concreto / Tijolos",
                "Até 10 sacos de entulho",
                AMANHA,
                "10:00",
                HOJE
        );

        ResultadoAgendamento rSemVirgula = viewModel.validarESalvarSync(
                "Rafael Pedreiro",
                "Rua das Flores 123 Centro",
                "Centro",
                "(47) 99999-2222",
                "Madeira / Móveis antigos",
                "De 10 a 30 sacos",
                AMANHA,
                "11:00",
                HOJE
        );

        assertTrue(rComVirgula.isSucesso());
        assertTrue(rSemVirgula.isSucesso());
        assertNotNull(rComVirgula.getColeta());
        assertNotNull(rSemVirgula.getColeta());
        assertEquals("Centro", rComVirgula.getColeta().getBairro());
        assertEquals("Centro", rSemVirgula.getColeta().getBairro());

        ArgumentCaptor<Coleta> captor = ArgumentCaptor.forClass(Coleta.class);
        verify(repositoryMock, org.mockito.Mockito.times(2)).inserirSeDisponivelSync(captor.capture());
        assertEquals("Centro", captor.getAllValues().get(0).getBairro());
        assertEquals("Centro", captor.getAllValues().get(1).getBairro());
    }

    @Test
    public void t09_datasPassadasNaoPodemSerSelecionadas() {
        assertTrue(ColetaViewModel.isDataPassada(ONTEM, HOJE));
        assertFalse(ColetaViewModel.isDataPassada(HOJE, HOJE));
        assertFalse(ColetaViewModel.isDataPassada(AMANHA, HOJE));

        ResultadoAgendamento resultado = viewModel.validarESalvarSync(
                "Dona Marlene",
                "Rua das Flores, 123",
                "Centro",
                "(47) 99999-9999",
                "Alvenaria / Concreto / Tijolos",
                "Até 10 sacos de entulho",
                ONTEM,
                "09:00",
                HOJE
        );

        assertFalse(resultado.isSucesso());
        assertEquals(ResultadoAgendamento.Tipo.ERRO_DATA_PASSADA, resultado.getTipo());
        verify(repositoryMock, never()).inserirSeDisponivelSync(any(Coleta.class));
    }

    @Test
    public void t10_tratamentoELimiteDeCaracteresNosInputs() {
        when(repositoryMock.inserirSeDisponivelSync(any(Coleta.class))).thenReturn(10L);

        // Nome excedendo 60 caracteres deve ser recusado
        StringBuilder nomeLongo = new StringBuilder();
        for (int i = 0; i < 65; i++) {
            nomeLongo.append("a");
        }
        ResultadoAgendamento rNomeLongo = viewModel.validarESalvarSync(
                nomeLongo.toString(), "Rua das Flores, 123", "Centro", "(47) 99999-9999",
                "Alvenaria", "10 sacos", AMANHA, "08:00", HOJE
        );
        assertEquals(ResultadoAgendamento.Tipo.ERRO_VALIDACAO, rNomeLongo.getTipo());

        // Endereço excedendo 100 caracteres deve ser recusado
        StringBuilder endLongo = new StringBuilder();
        for (int i = 0; i < 110; i++) {
            endLongo.append("b");
        }
        ResultadoAgendamento rEndLongo = viewModel.validarESalvarSync(
                "Dona Marlene", endLongo.toString(), "Centro", "(47) 99999-9999",
                "Alvenaria", "10 sacos", AMANHA, "08:00", HOJE
        );
        assertEquals(ResultadoAgendamento.Tipo.ERRO_VALIDACAO, rEndLongo.getTipo());

        // Telefone incompleto (< 10 dígitos) deve ser recusado
        ResultadoAgendamento rTelCurto = viewModel.validarESalvarSync(
                "Dona Marlene", "Rua das Flores, 123", "Centro", "47999",
                "Alvenaria", "10 sacos", AMANHA, "08:00", HOJE
        );
        assertEquals(ResultadoAgendamento.Tipo.ERRO_VALIDACAO, rTelCurto.getTipo());

        // Sanitização de espaços múltiplos e máscara automática de telefone
        ResultadoAgendamento rSanitizado = viewModel.validarESalvarSync(
                "  Dona   Marlene\nSilva  ",
                "  Rua   das   Flores,   123  ",
                "Centro",
                "47999998888",
                "Alvenaria",
                "10 sacos",
                AMANHA,
                "08:00",
                HOJE
        );
        assertTrue(rSanitizado.isSucesso());
        assertNotNull(rSanitizado.getColeta());
        assertEquals("Dona Marlene Silva", rSanitizado.getColeta().getNome());
        assertEquals("Rua das Flores, 123", rSanitizado.getColeta().getEndereco());
        assertEquals("(47) 99999-8888", rSanitizado.getColeta().getTelefone());
    }
}
