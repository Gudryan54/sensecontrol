package com.sensecontrol.ui.componentes;

import com.sensecontrol.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * "Card" da interface: painel com cantos arredondados, fundo e borda que
 * seguem o tema, e uma faixa colorida opcional na lateral esquerda (usada
 * para indicar a severidade nos alertas).
 */
public class PainelArredondado extends JPanel {

    private final int arco;
    private Color faixa;
    private Color fundoFixo;

    public PainelArredondado(LayoutManager layout) {
        this(layout, 16);
    }

    public PainelArredondado(LayoutManager layout, int arco) {
        super(layout);
        this.arco = arco;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
    }

    public void setFaixa(Color faixa) {
        this.faixa = faixa;
        repaint();
    }

    /** Fundo fixo (ex.: tom translúcido); null volta ao fundo de card do tema. */
    public void setFundoFixo(Color fundoFixo) {
        this.fundoFixo = fundoFixo;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Tema.suavizar(g);
        int largura = getWidth() - 1;
        int altura = getHeight() - 1;
        Shape forma = new RoundRectangle2D.Double(0, 0, largura, altura, arco, arco);

        g2.setColor(fundoFixo != null ? fundoFixo : Tema.card());
        g2.fill(forma);

        if (faixa != null) {
            Shape clipAnterior = g2.getClip();
            g2.clip(forma);
            g2.setColor(faixa);
            g2.fillRect(0, 0, 5, getHeight());
            g2.setClip(clipAnterior);
        }

        g2.setColor(Tema.borda());
        g2.draw(forma);
        g2.dispose();
    }
}
