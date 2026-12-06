package com.sensecontrol.ui.componentes;

import com.sensecontrol.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;

/**
 * JLabel cuja cor acompanha o tema claro/escuro automaticamente: a cor é
 * calculada na hora de pintar (getForeground), não fixada na criação.
 */
public class RotuloTema extends JLabel {

    public enum Estilo { TEXTO, SECUNDARIO }

    private final Estilo estilo;
    private Color corFixa;

    public RotuloTema(String texto, float tamanho, int estiloFonte, Estilo estilo) {
        super(texto);
        this.estilo = estilo;
        setFont(Tema.fonte(tamanho, estiloFonte));
    }

    public static RotuloTema titulo(String texto, float tamanho) {
        return new RotuloTema(texto, tamanho, Font.BOLD, Estilo.TEXTO);
    }

    public static RotuloTema secundario(String texto, float tamanho) {
        return new RotuloTema(texto, tamanho, Font.PLAIN, Estilo.SECUNDARIO);
    }

    /** Força uma cor (ex.: vermelho de alerta); null volta a seguir o tema. */
    public void setCorFixa(Color cor) {
        this.corFixa = cor;
        repaint();
    }

    @Override
    public Color getForeground() {
        if (corFixa != null) {
            return corFixa;
        }
        if (estilo == null) {
            return super.getForeground();
        }
        return (estilo == Estilo.SECUNDARIO) ? Tema.textoSecundario() : Tema.texto();
    }
}
