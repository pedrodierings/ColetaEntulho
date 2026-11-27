package com.example.coletaentulho;

import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertTrue;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Testes de interface com Espresso (Quadro 11 — T07, T08 e T09).
 */
@RunWith(AndroidJUnit4.class)
public class AgendamentoEspressoTest {

    @Test
    public void t07_fluxoCompletoPreencherEscolherDataHorarioESalvar() throws InterruptedException {
        try (ActivityScenario<SolicitarColetaActivity> scenario =
                     ActivityScenario.launch(SolicitarColetaActivity.class)) {

            // Passo 1: Preencher endereço, bairro, nome e telefone
            onView(withId(R.id.etEndereco)).perform(scrollTo(), replaceText("Rua das Flores, 123"), closeSoftKeyboard());

            onView(withId(R.id.spBairro)).perform(scrollTo(), click());
            onData(allOf(is(instanceOf(String.class)), is("Centro"))).perform(click());

            onView(withId(R.id.etNome)).perform(scrollTo(), replaceText("Dona Marlene"), closeSoftKeyboard());
            onView(withId(R.id.etTelefone)).perform(scrollTo(), replaceText("(47) 99999-9999"), closeSoftKeyboard());
            onView(withId(R.id.btnPasso1Continuar)).perform(click());

            // Aguarda carregamento assíncrono das vagas livres no Room
            Thread.sleep(600);

            // Passo 2: Verifica exibição do bairro e confirma agendamento no turno disponível
            onView(withId(R.id.tvBairroSelecionadoInfo)).check(matches(withText(containsString("Centro"))));
            onView(withId(R.id.btnPasso2Confirmar)).perform(click());

            Thread.sleep(600);

            // Passo 3: Confirmação com protocolo
            onView(withId(R.id.tvFinalProtocolo)).check(matches(isDisplayed()));
            onView(withId(R.id.tvFinalProtocolo)).check(matches(withText(containsString("#CE-"))));
        }
    }

    @Test
    public void t08_avisoQuandoCamposObrigatoriosNaoSaoPreenchidos() {
        try (ActivityScenario<SolicitarColetaActivity> scenario =
                     ActivityScenario.launch(SolicitarColetaActivity.class)) {

            // Preenche apenas o nome, deixando endereço e bairro sem preenchimento
            onView(withId(R.id.etNome)).perform(scrollTo(), replaceText("Dona Marlene"), closeSoftKeyboard());
            onView(withId(R.id.btnPasso1Continuar)).perform(click());

            // Deve permanecer no Passo 1 (botão continuar do passo 1 ainda visível)
            onView(withId(R.id.btnPasso1Continuar)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void t09_calendarioBloqueiaDatasPassadas() {
        try (ActivityScenario<SolicitarColetaActivity> scenario =
                     ActivityScenario.launch(SolicitarColetaActivity.class)) {

            scenario.onActivity(activity ->
                    assertTrue(activity.isDataPassadaBloqueadaNoCalendario()));
        }
    }
}
