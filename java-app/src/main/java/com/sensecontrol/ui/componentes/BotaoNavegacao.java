package com.sensecontrol.ui.componentes;

import com.sensecontrol.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;

/** Item do menu lateral: ícone + texto, destaque quando selecionado e contador opcional. */
public class BotaoNavegacao extends JButton {

    private boolean selecionado;
    private int contador;

    public BotaoNavegacao(String texto, Icone.Tipo icone) {
        super(texto);
        setIcon(new Icone(icone, 18));
        setHorizontalAlignment(SwingConstants.LEFT);
        setIconTextGap(12);
        setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setFont(Tema.fonte(14f, Font.PLAIN));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    public void setSelecionado(boolean selecionado) {
        this.selecionado = selecionado;
        setFont(Tema.fonte(14f, selecionado ? Font.BOLD : Font.PLAIN));
        repaint();
    }

    /** Número exibido numa "bolinha" vermelha à direita (0 = escondido). */
    public void setContador(int contador) {
        if (this.contador != contador) {
            this.contador = contador;
            repaint();
        }
    }

    @Override
    public Color getForeground() {
        return selecionado ? Color.WHITE : Tema.lateralTexto();
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Tema.suavizar(g);
        if (selecionado) {
            g2.setColor(Tema.comAlpha(Tema.PRIMARIA, 170));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
        } else if (getModel().isRollover()) {
            g2.setColor(new Color(255, 255, 255, 18));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
        }
        g2.dispose();

        super.paintComponent(g);

        if (contador > 0) {
            Graphics2D g3 = Tema.suavizar(g);
            String texto = (contador > 99) ? "99+" : String.valueOf(contador);
            g3.setFont(Tema.fonte(11f, Font.BOLD));
            FontMetrics fm = g3.getFontMetrics();
            int largura = Math.max(20, fm.stringWidth(texto) + 12);
            int altura = 20;
            int x = getWidth() - largura - 10;
            int y = (getHeight() - altura) / 2;
            g3.setColor(Tema.PERIGO);
            g3.fillRoundRect(x, y, largura, altura, altura, altura);
            g3.setColor(Color.WHITE);
            g3.drawString(texto, x + (largura - fm.stringWidth(texto)) / 2, y + (altura - fm.getHeight()) / 2 + fm.getAscent());
            g3.dispose();
        }
    }
}
