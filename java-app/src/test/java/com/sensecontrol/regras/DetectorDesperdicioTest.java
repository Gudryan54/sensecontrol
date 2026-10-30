package com.sensecontrol.regras;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testa só a lógica pura da regra (indicaDesperdicio), sem precisar de
 * MongoDB - a parte que grava alerta/recomendação (avaliarConsumoDeAgua)
 * depende do banco e não é cobrida aqui (ver nota em java-app/README.md
 * sobre testes de integração ficarem para uma etapa futura).
 */
class DetectorDesperdicioTest {

    @Test
    void consumoDentroDoLimiteNaoIndicaDesperdicio() {
        assertFalse(DetectorDesperdicio.indicaDesperdicio(10.0));
        assertFalse(DetectorDesperdicio.indicaDesperdicio(DetectorDesperdicio.LIMITE_AGUA_LITROS_POR_DIA));
    }

    @Test
    void consumoAcimaDoLimiteIndicaDesperdicio() {
        assertTrue(DetectorDesperdicio.indicaDesperdicio(DetectorDesperdicio.LIMITE_AGUA_LITROS_POR_DIA + 0.1));
        assertTrue(DetectorDesperdicio.indicaDesperdicio(100.0));
    }
}
