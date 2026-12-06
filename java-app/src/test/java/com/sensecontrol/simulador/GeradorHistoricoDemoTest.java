package com.sensecontrol.simulador;

import com.sensecontrol.modelo.Configuracao;
import com.sensecontrol.modelo.Leitura;
import com.sensecontrol.modelo.Sensor;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeradorHistoricoDemoTest {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 6);

    @Test
    void geraUmaLeituraPorHoraParaCadaSensorSemIncluirHoje() {
        List<Leitura> leituras = GeradorHistoricoDemo.gerar(HOJE, 6, 42L);

        assertEquals(6 * 24 * 2, leituras.size());
        for (Leitura leitura : leituras) {
            LocalDate dia = leitura.getTimestamp().atZone(FUSO).toLocalDate();
            assertTrue(dia.isBefore(HOJE) && !dia.isBefore(HOJE.minusDays(6)), "dia fora do periodo: " + dia);
        }
    }

    @Test
    void totaisDiariosFicamAbaixoDosLimitesPadrao() {
        // várias sementes, para não depender de uma sorte específica
        for (long semente = 0; semente < 50; semente++) {
            Map<String, Double> totais = new HashMap<>();
            for (Leitura leitura : GeradorHistoricoDemo.gerar(HOJE, 6, semente)) {
                String chave = leitura.getSensorId() + "@" + leitura.getTimestamp().atZone(FUSO).toLocalDate();
                totais.merge(chave, leitura.getValor(), Double::sum);
            }
            totais.forEach((chave, total) -> {
                double limite = chave.startsWith(Sensor.AGUA.getId() + "@")
                        ? Configuracao.PADRAO.limiteAguaLitrosDia()
                        : Configuracao.PADRAO.limiteEnergiaWhDia();
                assertTrue(total < limite, "total " + total + " passou do limite em " + chave);
            });
        }
    }
}
