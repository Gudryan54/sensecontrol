package com.sensecontrol.ui.componentes;

import com.sensecontrol.modelo.Alerta;
import com.sensecontrol.modelo.Recomendacao;
import com.sensecontrol.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

/**
 * Card de um alerta: faixa colorida de severidade, título, horário, descrição,
 * a recomendação gerada para ele e o botão "Marcar como lido".
 */
public class CardAlerta extends PainelArredondado {

    private static final ZoneId FUSO_HORARIO = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM 'às' HH:mm");

    /**
     * @param larguraTexto  largura (px) usada para quebrar as linhas do texto
     * @param aoMarcarLido  ação do botão "Marcar como lido" (null = sem botão)
     */
    public CardAlerta(Alerta alerta, Recomendacao recomendacao, int larguraTexto, Consumer<Alerta> aoMarcarLido) {
        super(null, 14);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 14));
        Color corSeveridade = alerta.isLido() ? Tema.NEUTRA
                : (Alerta.NIVEL_ALTO.equals(alerta.getNivelSeveridade()) ? Tema.PERIGO : Tema.AVISO);
        setFaixa(corSeveridade);

        RotuloTema titulo = RotuloTema.titulo(html(escapar(alerta.getTitulo()), larguraTexto), 13.5f);
        titulo.setIcon(new Icone(Icone.Tipo.ALERTA, 16, corSeveridade));
        titulo.setIconTextGap(8);
        if (alerta.isLido()) {
            titulo.setFont(Tema.fonte(13.5f, Font.PLAIN));
        }
        adicionar(titulo);
        add(Box.createVerticalStrut(2));
        RotuloTema quando = RotuloTema.secundario(alerta.getCriadoEm().atZone(FUSO_HORARIO).format(FORMATO), 11.5f);
        quando.setBorder(BorderFactory.createEmptyBorder(0, 24, 0, 0));
        adicionar(quando);
        add(Box.createVerticalStrut(6));

        adicionar(RotuloTema.secundario(html(escapar(alerta.getDescricao()), larguraTexto + 24), 12.5f));

        if (recomendacao != null) {
            add(Box.createVerticalStrut(10));
            PainelArredondado caixa = new PainelArredondado(new BorderLayout(8, 0), 10);
            caixa.setFundoFixo(Tema.comAlpha(Tema.PRIMARIA, Tema.isEscuro() ? 40 : 16));
            caixa.setBorder(BorderFactory.createEmptyBorder(9, 10, 9, 10));
            JLabel lampada = new JLabel(new Icone(Icone.Tipo.LAMPADA, 16, Tema.PRIMARIA));
            lampada.setVerticalAlignment(SwingConstants.TOP);
            caixa.add(lampada, BorderLayout.WEST);
            caixa.add(new RotuloTema(html("<b>" + escapar(recomendacao.getTitulo()) + "</b><br>"
                    + escapar(recomendacao.getDescricao()), larguraTexto - 16), 12.5f, Font.PLAIN,
                    RotuloTema.Estilo.TEXTO), BorderLayout.CENTER);
            adicionar(caixa);
        }

        add(Box.createVerticalStrut(10));
        JPanel rodape = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        rodape.setOpaque(false);
        if (!alerta.isLido() && aoMarcarLido != null) {
            JButton marcar = Estilos.botaoSecundario("Marcar como lido", Icone.Tipo.CHECK);
            marcar.setFont(Tema.fonte(12f, Font.PLAIN));
            marcar.setMargin(new Insets(4, 10, 4, 10));
            marcar.addActionListener(e -> {
                marcar.setEnabled(false);
                aoMarcarLido.accept(alerta);
            });
            rodape.add(marcar);
        } else {
            RotuloTema lido = RotuloTema.secundario("Lido", 12f);
            lido.setIcon(new Icone(Icone.Tipo.CHECK, 14, Tema.SUCESSO));
            rodape.add(lido);
        }
        adicionar(rodape);

        setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    private void adicionar(JComponent componente) {
        componente.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(componente);
    }

    /** Envolve texto (já escapado) num HTML com largura fixa, para o JLabel quebrar linhas. */
    private static String html(String htmlSeguro, int largura) {
        return Tema.inicioHtml(largura) + htmlSeguro + "</div></html>";
    }

    private static String escapar(String texto) {
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
