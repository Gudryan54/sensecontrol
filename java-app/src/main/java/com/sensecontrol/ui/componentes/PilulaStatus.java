package com.sensecontrol.ui.componentes;

import com.sensecontrol.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;

/** Indicador de status em formato de "pílula": bolinha colorida + texto. */
public class PilulaStatus extends JComponent {

    private String texto = "";
    private Color cor = Tema.NEUTRA;

    public PilulaStatus() {
        setFont(Tema.fonte(12.5f, Font.BOLD));
    }

    public void setStatus(String novoTexto, Color novaCor) {
        this.texto = novoTexto;
        this.cor = novaCor;
        revalidate();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(30 + fm.stringWidth(texto) + 14, fm.getHeight() + 12);
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Tema.suavizar(g);
        int altura = getHeight();
        g2.setColor(Tema.comAlpha(cor, Tema.isEscuro() ? 55 : 32));
        g2.fillRoundRect(0, 0, getWidth() - 1, altura - 1, altura, altura);

        g2.setColor(cor);
        g2.fillOval(12, altura / 2 - 4, 8, 8);

        g2.setFont(getFont());
        g2.setColor(Tema.texto());
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(texto, 28, (altura - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }
}
