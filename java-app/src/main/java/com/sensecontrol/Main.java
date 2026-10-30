package com.sensecontrol;

import com.formdev.flatlaf.FlatLightLaf;
import com.sensecontrol.conexao.ConexaoMongoDB;
import com.sensecontrol.ui.TelaPrincipal;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Ponto de entrada da aplicacao SenseControl (versao Java/Swing/MongoDB).
 *
 * Substitui, nesta nova stack, o par "backend Node.js + dashboard React" por
 * uma unica aplicacao desktop: esta classe apenas aplica o tema visual, abre
 * a janela principal e garante que a conexao com o MongoDB seja encerrada de
 * forma limpa ao fechar o programa.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        aplicarTemaVisual();

        Runtime.getRuntime().addShutdownHook(new Thread(ConexaoMongoDB::encerrar));

        SwingUtilities.invokeLater(() -> new TelaPrincipal().setVisible(true));
    }

    /**
     * Troca o Look and Feel padrao do Java (Metal, datado) pelo FlatLaf
     * (tema flat/moderno). Precisa ser chamado antes de qualquer componente
     * Swing ser criado - por isso acontece aqui, logo no inicio do main().
     *
     * Se falhar por qualquer motivo (ex.: dependencia nao encontrada em
     * algum ambiente), a aplicacao continua funcionando normalmente com o
     * tema padrao do Java - so fica menos bonita, nunca quebra.
     */
    private static void aplicarTemaVisual() {
        try {
            UIManager.setLookAndFeel(new FlatLightLaf());
        } catch (Exception e) {
            System.err.println("Nao foi possivel aplicar o tema visual (FlatLaf), usando o padrao do Java: " + e.getMessage());
        }
    }
}
