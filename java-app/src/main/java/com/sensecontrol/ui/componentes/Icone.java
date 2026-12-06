package com.sensecontrol.ui.componentes;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/**
 * Ícones vetoriais desenhados com Graphics2D (num quadro de 24x24, escalado
 * para o tamanho pedido).
 *
 * Por que não emoji ou imagens: emoji no Swing depende da fonte do sistema e
 * costuma aparecer como quadradinho no Windows; imagens precisariam de
 * arquivos extras e ficam borradas em telas com zoom. Vetor fica nítido em
 * qualquer tamanho e pode trocar de cor com o tema.
 */
public final class Icone implements Icon {

    public enum Tipo {
        GOTA, RAIO, DINHEIRO, SINO, PAINEL, LISTA, ALERTA, CONFIG, PLAY, PAUSE,
        LIXEIRA, LUA, SOL, CHECK, DOWNLOAD, ATUALIZAR, BANCO, LAMPADA
    }

    private final Tipo tipo;
    private final int tamanho;
    private final Color cor;

    /** Ícone que usa a cor de texto (foreground) do componente onde é desenhado. */
    public Icone(Tipo tipo, int tamanho) {
        this(tipo, tamanho, null);
    }

    public Icone(Tipo tipo, int tamanho, Color cor) {
        this.tipo = tipo;
        this.tamanho = tamanho;
        this.cor = cor;
    }

    @Override
    public int getIconWidth() {
        return tamanho;
    }

    @Override
    public int getIconHeight() {
        return tamanho;
    }

    @Override
    public void paintIcon(Component componente, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.translate(x, y);
        g2.scale(tamanho / 24.0, tamanho / 24.0);

        Color corFinal = cor;
        if (corFinal == null) {
            corFinal = (componente != null) ? componente.getForeground() : Color.GRAY;
        }
        if (componente != null && !componente.isEnabled()) {
            corFinal = new Color(corFinal.getRed(), corFinal.getGreen(), corFinal.getBlue(), 110);
        }
        g2.setColor(corFinal);
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        desenhar(g2);
        g2.dispose();
    }

    private void desenhar(Graphics2D g) {
        switch (tipo) {
            case GOTA -> {
                Path2D gota = new Path2D.Double();
                gota.moveTo(12, 2.5);
                gota.curveTo(12, 2.5, 4.8, 10.5, 4.8, 15);
                gota.curveTo(4.8, 19, 8, 22, 12, 22);
                gota.curveTo(16, 22, 19.2, 19, 19.2, 15);
                gota.curveTo(19.2, 10.5, 12, 2.5, 12, 2.5);
                gota.closePath();
                g.fill(gota);
            }
            case RAIO -> g.fill(poligono(13.5, 2, 4, 13.5, 11, 13.5, 10, 22, 20, 9.5, 13, 9.5));
            case DINHEIRO -> {
                g.draw(new Ellipse2D.Double(2.5, 2.5, 19, 19));
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
                FontMetrics fm = g.getFontMetrics();
                String texto = "R$";
                g.drawString(texto, 12f - fm.stringWidth(texto) / 2f, 12f + fm.getAscent() / 2f - 1.5f);
            }
            case SINO -> {
                Path2D sino = new Path2D.Double();
                sino.moveTo(6, 16.5);
                sino.lineTo(6, 11);
                sino.curveTo(6, 7.7, 8.7, 5, 12, 5);
                sino.curveTo(15.3, 5, 18, 7.7, 18, 11);
                sino.lineTo(18, 16.5);
                sino.lineTo(20, 18.5);
                sino.lineTo(4, 18.5);
                sino.closePath();
                g.draw(sino);
                g.draw(new Line2D.Double(10, 21.5, 14, 21.5));
                g.draw(new Line2D.Double(12, 3, 12, 5));
            }
            case PAINEL -> {
                g.draw(new RoundRectangle2D.Double(3, 3, 8, 8, 2.5, 2.5));
                g.draw(new RoundRectangle2D.Double(13, 3, 8, 8, 2.5, 2.5));
                g.draw(new RoundRectangle2D.Double(3, 13, 8, 8, 2.5, 2.5));
                g.draw(new RoundRectangle2D.Double(13, 13, 8, 8, 2.5, 2.5));
            }
            case LISTA -> {
                for (int y = 6; y <= 18; y += 6) {
                    g.fill(new Ellipse2D.Double(2.8, y - 1.4, 2.8, 2.8));
                    g.draw(new Line2D.Double(8.5, y, 21, y));
                }
            }
            case ALERTA -> {
                Path2D triangulo = new Path2D.Double();
                triangulo.moveTo(12, 3);
                triangulo.lineTo(22, 20.5);
                triangulo.lineTo(2, 20.5);
                triangulo.closePath();
                g.draw(triangulo);
                g.draw(new Line2D.Double(12, 9.5, 12, 14));
                g.fill(new Ellipse2D.Double(10.8, 16, 2.4, 2.4));
            }
            case CONFIG -> {
                Area engrenagem = new Area(new Ellipse2D.Double(5, 5, 14, 14));
                for (int i = 0; i < 8; i++) {
                    Shape dente = new RoundRectangle2D.Double(10.4, 1.6, 3.2, 5, 1.2, 1.2);
                    engrenagem.add(new Area(AffineTransform.getRotateInstance(Math.toRadians(i * 45.0), 12, 12)
                            .createTransformedShape(dente)));
                }
                engrenagem.subtract(new Area(new Ellipse2D.Double(8.8, 8.8, 6.4, 6.4)));
                g.fill(engrenagem);
            }
            case PLAY -> g.fill(poligono(7, 4, 20, 12, 7, 20));
            case PAUSE -> {
                g.fill(new RoundRectangle2D.Double(6, 4.5, 4.2, 15, 2, 2));
                g.fill(new RoundRectangle2D.Double(13.8, 4.5, 4.2, 15, 2, 2));
            }
            case LIXEIRA -> {
                g.draw(new Line2D.Double(3.5, 6.5, 20.5, 6.5));
                Path2D tampa = new Path2D.Double();
                tampa.moveTo(9, 6.5);
                tampa.lineTo(9, 3.5);
                tampa.lineTo(15, 3.5);
                tampa.lineTo(15, 6.5);
                g.draw(tampa);
                Path2D corpo = new Path2D.Double();
                corpo.moveTo(5.5, 6.5);
                corpo.lineTo(6.6, 21);
                corpo.lineTo(17.4, 21);
                corpo.lineTo(18.5, 6.5);
                g.draw(corpo);
                g.draw(new Line2D.Double(10, 10.5, 10, 17));
                g.draw(new Line2D.Double(14, 10.5, 14, 17));
            }
            case LUA -> {
                Area lua = new Area(new Ellipse2D.Double(3, 3, 18, 18));
                lua.subtract(new Area(new Ellipse2D.Double(9, -1.5, 16, 16)));
                g.fill(lua);
            }
            case SOL -> {
                g.fill(new Ellipse2D.Double(7.5, 7.5, 9, 9));
                for (int i = 0; i < 8; i++) {
                    double angulo = Math.toRadians(i * 45.0);
                    g.draw(new Line2D.Double(12 + Math.cos(angulo) * 8.2, 12 + Math.sin(angulo) * 8.2,
                            12 + Math.cos(angulo) * 10.5, 12 + Math.sin(angulo) * 10.5));
                }
            }
            case CHECK -> {
                g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D check = new Path2D.Double();
                check.moveTo(4, 12.5);
                check.lineTo(9.5, 18);
                check.lineTo(20, 6.5);
                g.draw(check);
            }
            case DOWNLOAD -> {
                g.draw(new Line2D.Double(12, 3, 12, 15));
                Path2D seta = new Path2D.Double();
                seta.moveTo(7, 10);
                seta.lineTo(12, 15);
                seta.lineTo(17, 10);
                g.draw(seta);
                Path2D base = new Path2D.Double();
                base.moveTo(4, 16.5);
                base.lineTo(4, 20.5);
                base.lineTo(20, 20.5);
                base.lineTo(20, 16.5);
                g.draw(base);
            }
            case ATUALIZAR -> {
                g.draw(new Arc2D.Double(4, 4, 16, 16, 70, 290, Arc2D.OPEN));
                g.fill(poligono(13, 1.5, 18.5, 4.8, 13, 8.5));
            }
            case BANCO -> {
                g.draw(new Ellipse2D.Double(4, 3, 16, 6));
                g.draw(new Line2D.Double(4, 6, 4, 18));
                g.draw(new Line2D.Double(20, 6, 20, 18));
                g.draw(new Arc2D.Double(4, 9, 16, 6, 180, 180, Arc2D.OPEN));
                g.draw(new Arc2D.Double(4, 15, 16, 6, 180, 180, Arc2D.OPEN));
            }
            case LAMPADA -> {
                g.draw(new Arc2D.Double(5.5, 2, 13, 13, -45, 270, Arc2D.OPEN));
                g.draw(new Line2D.Double(9.2, 13.6, 9.5, 17.5));
                g.draw(new Line2D.Double(14.8, 13.6, 14.5, 17.5));
                g.draw(new Line2D.Double(9, 17.5, 15, 17.5));
                g.draw(new Line2D.Double(10, 21, 14, 21));
            }
            default -> throw new IllegalStateException("Ícone não implementado: " + tipo);
        }
    }

    private static Path2D poligono(double... coordenadas) {
        Path2D caminho = new Path2D.Double();
        caminho.moveTo(coordenadas[0], coordenadas[1]);
        for (int i = 2; i < coordenadas.length; i += 2) {
            caminho.lineTo(coordenadas[i], coordenadas[i + 1]);
        }
        caminho.closePath();
        return caminho;
    }
}
