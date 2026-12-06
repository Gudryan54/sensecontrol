package com.sensecontrol.recomendacao;

import com.sensecontrol.modelo.Alerta;
import com.sensecontrol.modelo.Recomendacao;

/**
 * Gera uma recomendação textual a partir de um alerta (Etapa 6).
 *
 * Mapeamento simples e explícito por tipo de alerta - não há nenhuma
 * tentativa de "inteligência" aqui de propósito: é a mesma simplificação já
 * adotada na stack anterior (regras explicáveis, sem Machine Learning, que
 * fica fora do escopo do MVP conforme docs/ROADMAP.md).
 */
public final class GeradorRecomendacao {

    private GeradorRecomendacao() {
    }

    public static Recomendacao paraAlerta(Alerta alerta) {
        return switch (alerta.getTipo()) {
            case Alerta.TIPO_CONSUMO_AGUA_ACIMA_DO_NORMAL -> Recomendacao.nova(
                    alerta.getId(),
                    "Verifique possíveis vazamentos",
                    "O consumo de água de hoje está bem acima do normal e constante - "
                            + "padrão típico de vazamento. Verifique torneiras, descargas, registros e "
                            + "ligações visíveis antes de aguardar a conta do mês.");
            case Alerta.TIPO_CONSUMO_ENERGIA_ACIMA_DO_NORMAL -> Recomendacao.nova(
                    alerta.getId(),
                    "Verifique aparelhos ligados",
                    "O consumo de energia subiu muito acima do padrão. Procure aparelhos esquecidos "
                            + "ligados (ar-condicionado, chuveiro, ferro de passar), desligue o que não "
                            + "estiver em uso e evite usar vários aparelhos potentes ao mesmo tempo.");
            default -> Recomendacao.nova(
                    alerta.getId(),
                    "Acompanhe o consumo",
                    "Um padrão fora do esperado foi identificado. Acompanhe o histórico "
                            + "nos próximos dias para confirmar se é pontual ou recorrente.");
        };
    }
}
