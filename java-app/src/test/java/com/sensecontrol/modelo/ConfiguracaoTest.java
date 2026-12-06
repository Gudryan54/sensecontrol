package com.sensecontrol.modelo;

import org.bson.Document;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConfiguracaoTest {

    @Test
    void converteParaDocumentoERecuperaOsMesmosValores() {
        Configuracao original = new Configuracao(55.0, 750.0, 9.5, 1.12);

        Configuracao recuperada = Configuracao.fromDocument(original.toDocument());

        assertEquals(original, recuperada);
    }

    @Test
    void camposAusentesUsamOValorPadrao() {
        Configuracao parcial = Configuracao.fromDocument(new Document("limiteAguaLitrosDia", 60));

        assertEquals(60.0, parcial.limiteAguaLitrosDia());
        assertEquals(Configuracao.PADRAO.limiteEnergiaWhDia(), parcial.limiteEnergiaWhDia());
        assertEquals(Configuracao.PADRAO.tarifaAguaReaisM3(), parcial.tarifaAguaReaisM3());
    }

    @Test
    void limiteParaDevolveOLimiteDeCadaSensor() {
        assertEquals(40.0, Configuracao.PADRAO.limitePara(Sensor.AGUA));
        assertEquals(500.0, Configuracao.PADRAO.limitePara(Sensor.ENERGIA));
    }
}
