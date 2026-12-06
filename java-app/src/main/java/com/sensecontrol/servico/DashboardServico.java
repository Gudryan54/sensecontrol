package com.sensecontrol.servico;

import com.sensecontrol.modelo.Alerta;
import com.sensecontrol.modelo.ConsumoDiario;
import com.sensecontrol.modelo.Leitura;
import com.sensecontrol.modelo.Sensor;
import com.sensecontrol.repositorio.AlertaRepositorio;
import com.sensecontrol.repositorio.ConsumoDiarioRepositorio;
import com.sensecontrol.repositorio.LeituraRepositorio;
import com.sensecontrol.repositorio.RecomendacaoRepositorio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Monta os dados do Painel a partir dos repositórios. Fica fora da camada de
 * interface para que a tela só saiba desenhar - ela não conhece o MongoDB.
 *
 * São 6 consultas por atualização: 1 agregação de histórico (todos os
 * sensores e dias de uma vez), 2 buscas de últimas leituras, alertas
 * recentes, recomendações desses alertas ($in) e contagem de não lidos.
 */
public final class DashboardServico {

    private final LeituraRepositorio leituraRepositorio = new LeituraRepositorio();
    private final ConsumoDiarioRepositorio consumoDiarioRepositorio = new ConsumoDiarioRepositorio();
    private final AlertaRepositorio alertaRepositorio = new AlertaRepositorio();
    private final RecomendacaoRepositorio recomendacaoRepositorio = new RecomendacaoRepositorio();

    public DadosDashboard carregar(int diasHistorico, int pontosTempoReal, int quantidadeAlertas) {
        Map<Integer, List<ConsumoDiario>> historico = consumoDiarioRepositorio.historicoPorSensor(diasHistorico);

        List<Alerta> alertas = alertaRepositorio.listar(false, quantidadeAlertas);
        List<String> idsAlertas = new ArrayList<>();
        for (Alerta alerta : alertas) {
            idsAlertas.add(alerta.getId());
        }

        return new DadosDashboard(
                cronologico(leituraRepositorio.listarRecentes(Sensor.AGUA.getId(), pontosTempoReal)),
                cronologico(leituraRepositorio.listarRecentes(Sensor.ENERGIA.getId(), pontosTempoReal)),
                historico.get(Sensor.AGUA.getId()),
                historico.get(Sensor.ENERGIA.getId()),
                alertas,
                recomendacaoRepositorio.buscarPorAlertas(idsAlertas),
                alertaRepositorio.contarNaoLidos());
    }

    /** O banco devolve as mais recentes primeiro; o gráfico precisa da mais antiga primeiro. */
    private static List<Leitura> cronologico(List<Leitura> maisRecentesPrimeiro) {
        List<Leitura> copia = new ArrayList<>(maisRecentesPrimeiro);
        Collections.reverse(copia);
        return copia;
    }
}
