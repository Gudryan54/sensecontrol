package com.sensecontrol.ui.tema;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import java.awt.*;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Paleta de cores, fontes e formatação usadas em toda a interface.
 *
 * As cores de fundo/texto são métodos (e não constantes) porque dependem do
 * modo claro/escuro: os componentes desenhados à mão chamam estes métodos na
 * hora de pintar, então trocar o tema só exige um repaint - não é preciso
 * recriar a tela.
 */
public final class Tema {

    public static final Locale PT_BR = Locale.of("pt", "BR");

    public static final Color AGUA = new Color(0x2F8FD6);
    public static final Color ENERGIA = new Color(0xF0A030);
    public static final Color CUSTO = new Color(0x7C5CFF);
    public static final Color SUCESSO = new Color(0x1F9D63);
    public static final Color PERIGO = new Color(0xD64545);
    public static final Color AVISO = new Color(0xE8A317);
    public static final Color PRIMARIA = new Color(0x2563EB);
    public static final Color NEUTRA = new Color(0x8A94A6);

    private static volatile boolean escuro;

    private Tema() {
    }

    /**
     * Aplica o Look and Feel FlatLaf (claro ou escuro) e os ajustes globais de
     * arredondamento. Se o FlatLaf não estiver disponível, a aplicação segue
     * com o tema padrão do Java - fica menos bonita, mas nunca quebra.
     */
    public static void aplicar(boolean modoEscuro) {
        escuro = modoEscuro;
        UIManager.put("Button.arc", 12);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("CheckBox.arc", 6);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("Table.rowHeight", 32);
        UIManager.put("TableHeader.height", 34);
        try {
            UIManager.setLookAndFeel(modoEscuro ? new FlatDarkLaf() : new FlatLightLaf());
        } catch (Exception | LinkageError e) {
            System.err.println("Nao foi possivel aplicar o tema FlatLaf, usando o padrao do Java: " + e.getMessage());
        }
    }

    public static boolean isEscuro() {
        return escuro;
    }

    public static Color fundoApp() {
        return escuro ? new Color(0x1B1D21) : new Color(0xF1F4F9);
    }

    public static Color card() {
        return escuro ? new Color(0x26292E) : Color.WHITE;
    }

    public static Color borda() {
        return escuro ? new Color(0x383C43) : new Color(0xE2E7EF);
    }

    public static Color grade() {
        return escuro ? new Color(0x32363C) : new Color(0xEEF1F5);
    }

    public static Color texto() {
        return escuro ? new Color(0xE8EAED) : new Color(0x1E293B);
    }

    public static Color textoSecundario() {
        return escuro ? new Color(0x9BA3AE) : new Color(0x64748B);
    }

    public static Color lateral() {
        return escuro ? new Color(0x111317) : new Color(0x0F172A);
    }

    public static Color lateralTexto() {
        return new Color(0xCBD5E1);
    }

    public static Color comAlpha(Color cor, int alpha) {
        return new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    public static Font fonte(float tamanho, int estilo) {
        Font base = UIManager.getFont("Label.font");
        if (base == null) {
            base = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
        }
        return base.deriveFont(estilo, tamanho);
    }

    /** Número no padrão brasileiro (vírgula decimal, ponto de milhar). */
    public static String numero(double valor, int casasDecimais) {
        NumberFormat formato = NumberFormat.getNumberInstance(PT_BR);
        formato.setMinimumFractionDigits(casasDecimais);
        formato.setMaximumFractionDigits(casasDecimais);
        return formato.format(valor);
    }

    public static String moeda(double valor) {
        return NumberFormat.getCurrencyInstance(PT_BR).format(valor);
    }

    /**
     * Abre um bloco HTML com largura fixa (para um JLabel quebrar linhas) que
     * ocupa {@code larguraEmPixels} na tela. O renderizador HTML do Swing
     * multiplica valores em "px" por 1,3 (herança do CSS antigo do JDK), então
     * a largura é dividida por esse fator para o texto não passar da borda.
     */
    public static String inicioHtml(int larguraEmPixels) {
        return "<html><div style='width:" + Math.round(Math.max(60, larguraEmPixels) / 1.3) + "px'>";
    }

    /** Ativa antialiasing de formas e texto num Graphics2D. */
    public static Graphics2D suavizar(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }
}
