package com.sensecontrol.ui.componentes;

import com.sensecontrol.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;

/**
 * Botão liga/desliga desenhado à mão (em vez do visual padrão do Look and
 * Feel): ligado = fundo colorido e texto branco; desligado = card com borda.
 * Desenhar manualmente garante o mesmo resultado no tema claro, no escuro e
 * mesmo sem o FlatLaf.
 */
public class BotaoAlternar extends JToggleButton {

    private final Color corLigado;

    public BotaoAlternar(String texto, Icone.Tipo icone, Color corLigado) {
        super(texto, new Icone(icone, 16));
        this.corLigado = corLigado;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 16));
        setFont(Tema.fonte(13f, Font.PLAIN));
        addItemListener(e -> setFont(Tema.fonte(13f, isSelected() ? Font.BOLD : Font.PLAIN)));
    }

    @Override
    public Color getForeground() {
        if (corLigado == null) {
            return super.getForeground();
        }
        return isSelected() ? Color.WHITE : Tema.texto();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Tema.suavizar(g);
        int largura = getWidth() - 1;
        int altura = getHeight() - 1;
        if (isSelected()) {
            g2.setColor(getModel().isRollover() ? corLigado.darker() : corLigado);
            g2.fillRoundRect(0, 0, largura, altura, 12, 12);
        } else {
            g2.setColor(getModel().isRollover() ? Tema.grade() : Tema.card());
            g2.fillRoundRect(0, 0, largura, altura, 12, 12);
            g2.setColor(Tema.borda());
            g2.drawRoundRect(0, 0, largura, altura, 12, 12);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
