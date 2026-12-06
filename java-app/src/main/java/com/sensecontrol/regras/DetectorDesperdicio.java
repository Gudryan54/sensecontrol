package com.sensecontrol.regras;

import com.sensecontrol.modelo.Alerta;
import com.sensecontrol.modelo.Recomendacao;
import com.sensecontrol.modelo.Sensor;
import com.sensecontrol.recomendacao.GeradorRecomendacao;
import com.sensecontrol.repositorio.AlertaRepositorio;
import com.sensecontrol.repositorio.RecomendacaoRepositorio;

/**
 * Regra de detecção de desperdício (Etapa 5): consumo de água constante e
 * acima do limite esperado no dia, equivalente à regra "possível vazamento"
 * já descrita na documentação técnica original (seção 11) e reaproveitada
 * do simulador da stack anterior.
 *
 * Só água tem essa regra nesta entrega - energia não tem um padrão de
 * "vazamento" equivalente, e a documentação original já tratava isso como
 * o caso mais importante para o MVP.
 */
public final class DetectorDesperdicio {

    /** Limite diário de água, em litros, acima do qual o consumo é considerado suspeito. */
    public static final double LIMITE_AGUA_LITROS_POR_DIA = 40.0;

    private static final String TIPO_ALERTA_AGUA = Alerta.TIPO_CONSUMO_AGUA_ACIMA_DO_NORMAL;

    private final AlertaRepositorio alertaRepositorio;
    private final RecomendacaoRepositorio recomendacaoRepositorio;

    public DetectorDesperdicio() {
        this(new AlertaRepositorio(), new RecomendacaoRepositorio());
    }

    public DetectorDesperdicio(AlertaRepositorio alertaRepositorio, RecomendacaoRepositorio recomendacaoRepositorio) {
        this.alertaRepositorio = alertaRepositorio;
        this.recomendacaoRepositorio = recomendacaoRepositorio;
    }

    /** Lógica pura da regra, sem tocar no banco - o que o teste automatizado cobre isoladamente. */
    public static boolean indicaDesperdicio(double consumoDoDiaLitros) {
        return consumoDoDiaLitros > LIMITE_AGUA_LITROS_POR_DIA;
    }

    /**
     * Avalia o consumo de água do dia e, se indicar desperdício e ainda não
     * houver um alerta desse tipo criado hoje, gera o alerta e a
     * recomendação correspondente.
     */
    public void avaliarConsumoDeAgua(double consumoDoDiaLitros) {
        if (!indicaDesperdicio(consumoDoDiaLitros)) {
            return;
        }
        if (alertaRepositorio.existeAlertaHoje(Sensor.AGUA.getId(), TIPO_ALERTA_AGUA)) {
            return;
        }

        String descricao = "Consumo de água hoje (%.1f litros) está acima do limite esperado (%.0f litros) - possível vazamento."
                .formatted(consumoDoDiaLitros, LIMITE_AGUA_LITROS_POR_DIA);

        Alerta alerta = alertaRepositorio.inserir(
                Alerta.novo(Sensor.AGUA.getId(), TIPO_ALERTA_AGUA, descricao, Alerta.NIVEL_ALTO));

        Recomendacao recomendacao = GeradorRecomendacao.paraAlerta(alerta);
        recomendacaoRepositorio.inserir(recomendacao);
    }
}
