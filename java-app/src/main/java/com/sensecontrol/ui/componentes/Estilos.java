package com.sensecontrol.ui.componentes;

import com.sensecontrol.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;

/** Fábrica de botões com o visual padrão da aplicação. */
public final class Estilos {

    private Estilos() {
    }

    /** Botão de ação principal: fundo azul, texto branco. */
    public static JButton botaoPrimario(String texto, Icone.Tipo icone) {
        JButton botao = new JButton(texto, (icone != null) ? new Icone(icone, 16, Color.WHITE) : null);
        botao.setBackground(Tema.PRIMARIA);
        botao.setForeground(Color.WHITE);
        botao.setFont(Tema.fonte(13.5f, Font.BOLD));
        configurarComum(botao);
        return botao;
    }

    /** Botão comum, com ícone na cor do texto. */
    public static JButton botaoSecundario(String texto, Icone.Tipo icone) {
        JButton botao = new JButton(texto, (icone != null) ? new Icone(icone, 16) : null);
        botao.setFont(Tema.fonte(13f, Font.PLAIN));
        configurarComum(botao);
        return botao;
    }

    /** Botão de ação destrutiva (apagar): texto e ícone vermelhos. */
    public static JButton botaoPerigo(String texto, Icone.Tipo icone) {
        JButton botao = new JButton(texto, (icone != null) ? new Icone(icone, 16, Tema.PERIGO) : null);
        botao.setForeground(Tema.PERIGO);
        botao.setFont(Tema.fonte(13f, Font.PLAIN));
        configurarComum(botao);
        return botao;
    }

    private static void configurarComum(AbstractButton botao) {
        botao.setIconTextGap(8);
        botao.setFocusPainted(false);
        botao.setMargin(new Insets(8, 14, 8, 14));
        botao.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    /**
     * Botão liga/desliga (modos de simulação): quando ligado, fica com fundo
     * na cor informada e texto branco - bem visível no vídeo de demonstração.
     */
    public static BotaoAlternar botaoAlternar(String texto, Icone.Tipo icone, Color corLigado) {
        BotaoAlternar botao = new BotaoAlternar(texto, icone, corLigado);
        configurarComum(botao);
        return botao;
    }
}
