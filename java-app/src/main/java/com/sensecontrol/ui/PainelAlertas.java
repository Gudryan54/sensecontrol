package com.sensecontrol.ui;

import com.sensecontrol.modelo.Alerta;
import com.sensecontrol.modelo.Recomendacao;

import javax.swing.*;
import java.awt.*;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Lista os alertas recentes (Etapa 5) junto com a recomendação gerada para
 * cada um (Etapa 6) - equivalente a uma central de alertas simplificada,
 * dentro da própria janela principal (nesta versão não há tela separada).
 */
public class PainelAlertas extends JPanel {

    private static final ZoneId FUSO_HORARIO = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter FORMATO_DATA_HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private final JTextArea areaTexto = new JTextArea();

    public PainelAlertas() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(10, 10, 10, 0),
                BorderFactory.createTitledBorder("Alertas e recomendações")));
        setPreferredSize(new Dimension(280, 0));

        areaTexto.setEditable(false);
        areaTexto.setLineWrap(true);
        areaTexto.setWrapStyleWord(true);
        areaTexto.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        areaTexto.setFont(areaTexto.getFont().deriveFont(13f));
        areaTexto.setText("Nenhum alerta até agora.");

        JScrollPane scroll = new JScrollPane(areaTexto);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(scroll, BorderLayout.CENTER);
    }

    public void atualizar(List<Alerta> alertas, List<Recomendacao> recomendacoes) {
        if (alertas.isEmpty()) {
            areaTexto.setText("Nenhum alerta até agora. Ative \"simular vazamento\" para ver um alerta de desperdício de água aparecer aqui.");
            return;
        }

        Map<String, Recomendacao> recomendacaoPorAlerta = new java.util.HashMap<>();
        for (Recomendacao recomendacao : recomendacoes) {
            if (recomendacao.getAlertaId() != null) {
                recomendacaoPorAlerta.put(recomendacao.getAlertaId(), recomendacao);
            }
        }

        StringBuilder texto = new StringBuilder();
        for (Alerta alerta : alertas) {
            String quando = alerta.getCriadoEm().atZone(FUSO_HORARIO).format(FORMATO_DATA_HORA);
            texto.append("⚠ [").append(quando).append("] ").append(alerta.getDescricao()).append('\n');

            Recomendacao recomendacao = recomendacaoPorAlerta.get(alerta.getId());
            if (recomendacao != null) {
                texto.append("   → ").append(recomendacao.getTitulo())
                        .append(": ").append(recomendacao.getDescricao()).append('\n');
            }
            texto.append('\n');
        }

        areaTexto.setText(texto.toString());
        areaTexto.setCaretPosition(0);
    }
}
