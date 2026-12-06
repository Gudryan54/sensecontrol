package com.sensecontrol.regras;

import com.sensecontrol.modelo.Configuracao;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CalculadoraCustoTest {

    @Test
    void aguaConverteLitrosParaMetrosCubicos() {
        // 1000 litros = 1 m³; a R$ 12,00/m³ custa R$ 12,00
        assertEquals(12.0, CalculadoraCusto.custoAgua(1000, 12.0), 1e-9);
        assertEquals(0.48, CalculadoraCusto.custoAgua(40, 12.0), 1e-9);
    }

    @Test
    void energiaConverteWhParaKwh() {
        // 500 Wh = 0,5 kWh; a R$ 0,90/kWh custa R$ 0,45
        assertEquals(0.45, CalculadoraCusto.custoEnergia(500, 0.90), 1e-9);
    }

    @Test
    void custoTotalSomaAguaEEnergia() {
        Configuracao configuracao = new Configuracao(40, 500, 10.0, 1.0);
        assertEquals(0.5 + 2.0, CalculadoraCusto.custoTotal(50, 2000, configuracao), 1e-9);
    }
}
