package com.sensecontrol;

import com.sensecontrol.conexao.ConexaoMongoDB;
import com.sensecontrol.ui.TelaPrincipal;

import javax.swing.SwingUtilities;

/**
 * Ponto de entrada da aplicacao SenseControl (versao Java/Swing/MongoDB).
 *
 * Substitui, nesta nova stack, o par "backend Node.js + dashboard React" por
 * uma unica aplicacao desktop: esta classe apenas abre a janela principal e
 * garante que a conexao com o MongoDB seja encerrada de forma limpa ao
 * fechar o programa.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        Runtime.getRuntime().addShutdownHook(new Thread(ConexaoMongoDB::encerrar));

        SwingUtilities.invokeLater(() -> new TelaPrincipal().setVisible(true));
    }
}
