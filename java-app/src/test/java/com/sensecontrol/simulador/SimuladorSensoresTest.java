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
            assertTrue(valor >= SimuladorSensores.AGUA_LITROS_MIN && valor <= SimuladorSensores.AGUA_LITROS_MAX,
                    "valor fora da faixa normal: " + valor);
        }
    }

    @Test
    void modoAnomaliaGeraSempreOMesmoValorAltoDeAgua() {
        SimuladorSensores simulador = new SimuladorSensores();
        simulador.alternarModoAnomalia(true);

        assertTrue(simulador.isModoAnomaliaAtivo());
        for (int i = 0; i < 20; i++) {
            assertEquals(SimuladorSensores.AGUA_LITROS_ANOMALIA, simulador.gerarValorAgua());
        }
    }

    @Test
    void valorDeEnergiaFicaDentroDaFaixaEsperada() {
        SimuladorSensores simulador = new SimuladorSensores();

        for (int i = 0; i < 200; i++) {
            double valor = simulador.gerarValorEnergia();
            assertTrue(valor >= SimuladorSensores.ENERGIA_WH_MIN && valor <= SimuladorSensores.ENERGIA_WH_MAX,
                    "valor fora da faixa esperada: " + valor);
        }
    }

    @Test
    void consumoNormalNaoPassaDoLimiteEmCincoMinutos() {
        // 5 minutos de simulação (75 leituras a cada 4 s) no pior caso, sem vazamento,
        // não podem disparar o alerta - senão ele aparece antes de o vazamento ser ativado.
        double piorCasoCincoMinutos = 75 * SimuladorSensores.AGUA_LITROS_MAX;
        assertTrue(piorCasoCincoMinutos <= com.sensecontrol.regras.DetectorDesperdicio.LIMITE_AGUA_LITROS_POR_DIA,
                "consumo normal atingiria o limite em menos de 5 minutos: " + piorCasoCincoMinutos);
    }

    @Test
    void naoEstaRodandoAntesDeIniciar() {
        SimuladorSensores simulador = new SimuladorSensores();
        assertTrue(!simulador.estaRodando());
    }
}
