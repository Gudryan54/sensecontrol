package com.sensecontrol.modelo;

import org.bson.Document;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Testa a conversao Leitura <-> Document sem depender de um MongoDB real -
 * isso roda em qualquer maquina com "mvn test", mesmo sem Atlas configurado,
 * e cobre a parte do codigo que mais importa acertar: o formato gravado no
 * banco e exatamente o que e lido de volta.
 */
class LeituraTest {

    @Test
    void converteParaDocumentoERecuperaOsMesmosValores() {
        Instant agora = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        Leitura original = Leitura.nova(7, Leitura.TIPO_AGUA, 12.345, "litros", agora);

        Document documento = original.toDocument();
        Leitura recuperada = Leitura.fromDocument(documento);

        assertEquals(original, recuperada);
        assertNull(original.getId(), "leitura nova nao deveria ter id antes de ser inserida");
    }

    @Test
    void leituraDeEnergiaMantemUnidadeEValorCorretos() {
        Instant agora = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        Leitura original = Leitura.nova(3, Leitura.TIPO_ENERGIA, 450.0, "Wh", agora);

        Leitura recuperada = Leitura.fromDocument(original.toDocument());

        assertEquals(Leitura.TIPO_ENERGIA, recuperada.getTipo());
        assertEquals("Wh", recuperada.getUnidadeMedida());
        assertEquals(450.0, recuperada.getValor());
    }
}
