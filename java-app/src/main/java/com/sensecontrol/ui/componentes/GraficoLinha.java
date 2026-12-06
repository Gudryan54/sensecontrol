package com.sensecontrol.ui.componentes;

import com.sensecontrol.modelo.Leitura;
import com.sensecontrol.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Gráfico de linha "em tempo real": as últimas leituras de um sensor, com
 * área preenchida em degradê, grade horizontal e destaque no ponto mais
 * recente. Passando o mouse, mostra hora e valor do ponto mais próximo.
 *
 * Desenhado com Graphics2D puro - sem biblioteca de gráficos externa.
 */
public class GraficoLinha extends JComponent {

    private static final ZoneId FUSO_HORARIO = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int MARGEM_ESQUERDA = 46;
    private static final int MARGEM_DIREITA = 14;
    private static final int MARGEM_TOPO = 12;
    private static final int MARGEM_BASE = 24;
    private static final int LINHAS_GRADE = 4;

    private final Color cor;
    private final String unidade;
    private List<Leitura> dados = List.of();
    private int indiceSobMouse = -1;

    public GraficoLinha(Color cor, String unidade) {
        this.cor = cor;
        this.unidade = unidade;
        setPreferredSize(new Dimension(320, 120));
        setFont(Tema.fonte(11f, Font.PLAIN));
        ToolTipManager.sharedInstance().registerComponent(this);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                atualizarMouse(e.getX());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                indiceSobMouse = -1;
                setToolTipText(null);
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    /** @param leituras da mais antiga para a mais recente */
    public void atualizar(List<Leitura> leituras) {
        this.dados = List.copyOf(leituras);
        if (indiceSobMouse >= dados.size()) {
            indiceSobMouse = -1;
        }
        repaint();
    }

    private void atualizarMouse(int x) {
        if (dados.isEmpty()) {
            return;
        }
        int indice = (int) Math.round((x - MARGEM_ESQUERDA) / passoX());
        indice = Math.max(0, Math.min(dados.size() - 1, indice));
        if (indice != indiceSobMouse) {
            indiceSobMouse = indice;
            Leitura leitura = dados.get(indice);
            setToolTipText("<html><b>%s %s</b><br>%s</html>".formatted(
                    Tema.numero(leitura.getValor(), 2), unidade,
                    leitura.getTimestamp().atZone(FUSO_HORARIO).format(FORMATO_HORA)));
            repaint();
        }
    }

    private double passoX() {
        int largura = getWidth() - MARGEM_ESQUERDA - MARGEM_DIREITA;
        return (dados.size() <= 1) ? 0 : (double) largura / (dados.size() - 1);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Tema.suavizar(g);
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();

        int largura = getWidth();
        int altura = getHeight();
        int areaAltura = altura - MARGEM_TOPO - MARGEM_BASE;
        int base = MARGEM_TOPO + areaAltura;

        if (dados.isEmpty()) {
            g2.setColor(Tema.textoSecundario());
            String mensagem = "Aguardando leituras - inicie a simulação";
            g2.drawString(mensagem, (largura - fm.stringWidth(mensagem)) / 2, altura / 2);
            g2.dispose();
            return;
        }

        double maior = dados.stream().mapToDouble(Leitura::getValor).max().orElse(0);
        double escala = (maior <= 0) ? 1 : maior * 1.15;
        int casas = (escala < 10) ? 1 : 0;

        // grade + rótulos do eixo Y
        for (int i = 0; i <= LINHAS_GRADE; i++) {
            int y = base - (int) Math.round(areaAltura * i / (double) LINHAS_GRADE);
            g2.setColor(Tema.grade());
            g2.drawLine(MARGEM_ESQUERDA, y, largura - MARGEM_DIREITA, y);
            String rotulo = Tema.numero(escala * i / LINHAS_GRADE, casas);
            g2.setColor(Tema.textoSecundario());
            g2.drawString(rotulo, MARGEM_ESQUERDA - 8 - fm.stringWidth(rotulo), y + fm.getAscent() / 2 - 1);
        }

        double passo = passoX();
        double[] xs = new double[dados.size()];
        double[] ys = new double[dados.size()];
        for (int i = 0; i < dados.size(); i++) {
            xs[i] = (dados.size() == 1) ? (MARGEM_ESQUERDA + largura - MARGEM_DIREITA) / 2.0 : MARGEM_ESQUERDA + i * passo;
            ys[i] = base - (dados.get(i).getValor() / escala) * areaAltura;
        }

        // área em degradê
        Path2D area = new Path2D.Double();
        area.moveTo(xs[0], base);
        for (int i = 0; i < xs.length; i++) {
            area.lineTo(xs[i], ys[i]);
        }
        area.lineTo(xs[xs.length - 1], base);
        area.closePath();
        g2.setPaint(new GradientPaint(0, MARGEM_TOPO, Tema.comAlpha(cor, 95), 0, base, Tema.comAlpha(cor, 5)));
        g2.fill(area);

        // linha
        Path2D linha = new Path2D.Double();
        linha.moveTo(xs[0], ys[0]);
        for (int i = 1; i < xs.length; i++) {
            linha.lineTo(xs[i], ys[i]);
        }
        g2.setColor(cor);
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(linha);

        // ponto sob o mouse (ou o mais recente)
        int destaque = (indiceSobMouse >= 0) ? indiceSobMouse : xs.length - 1;
        if (indiceSobMouse >= 0) {
            g2.setColor(Tema.borda());
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new Line2D.Double(xs[destaque], MARGEM_TOPO, xs[destaque], base));
        }
        g2.setColor(Tema.card());
        g2.fill(new Ellipse2D.Double(xs[destaque] - 6, ys[destaque] - 6, 12, 12));
        g2.setColor(cor);
        g2.fill(new Ellipse2D.Double(xs[destaque] - 4, ys[destaque] - 4, 8, 8));

        // rótulos do eixo X: primeira e última hora
        g2.setColor(Tema.textoSecundario());
        String inicio = dados.get(0).getTimestamp().atZone(FUSO_HORARIO).format(FORMATO_HORA);
        String fim = dados.get(dados.size() - 1).getTimestamp().atZone(FUSO_HORARIO).format(FORMATO_HORA);
        g2.drawString(inicio, MARGEM_ESQUERDA, altura - 6);
        g2.drawString(fim, largura - MARGEM_DIREITA - fm.stringWidth(fim), altura - 6);

        g2.dispose();
    }
}
