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
 *
 * Visual em formato de "card": fundo arredondado com leve tingimento da cor
 * do sensor, desenhado à mão (paintComponent) em vez de um JPanel com borda
 * grossa - o FlatLaf (ver Main.aplicarTemaVisual) já deixa os componentes
 * padrão (botão, checkbox, campo de texto) modernos, mas um card customizado
 * como este precisa ser desenhado manualmente mesmo com FlatLaf.
 */
public class ConsumoTilePanel extends JPanel {

    private static final ZoneId FUSO_HORARIO = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int RAIO_CANTO = 18;
    private static final Color COR_ALERTA = new Color(0xB3261E);

    private final Sensor sensor;
    private final Color corTema;
    private final JLabel tituloLabel = new JLabel();
    private final JLabel consumoHojeLabel = new JLabel();
    private final JLabel ultimaLeituraLabel = new JLabel();
    private final JLabel limiteLabel = new JLabel();
    private final Color corTextoPadrao;
    /** Limite diário exibido no card (0 = sem limite, ex.: energia nesta entrega). */
    private double limiteDiario = 0.0;

    public ConsumoTilePanel(Sensor sensor, Color corTema) {
        this.sensor = sensor;
        this.corTema = corTema;

        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        String icone = (sensor == Sensor.AGUA) ? "💧" : "⚡"; // 💧 / ⚡
        String nomeExibicao = (sensor == Sensor.AGUA) ? "Água" : "Energia";
        tituloLabel.setText(icone + "  " + nomeExibicao);
        tituloLabel.setFont(tituloLabel.getFont().deriveFont(Font.BOLD, 16f));
        tituloLabel.setForeground(corTema);
        tituloLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        consumoHojeLabel.setFont(consumoHojeLabel.getFont().deriveFont(Font.BOLD, 28f));
        corTextoPadrao = consumoHojeLabel.getForeground();

        limiteLabel.setFont(limiteLabel.getFont().deriveFont(13f));
        limiteLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        limiteLabel.setVisible(false);
        consumoHojeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        ultimaLeituraLabel.setForeground(Color.GRAY);
        ultimaLeituraLabel.setFont(ultimaLeituraLabel.getFont().deriveFont(13f));
        ultimaLeituraLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        add(tituloLabel);
        add(Box.createVerticalStrut(10));
        add(consumoHojeLabel);
        add(Box.createVerticalStrut(6));
        add(ultimaLeituraLabel);
        add(Box.createVerticalStrut(6));
        add(limiteLabel);

        exibirCarregando();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Fundo levemente tingido com a cor do tema (alpha baixo) - funciona em cima de
        // qualquer cor de fundo do container, então não precisa ser recalculado se o tema mudar.
        g2.setColor(new Color(corTema.getRed(), corTema.getGreen(), corTema.getBlue(), 26));
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RAIO_CANTO, RAIO_CANTO);

        g2.setColor(new Color(corTema.getRed(), corTema.getGreen(), corTema.getBlue(), 110));
        g2.setStroke(new BasicStroke(1.4f));
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, RAIO_CANTO, RAIO_CANTO);

        g2.dispose();
        super.paintComponent(g);
    }

    /** Mostra no card o limite diário e destaca em vermelho quando o consumo passa dele. */
    public void definirLimiteDiario(double limite) {
        this.limiteDiario = limite;
        limiteLabel.setVisible(limite > 0);
    }

    public void exibirCarregando() {
        consumoHojeLabel.setText("...");
        ultimaLeituraLabel.setText("Carregando...");
    }

    public void atualizar(double consumoHoje, Optional<Leitura> ultimaLeitura) {
        consumoHojeLabel.setText("%.2f %s hoje".formatted(consumoHoje, sensor.getUnidadeMedida()));

        if (limiteDiario > 0) {
            boolean acimaDoLimite = consumoHoje > limiteDiario;
            consumoHojeLabel.setForeground(acimaDoLimite ? COR_ALERTA : corTextoPadrao);
            limiteLabel.setForeground(acimaDoLimite ? COR_ALERTA : Color.GRAY);
            limiteLabel.setText(acimaDoLimite
                    ? "⚠ Acima do limite diário (%.0f %s)".formatted(limiteDiario, sensor.getUnidadeMedida())
                    : "Limite diário: %.0f %s".formatted(limiteDiario, sensor.getUnidadeMedida()));
        }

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
