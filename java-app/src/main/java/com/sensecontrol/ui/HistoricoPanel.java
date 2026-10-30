package com.sensecontrol.ui;

import com.sensecontrol.modelo.ConsumoDiario;

import javax.swing.*;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Gráfico de barras do histórico diário (Etapa 4) - equivalente ao
 * HistoricoChart.tsx (Recharts) do dashboard antigo, mas desenhado "na mão"
 * com Graphics2D. Decisão deliberada: evita adicionar uma biblioteca de
 * terceiros (ex. JFreeChart) só para 7 barras, reduzindo o risco de um
 * problema de dependência pouco antes de uma apresentação.
 */
public class HistoricoPanel extends JPanel {

    private static final DateTimeFormatter FORMATO_DIA = DateTimeFormatter.ofPattern("dd/MM");
    private static final int MARGEM = 28;
    private static final int ALTURA_AREA_ROTULO_INFERIOR = 20;

    private final Color corBarra;
    private List<ConsumoDiario> dados = List.of();
    private String unidade = "";

    public HistoricoPanel(Color corBarra) {
        this.corBarra = corBarra;
        setPreferredSize(new Dimension(360, 200));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
    }

    public void atualizar(List<ConsumoDiario> dados, String unidade) {
        this.dados = dados;
        this.unidade = unidade;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (dados.isEmpty()) {
            return;
        }

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int largura = getWidth();
        int altura = getHeight();
        int areaDesenhoAltura = altura - MARGEM - ALTURA_AREA_ROTULO_INFERIOR;

        double maiorValor = dados.stream().mapToDouble(ConsumoDiario::total).max().orElse(0.0);
        double escala = (maiorValor <= 0.0) ? 1.0 : maiorValor;

        int numeroBarras = dados.size();
        int larguraTotalBarras = largura - (2 * MARGEM);
        int larguraBarra = Math.max(10, (larguraTotalBarras / numeroBarras) - 10);
        int espacamento = larguraTotalBarras / numeroBarras;

        g2.setFont(g2.getFont().deriveFont(11f));

        if (!unidade.isBlank()) {
            g2.setColor(Color.GRAY);
            g2.drawString(unidade, 4, 12);
        }

        for (int i = 0; i < numeroBarras; i++) {
            ConsumoDiario dia = dados.get(i);
            int alturaBarra = (int) Math.round((dia.total() / escala) * areaDesenhoAltura);
            if (dia.total() > 0 && alturaBarra < 2) {
                alturaBarra = 2;
            }

            int x = MARGEM + (i * espacamento);
            int y = MARGEM + (areaDesenhoAltura - alturaBarra);

            g2.setColor(corBarra);
            g2.fillRoundRect(x, y, larguraBarra, alturaBarra, 4, 4);

            g2.setColor(Color.DARK_GRAY);
            String valorTexto = "%.1f".formatted(dia.total());
            int larguraTexto = g2.getFontMetrics().stringWidth(valorTexto);
            g2.drawString(valorTexto, x + (larguraBarra / 2) - (larguraTexto / 2), Math.max(y - 4, 12));

            String rotuloDia = dia.data().format(FORMATO_DIA);
            int larguraRotulo = g2.getFontMetrics().stringWidth(rotuloDia);
            g2.drawString(rotuloDia, x + (larguraBarra / 2) - (larguraRotulo / 2), altura - 6);
        }

        g2.setColor(Color.LIGHT_GRAY);
        g2.drawLine(MARGEM, MARGEM + areaDesenhoAltura, largura - MARGEM, MARGEM + areaDesenhoAltura);

        g2.dispose();
    }
}
