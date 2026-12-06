package com.sensecontrol.recomendacao;

import com.sensecontrol.modelo.Alerta;
import com.sensecontrol.modelo.Recomendacao;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Garante que o alerta gerado pelo DetectorDesperdicio recebe a recomendação
 * específica de vazamento - e não a genérica. Esse teste teria pegado o bug
 * em que o detector gravava "consumo_agua_acima_do_normal" e o gerador
 * procurava "consumo_acima_do_normal" (strings diferentes).
 */
class GeradorRecomendacaoTest {

    @Test
    void alertaDeConsumoDeAguaGeraRecomendacaoDeVazamento() {
        Alerta alerta = Alerta.novo(1, Alerta.TIPO_CONSUMO_AGUA_ACIMA_DO_NORMAL, "teste", Alerta.NIVEL_ALTO);

        Recomendacao recomendacao = GeradorRecomendacao.paraAlerta(alerta);

        assertEquals("Verifique possíveis vazamentos", recomendacao.getTitulo());
    }

    @Test
    void alertaDeConsumoDeEnergiaGeraRecomendacaoDeAparelhos() {
        Alerta alerta = Alerta.novo(2, Alerta.TIPO_CONSUMO_ENERGIA_ACIMA_DO_NORMAL, "teste", Alerta.NIVEL_ALTO);

        assertEquals("Verifique aparelhos ligados", GeradorRecomendacao.paraAlerta(alerta).getTitulo());
    }

    @Test
    void tipoDesconhecidoGeraRecomendacaoGenerica() {
        Alerta alerta = Alerta.novo(1, "tipo_qualquer", "teste", Alerta.NIVEL_BAIXO);

        Recomendacao recomendacao = GeradorRecomendacao.paraAlerta(alerta);

        assertEquals("Acompanhe o consumo", recomendacao.getTitulo());
    }
}
