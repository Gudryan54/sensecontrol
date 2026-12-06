package com.sensecontrol.simulador;

import com.sensecontrol.modelo.Configuracao;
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
        // 5 minutos de simulação (75 leituras a cada 4 s) no pior caso, sem anomalia,
        // não podem disparar alerta - senão ele aparece antes de o vazamento/sobrecarga ser ativado.
        int leiturasEmCincoMinutos = 5 * 60 / SimuladorSensores.INTERVALO_SEGUNDOS;
        double piorCasoAgua = leiturasEmCincoMinutos * SimuladorSensores.AGUA_LITROS_MAX;
        double piorCasoEnergia = leiturasEmCincoMinutos * SimuladorSensores.ENERGIA_WH_MAX;
        assertTrue(piorCasoAgua <= Configuracao.PADRAO.limiteAguaLitrosDia(),
                "agua atingiria o limite em menos de 5 minutos: " + piorCasoAgua);
        assertTrue(piorCasoEnergia <= Configuracao.PADRAO.limiteEnergiaWhDia(),
                "energia atingiria o limite em menos de 5 minutos: " + piorCasoEnergia);
    }

    @Test
    void anomaliasUltrapassamOLimiteEmPoucasLeituras() {
        // Na demonstração, o alerta precisa aparecer em menos de 30 s (7 leituras) após ativar o modo.
        assertTrue(7 * SimuladorSensores.AGUA_LITROS_ANOMALIA > Configuracao.PADRAO.limiteAguaLitrosDia());
        assertTrue(9 * SimuladorSensores.ENERGIA_WH_SOBRECARGA > Configuracao.PADRAO.limiteEnergiaWhDia());
    }

    @Test
    void modoSobrecargaGeraSempreOMesmoValorAltoDeEnergia() {
        SimuladorSensores simulador = new SimuladorSensores();
        simulador.alternarModoSobrecarga(true);

        assertTrue(simulador.isModoSobrecargaAtivo());
        for (int i = 0; i < 20; i++) {
            assertEquals(SimuladorSensores.ENERGIA_WH_SOBRECARGA, simulador.gerarValorEnergia());
        }
    }

    @Test
    void naoEstaRodandoAntesDeIniciar() {
        SimuladorSensores simulador = new SimuladorSensores();
        assertTrue(!simulador.estaRodando());
    }
}
