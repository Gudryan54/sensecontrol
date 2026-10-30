package com.sensecontrol.simulador;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testa só a geração dos valores simulados (gerarValorAgua/gerarValorEnergia),
 * sem iniciar nenhuma thread nem tocar o MongoDB - construir SimuladorSensores
 * não abre conexão nenhuma (ver ConexaoMongoDB, que só conecta na primeira
 * operação real de banco).
 */
class SimuladorSensoresTest {

    @Test
    void valorDeAguaFicaDentroDaFaixaNormalQuandoSemAnomalia() {
        SimuladorSensores simulador = new SimuladorSensores();

        for (int i = 0; i < 200; i++) {
            double valor = simulador.gerarValorAgua();
            assertTrue(valor >= 0.3 && valor <= 2.5, "valor fora da faixa normal: " + valor);
        }
    }

    @Test
    void modoAnomaliaGeraSempreOMesmoValorAltoDeAgua() {
        SimuladorSensores simulador = new SimuladorSensores();
        simulador.alternarModoAnomalia(true);

        assertTrue(simulador.isModoAnomaliaAtivo());
        for (int i = 0; i < 20; i++) {
            assertEquals(8.0, simulador.gerarValorAgua());
        }
    }

    @Test
    void valorDeEnergiaFicaDentroDaFaixaEsperada() {
        SimuladorSensores simulador = new SimuladorSensores();

        for (int i = 0; i < 200; i++) {
            double valor = simulador.gerarValorEnergia();
            assertTrue(valor >= 80.0 && valor <= 350.0, "valor fora da faixa esperada: " + valor);
        }
    }

    @Test
    void naoEstaRodandoAntesDeIniciar() {
        SimuladorSensores simulador = new SimuladorSensores();
        assertTrue(!simulador.estaRodando());
    }
}
