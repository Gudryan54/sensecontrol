package com.sensecontrol.regras;

import com.sensecontrol.modelo.Configuracao;

/**
 * Estimativa de custo em reais a partir do consumo e das tarifas configuradas.
 *
 * É uma estimativa simples (tarifa única por unidade): contas reais têm
 * faixas de consumo, taxas fixas e impostos, que ficam fora do MVP.
 */
public final class CalculadoraCusto {

    private CalculadoraCusto() {
    }

    /** Água: tarifa em R$/m³, e 1 m³ = 1000 litros. */
    public static double custoAgua(double litros, double tarifaReaisPorM3) {
        return (litros / 1000.0) * tarifaReaisPorM3;
    }

    /** Energia: tarifa em R$/kWh, e 1 kWh = 1000 Wh. */
    public static double custoEnergia(double wattsHora, double tarifaReaisPorKwh) {
        return (wattsHora / 1000.0) * tarifaReaisPorKwh;
    }

    public static double custoTotal(double litros, double wattsHora, Configuracao configuracao) {
        return custoAgua(litros, configuracao.tarifaAguaReaisM3())
                + custoEnergia(wattsHora, configuracao.tarifaEnergiaReaisKwh());
    }
}
