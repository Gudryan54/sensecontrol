package com.sensecontrol.ui.componentes;

import com.sensecontrol.modelo.ConsumoDiario;
import com.sensecontrol.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Gráfico de barras do consumo diário (últimos dias). Destaca o dia de hoje,
 * desenha a linha tracejada do limite diário e pinta de vermelho os dias que
 * passaram dele. Passando o mouse, mostra a data e o total do dia.
 *
 * Desenhado com Graphics2D puro - sem biblioteca de gráficos externa.
 */
public class GraficoBarras extends JComponent {

    private static final DateTimeFormatter FORMATO_DIA = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int MARGEM_ESQUERDA = 46;
    private static final int MARGEM_DIREITA = 12;
    private static final int MARGEM_TOPO = 16;
    private static final int MARGEM_BASE = 24;
    private static final int LINHAS_GRADE = 4;

    private final Color cor;
    private final String unidade;
    private List<ConsumoDiario> dados = List.of();
    private double limite;
    private int indiceSobMouse = -1;

    public GraficoBarras(Color cor, String unidade) {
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

    /**
     * @param dias   do mais antigo para o mais recente (o último é hoje)
     * @param limite limite diário (0 = sem linha de limite)
     */
    public void atualizar(List<ConsumoDiario> dias, double limite) {
        this.dados = List.copyOf(dias);
        this.limite = limite;
        repaint();
    }

    private double larguraFatia() {
        return dados.isEmpty() ? 0 : (getWidth() - MARGEM_ESQUERDA - MARGEM_DIREITA) / (double) dados.size();
    }

    private void atualizarMouse(int x) {
        if (dados.isEmpty()) {
            return;
        }
        int indice = (int) ((x - MARGEM_ESQUERDA) / larguraFatia());
        if (indice < 0 || indice >= dados.size()) {
            indice = -1;
        }
        if (indice != indiceSobMouse) {
            indiceSobMouse = indice;
            if (indice >= 0) {
                ConsumoDiario dia = dados.get(indice);
                setToolTipText("<html><b>%s %s</b><br>%s</html>".formatted(
                        Tema.numero(dia.total(), 1), unidade, dia.data().format(FORMATO_DATA)));
            } else {
                setToolTipText(null);
            }
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (dados.isEmpty()) {
            return;
        }
        Graphics2D g2 = Tema.suavizar(g);
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();

        int largura = getWidth();
        int altura = getHeight();
        int areaAltura = altura - MARGEM_TOPO - MARGEM_BASE;
        int base = MARGEM_TOPO + areaAltura;

        double maior = dados.stream().mapToDouble(ConsumoDiario::total).max().orElse(0);
        double escala = Math.max(maior, limite) * 1.15;
        if (escala <= 0) {
            escala = 1;
        }
        int casas = (escala < 10) ? 1 : 0;

        for (int i = 0; i <= LINHAS_GRADE; i++) {
            int y = base - (int) Math.round(areaAltura * i / (double) LINHAS_GRADE);
            g2.setColor(Tema.grade());
            g2.drawLine(MARGEM_ESQUERDA, y, largura - MARGEM_DIREITA, y);
            String rotulo = Tema.numero(escala * i / LINHAS_GRADE, casas);
            g2.setColor(Tema.textoSecundario());
            g2.drawString(rotulo, MARGEM_ESQUERDA - 8 - fm.stringWidth(rotulo), y + fm.getAscent() / 2 - 1);
        }

        double fatia = larguraFatia();
        double larguraBarra = Math.min(40, fatia * 0.6);
        for (int i = 0; i < dados.size(); i++) {
            ConsumoDiario dia = dados.get(i);
            boolean hoje = (i == dados.size() - 1);
            boolean acimaDoLimite = limite > 0 && dia.total() > limite;
            double x = MARGEM_ESQUERDA + i * fatia + (fatia - larguraBarra) / 2;
            double alturaBarra = (dia.total() / escala) * areaAltura;

            if (alturaBarra > 0.5) {
                Color corBarra = acimaDoLimite ? Tema.PERIGO : cor;
                if (!hoje && !acimaDoLimite && i != indiceSobMouse) {
                    corBarra = Tema.comAlpha(cor, Tema.isEscuro() ? 140 : 115);
                }
                g2.setColor(corBarra);
                g2.fill(barraComTopoArredondado(x, base - alturaBarra, larguraBarra, alturaBarra));

                String valor = Tema.numero(dia.total(), (dia.total() < 10) ? 1 : 0);
                g2.setColor(acimaDoLimite ? Tema.PERIGO : Tema.textoSecundario());
                g2.drawString(valor, (float) (x + larguraBarra / 2 - fm.stringWidth(valor) / 2.0),
                        (float) Math.max(base - alturaBarra - 5, fm.getAscent()));
            }

            String rotulo = hoje ? "Hoje" : dia.data().format(FORMATO_DIA);
            g2.setFont(hoje ? getFont().deriveFont(Font.BOLD) : getFont());
            g2.setColor(hoje ? Tema.texto() : Tema.textoSecundario());
            FontMetrics fmRotulo = g2.getFontMetrics();
            g2.drawString(rotulo, (float) (x + larguraBarra / 2 - fmRotulo.stringWidth(rotulo) / 2.0), altura - 6);
            g2.setFont(getFont());
        }

        if (limite > 0) {
            int y = base - (int) Math.round((limite / escala) * areaAltura);
            g2.setColor(Tema.comAlpha(Tema.PERIGO, 200));
            g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 5f}, 0f));
            g2.drawLine(MARGEM_ESQUERDA, y, largura - MARGEM_DIREITA, y);
            String texto = "limite " + Tema.numero(limite, 0);
            int larguraTexto = fm.stringWidth(texto) + 10;
            int xTexto = MARGEM_ESQUERDA + 4;
            int yTexto = Math.max(0, y - fm.getHeight() - 3);
            g2.setColor(Tema.card());
            g2.fillRoundRect(xTexto, yTexto, larguraTexto, fm.getHeight() + 2, 8, 8);
            g2.setColor(Tema.comAlpha(Tema.PERIGO, 40));
            g2.fillRoundRect(xTexto, yTexto, larguraTexto, fm.getHeight() + 2, 8, 8);
            g2.setColor(Tema.PERIGO);
            g2.drawString(texto, xTexto + 5, yTexto + 1 + fm.getAscent());
        }

        g2.dispose();
    }

    private static Shape barraComTopoArredondado(double x, double y, double largura, double altura) {
        double raio = Math.min(8, Math.min(largura, altura * 2));
        Area forma = new Area(new RoundRectangle2D.Double(x, y, largura, altura, raio, raio));
        if (altura > raio / 2) {
            forma.add(new Area(new Rectangle2D.Double(x, y + altura - raio / 2, largura, raio / 2)));
        }
        return forma;
    }
}
