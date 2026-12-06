package com.sensecontrol.ui.componentes;

import javax.swing.*;
import java.awt.*;

/** Card com título e subtítulo em cima e um conteúdo embaixo (ex.: um gráfico). */
public final class Secao {

    private Secao() {
    }

    public static PainelArredondado criar(String titulo, String subtitulo, JComponent conteudo) {
        PainelArredondado painel = new PainelArredondado(new BorderLayout(0, 10));
        painel.add(cabecalho(titulo, subtitulo), BorderLayout.NORTH);
        painel.add(conteudo, BorderLayout.CENTER);
        return painel;
    }

    public static JPanel cabecalho(String titulo, String subtitulo) {
        JPanel cabecalho = new JPanel();
        cabecalho.setOpaque(false);
        cabecalho.setLayout(new BoxLayout(cabecalho, BoxLayout.Y_AXIS));
        RotuloTema rotuloTitulo = RotuloTema.titulo(titulo, 14.5f);
        rotuloTitulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        cabecalho.add(rotuloTitulo);
        if (subtitulo != null) {
            cabecalho.add(Box.createVerticalStrut(2));
            RotuloTema rotuloSub = RotuloTema.secundario(subtitulo, 12f);
            rotuloSub.setAlignmentX(Component.LEFT_ALIGNMENT);
            cabecalho.add(rotuloSub);
        }
        return cabecalho;
    }

    /** JScrollPane transparente e sem borda, com rolagem mais suave. */
    public static JScrollPane rolagem(JComponent conteudo) {
        JScrollPane rolagem = new JScrollPane(conteudo);
        rolagem.setBorder(BorderFactory.createEmptyBorder());
        rolagem.setOpaque(false);
        rolagem.getViewport().setOpaque(false);
        rolagem.getVerticalScrollBar().setUnitIncrement(16);
        rolagem.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        return rolagem;
    }
}
