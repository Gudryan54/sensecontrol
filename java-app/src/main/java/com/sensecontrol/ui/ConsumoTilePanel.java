package com.sensecontrol.ui;

import com.sensecontrol.modelo.Leitura;
import com.sensecontrol.modelo.Sensor;

import javax.swing.*;
import java.awt.*;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * Tile de consumo de um sensor (Etapa 3) - equivalente ao ConsumoTile.tsx
 * do dashboard React antigo: mostra o consumo acumulado do dia e a última
 * leitura recebida.
 */
public class ConsumoTilePanel extends JPanel {

    private static final ZoneId FUSO_HORARIO = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Sensor sensor;
    private final JLabel tituloLabel = new JLabel();
    private final JLabel consumoHojeLabel = new JLabel();
    private final JLabel ultimaLeituraLabel = new JLabel();

    public ConsumoTilePanel(Sensor sensor, Color corTema) {
        this.sensor = sensor;

        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(corTema, 2, true),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));

        String nomeExibicao = (sensor == Sensor.AGUA) ? "Água" : "Energia";
        tituloLabel.setText(nomeExibicao);
        tituloLabel.setFont(tituloLabel.getFont().deriveFont(Font.BOLD, 16f));
        tituloLabel.setForeground(corTema);

        consumoHojeLabel.setFont(consumoHojeLabel.getFont().deriveFont(Font.BOLD, 26f));
        ultimaLeituraLabel.setForeground(Color.GRAY);

        add(tituloLabel);
        add(Box.createVerticalStrut(6));
        add(consumoHojeLabel);
        add(Box.createVerticalStrut(4));
        add(ultimaLeituraLabel);

        exibirCarregando();
    }

    public void exibirCarregando() {
        consumoHojeLabel.setText("...");
        ultimaLeituraLabel.setText("Carregando...");
    }

    public void atualizar(double consumoHoje, Optional<Leitura> ultimaLeitura) {
        consumoHojeLabel.setText("%.2f %s hoje".formatted(consumoHoje, sensor.getUnidadeMedida()));

        if (ultimaLeitura.isPresent()) {
            Leitura leitura = ultimaLeitura.get();
            String hora = leitura.getTimestamp().atZone(FUSO_HORARIO).format(FORMATO_HORA);
            ultimaLeituraLabel.setText("Última leitura: %.2f %s às %s"
                    .formatted(leitura.getValor(), sensor.getUnidadeMedida(), hora));
        } else {
            ultimaLeituraLabel.setText("Ainda sem leituras - inicie o simulador");
        }
    }

    public void exibirErro(String mensagem) {
        consumoHojeLabel.setText("--");
        ultimaLeituraLabel.setText(mensagem);
    }
}
