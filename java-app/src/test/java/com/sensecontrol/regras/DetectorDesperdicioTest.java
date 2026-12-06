package com.sensecontrol.regras;

import com.sensecontrol.modelo.Configuracao;
import com.sensecontrol.modelo.Sensor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testa só a lógica pura da regra (indicaDesperdicio e o texto do alerta),
 * sem precisar de MongoDB - a parte que grava alerta/recomendação
 * (avaliar) depende do banco e não é cobrida aqui.
 */
class DetectorDesperdicioTest {

    private static final double LIMITE_AGUA = Configuracao.PADRAO.limiteAguaLitrosDia();

    @Test
    void consumoDentroDoLimiteNaoIndicaDesperdicio() {
        assertFalse(DetectorDesperdicio.indicaDesperdicio(10.0, LIMITE_AGUA));
        assertFalse(DetectorDesperdicio.indicaDesperdicio(LIMITE_AGUA, LIMITE_AGUA));
    }

    @Test
    void consumoAcimaDoLimiteIndicaDesperdicio() {
        assertTrue(DetectorDesperdicio.indicaDesperdicio(LIMITE_AGUA + 0.1, LIMITE_AGUA));
        assertTrue(DetectorDesperdicio.indicaDesperdicio(100.0, LIMITE_AGUA));
    }

    @Test
    void descricaoUsaFormatoBrasileiroEMencionaACausaProvavel() {
        String agua = DetectorDesperdicio.descricaoPara(Sensor.AGUA, 52.25, 40);
        assertTrue(agua.contains("52,3 litros") && agua.contains("vazamento"), agua);

        String energia = DetectorDesperdicio.descricaoPara(Sensor.ENERGIA, 612, 500);
        assertTrue(energia.contains("612 Wh") && energia.contains("500 Wh"), energia);
    }
}
