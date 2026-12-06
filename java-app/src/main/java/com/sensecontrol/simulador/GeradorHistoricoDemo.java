package com.sensecontrol.simulador;

import com.sensecontrol.modelo.Leitura;
import com.sensecontrol.modelo.Sensor;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Gera leituras de dias anteriores para a demonstração - assim o gráfico de
 * "últimos 7 dias" não aparece vazio numa base recém-criada.
 *
 * Uma leitura por hora para cada sensor, distribuída por um perfil de uso
 * residencial (pouco consumo de madrugada, picos de manhã e à noite). Os
 * totais diários ficam sempre abaixo dos limites padrão - o alerta continua
 * sendo algo que só acontece quando o vazamento/sobrecarga é simulado.
 *
 * Função pura (não grava nada): quem grava é a tela de Configurações, via
 * LeituraRepositorio.inserirVarias - o que deixa esta classe testável sem banco.
 */
public final class GeradorHistoricoDemo {

    static final double AGUA_DIA_MIN = 18.0;
    static final double AGUA_DIA_MAX = 34.0;
    static final double ENERGIA_DIA_MIN = 220.0;
    static final double ENERGIA_DIA_MAX = 420.0;
    /** Variação aleatória aplicada a cada hora (de -15% a +15%). */
    static final double VARIACAO_HORA = 0.15;

    private static final ZoneId FUSO_HORARIO = ZoneId.of("America/Sao_Paulo");

    /** Peso relativo de cada hora do dia (0h a 23h) num perfil residencial. */
    private static final double[] PERFIL_AGUA = {
            1, 0.5, 0.3, 0.3, 0.4, 1, 4, 6, 5, 3, 2, 2,
            3, 2, 1.5, 1.5, 2, 3, 5, 6, 5, 3, 2, 1.5};

    private GeradorHistoricoDemo() {
    }

    /**
     * @param hoje  dia atual (não é incluído - só os {@code dias} anteriores)
     * @param dias  quantos dias para trás gerar
     * @param semente semente do gerador aleatório (fixa nos testes)
     */
    public static List<Leitura> gerar(LocalDate hoje, int dias, long semente) {
        Random random = new Random(semente);
        double somaPerfil = 0;
        for (double peso : PERFIL_AGUA) {
            somaPerfil += peso;
        }

        List<Leitura> leituras = new ArrayList<>(dias * 24 * 2);
        for (int d = dias; d >= 1; d--) {
            LocalDate dia = hoje.minusDays(d);
            double totalAgua = AGUA_DIA_MIN + random.nextDouble() * (AGUA_DIA_MAX - AGUA_DIA_MIN);
            double totalEnergia = ENERGIA_DIA_MIN + random.nextDouble() * (ENERGIA_DIA_MAX - ENERGIA_DIA_MIN);

            for (int hora = 0; hora < 24; hora++) {
                Instant momento = dia.atTime(hora, 30).atZone(FUSO_HORARIO).toInstant();
                double pesoAgua = PERFIL_AGUA[hora] / somaPerfil;
                // Energia tem um consumo de base (geladeira, standby) e acompanha metade do perfil de uso.
                double pesoEnergia = 0.5 / 24.0 + 0.5 * pesoAgua;

                leituras.add(Leitura.nova(Sensor.AGUA.getId(), Sensor.AGUA.getTipo(),
                        totalAgua * pesoAgua * variacao(random), Sensor.AGUA.getUnidadeMedida(), momento));
                leituras.add(Leitura.nova(Sensor.ENERGIA.getId(), Sensor.ENERGIA.getTipo(),
                        totalEnergia * pesoEnergia * variacao(random), Sensor.ENERGIA.getUnidadeMedida(), momento));
            }
        }
        return leituras;
    }

    private static double variacao(Random random) {
        return 1.0 - VARIACAO_HORA + random.nextDouble() * (2 * VARIACAO_HORA);
    }
}
