package com.sensecontrol.regras;

import com.sensecontrol.config.ConfiguracaoSistema;
import com.sensecontrol.modelo.Alerta;
import com.sensecontrol.modelo.Recomendacao;
import com.sensecontrol.modelo.Sensor;
import com.sensecontrol.recomendacao.GeradorRecomendacao;
import com.sensecontrol.repositorio.AlertaRepositorio;
import com.sensecontrol.repositorio.RecomendacaoRepositorio;

import java.util.Locale;

/**
 * Regra de detecção de desperdício (Etapa 5): se o consumo do dia de um
 * sensor passa do limite diário configurado, gera um alerta e a
 * recomendação correspondente (Etapa 6).
 *
 * Regra simples e explicável de propósito - sem Machine Learning, que fica
 * fora do escopo do MVP (ver docs/ROADMAP.md). Vale para água (possível
 * vazamento) e para energia (aparelho ligado sem necessidade). Os limites
 * vêm da tela de Configurações (salvos no MongoDB).
 */
public final class DetectorDesperdicio {

    private static final Locale PT_BR = Locale.of("pt", "BR");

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
    public static boolean indicaDesperdicio(double consumoDoDia, double limiteDiario) {
        return consumoDoDia > limiteDiario;
    }

    /** Texto do alerta, também sem banco (testável). */
    public static String descricaoPara(Sensor sensor, double consumoDoDia, double limiteDiario) {
        if (sensor == Sensor.AGUA) {
            return String.format(PT_BR,
                    "Consumo de água hoje (%.1f litros) está acima do limite diário de %.0f litros - possível vazamento.",
                    consumoDoDia, limiteDiario);
        }
        return String.format(PT_BR,
                "Consumo de energia hoje (%.0f Wh) está acima do limite diário de %.0f Wh - possível aparelho ligado sem necessidade.",
                consumoDoDia, limiteDiario);
    }

    /**
     * Avalia o consumo do dia de um sensor e, se indicar desperdício e ainda
     * não houver um alerta desse tipo criado hoje, gera o alerta e a
     * recomendação correspondente.
     */
    public void avaliar(Sensor sensor, double consumoDoDia) {
        double limite = ConfiguracaoSistema.atual().limitePara(sensor);
        if (!indicaDesperdicio(consumoDoDia, limite)) {
            return;
        }

        String tipo = Alerta.tipoPara(sensor);
        if (alertaRepositorio.existeAlertaHoje(sensor.getId(), tipo)) {
            return;
        }

        Alerta alerta = alertaRepositorio.inserir(Alerta.novo(
                sensor.getId(), tipo, descricaoPara(sensor, consumoDoDia, limite), Alerta.NIVEL_ALTO));

        Recomendacao recomendacao = GeradorRecomendacao.paraAlerta(alerta);
        recomendacaoRepositorio.inserir(recomendacao);
    }
}
