package com.sensecontrol.ui.componentes;

import com.sensecontrol.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Notificação temporária ("toast") no canto inferior direito da janela,
 * usada quando um alerta novo aparece. Some sozinha depois de alguns
 * segundos ou ao clicar.
 *
 * Fica na camada POPUP do JLayeredPane da janela - por cima de tudo, sem
 * abrir uma janela nova nem bloquear a interface (como faria um JOptionPane).
 */
public final class Notificacao {

    private static final int LARGURA = 360;
    private static final int DURACAO_MS = 7000;
    private static final String CHAVE = "sensecontrol.notificacao";

    private Notificacao() {
    }

    public static void mostrar(JFrame janela, String titulo, String mensagem, Color cor) {
        JLayeredPane camada = janela.getLayeredPane();

        PainelArredondado painel = new PainelArredondado(new BorderLayout(10, 0), 14);
        painel.setFaixa(cor);
        painel.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 16));
        JLabel icone = new JLabel(new Icone(Icone.Tipo.ALERTA, 22, cor));
        icone.setVerticalAlignment(SwingConstants.TOP);
        painel.add(icone, BorderLayout.WEST);

        String texto = Tema.inicioHtml(LARGURA - 80) + "<b>" + escapar(titulo) + "</b><br>"
                + escapar(mensagem) + "</div></html>";
        painel.add(new RotuloTema(texto, 12.5f, Font.PLAIN, RotuloTema.Estilo.TEXTO), BorderLayout.CENTER);

        Dimension tamanho = painel.getPreferredSize();
        int altura = tamanho.height;
        // Empilha acima das notificações que ainda estão na tela (ex.: água e energia ao mesmo tempo).
        int topoLivre = camada.getHeight() - 96;
        for (Component existente : camada.getComponentsInLayer(JLayeredPane.POPUP_LAYER)) {
            if (existente instanceof JComponent jc && jc.getClientProperty(CHAVE) != null) {
                topoLivre = Math.min(topoLivre, existente.getY() - 12);
            }
        }
        painel.putClientProperty(CHAVE, Boolean.TRUE);
        painel.setBounds(camada.getWidth() - LARGURA - 24, topoLivre - altura, LARGURA, altura);

        Timer temporizador = new Timer(DURACAO_MS, e -> remover(camada, painel));
        temporizador.setRepeats(false);
        painel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                temporizador.stop();
                remover(camada, painel);
            }
        });
        painel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        camada.add(painel, JLayeredPane.POPUP_LAYER);
        camada.repaint();
        temporizador.start();
    }

    private static void remover(JLayeredPane camada, JComponent painel) {
        if (painel.getParent() == camada) {
            camada.remove(painel);
            camada.repaint();
        }
    }

    private static String escapar(String texto) {
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
