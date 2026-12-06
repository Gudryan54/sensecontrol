package com.sensecontrol.servico;

import com.sensecontrol.modelo.Alerta;
import com.sensecontrol.modelo.ConsumoDiario;
import com.sensecontrol.modelo.Leitura;
import com.sensecontrol.modelo.Recomendacao;

import java.util.List;
import java.util.Map;

/**
 * Tudo o que o Painel precisa para se desenhar, carregado de uma vez numa
 * thread de fundo (nunca na thread da interface).
 *
 * @param recentesAgua    últimas leituras de água, da mais antiga para a mais recente
 * @param recentesEnergia últimas leituras de energia, da mais antiga para a mais recente
 * @param historicoAgua   consumo diário de água; o último elemento é hoje
 * @param historicoEnergia consumo diário de energia; o último elemento é hoje
 * @param alertasRecentes alertas mais recentes primeiro
 * @param recomendacoes   recomendação de cada alerta, por alertaId
 */
public record DadosDashboard(
        List<Leitura> recentesAgua,
        List<Leitura> recentesEnergia,
        List<ConsumoDiario> historicoAgua,
        List<ConsumoDiario> historicoEnergia,
        List<Alerta> alertasRecentes,
        Map<String, Recomendacao> recomendacoes,
        long alertasNaoLidos) {

    public double aguaHoje() {
        return historicoAgua.isEmpty() ? 0.0 : historicoAgua.get(historicoAgua.size() - 1).total();
    }

    public double energiaHoje() {
        return historicoEnergia.isEmpty() ? 0.0 : historicoEnergia.get(historicoEnergia.size() - 1).total();
    }
}
