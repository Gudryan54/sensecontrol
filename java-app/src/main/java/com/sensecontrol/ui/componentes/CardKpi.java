package com.sensecontrol.ui.componentes;

import com.sensecontrol.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;

/**
 * Card de indicador (KPI): ícone, título, valor em destaque, texto de apoio
 * e, opcionalmente, uma barra de progresso até o limite diário. Quando o
 * limite é ultrapassado, valor e barra ficam vermelhos.
 */
public class CardKpi extends PainelArredondado {

    private final Color cor;
    private final RotuloTema valor = RotuloTema.titulo("--", 26f);
    private final RotuloTema apoio = RotuloTema.secundario(" ", 12f);
    private final BarraProgresso barra;

    public CardKpi(String titulo, Icone.Tipo icone, Color cor, boolean comBarra) {
        super(new BorderLayout(0, 8));
        this.cor = cor;

        JPanel topo = new JPanel(new BorderLayout(10, 0));
        topo.setOpaque(false);
        topo.add(new SeloIcone(icone, cor), BorderLayout.WEST);
        topo.add(RotuloTema.secundario(titulo, 13f), BorderLayout.CENTER);
        add(topo, BorderLayout.NORTH);

        add(valor, BorderLayout.CENTER);

        JPanel base = new JPanel();
        base.setOpaque(false);
        base.setLayout(new BoxLayout(base, BoxLayout.Y_AXIS));
        barra = comBarra ? new BarraProgresso() : null;
        if (barra != null) {
            barra.setAlignmentX(Component.LEFT_ALIGNMENT);
            base.add(barra);
            base.add(Box.createVerticalStrut(7));
        }
        apoio.setAlignmentX(Component.LEFT_ALIGNMENT);
        base.add(apoio);
        add(base, BorderLayout.SOUTH);
    }

    /**
     * @param progresso fração do limite (1.0 = no limite); ignorado se o card não tem barra
     * @param emAlerta  destaca valor e barra em vermelho
     */
    public void atualizar(String textoValor, String textoApoio, double progresso, boolean emAlerta) {
        valor.setText(textoValor);
        valor.setCorFixa(emAlerta ? Tema.PERIGO : null);
        apoio.setText(textoApoio);
        apoio.setCorFixa(emAlerta ? Tema.PERIGO : null);
        if (barra != null) {
            barra.definir(progresso, emAlerta ? Tema.PERIGO : cor);
        }
    }

    /** Quadradinho arredondado com o ícone do indicador. */
    private static final class SeloIcone extends JComponent {
        private final Icone icone;
        private final Color cor;

        SeloIcone(Icone.Tipo tipo, Color cor) {
            this.icone = new Icone(tipo, 20, cor);
            this.cor = cor;
            setPreferredSize(new Dimension(38, 38));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Tema.suavizar(g);
            g2.setColor(Tema.comAlpha(cor, Tema.isEscuro() ? 60 : 30));
            g2.fillRoundRect(0, 0, 38, 38, 12, 12);
            icone.paintIcon(this, g2, 9, 9);
            g2.dispose();
        }
    }

    /** Barra fina de progresso com cantos arredondados. */
    private static final class BarraProgresso extends JComponent {
        private double progresso;
        private Color cor = Tema.PRIMARIA;

        BarraProgresso() {
            setPreferredSize(new Dimension(100, 8));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));
        }

        void definir(double novoProgresso, Color novaCor) {
            this.progresso = Math.max(0, novoProgresso);
            this.cor = novaCor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Tema.suavizar(g);
            int altura = getHeight();
            g2.setColor(Tema.grade());
            g2.fillRoundRect(0, 0, getWidth(), altura, altura, altura);
            int preenchido = (int) Math.round(getWidth() * Math.min(1.0, progresso));
            if (preenchido > 0) {
                g2.setColor(cor);
                g2.fillRoundRect(0, 0, Math.max(preenchido, altura), altura, altura, altura);
            }
            g2.dispose();
        }
    }
}
