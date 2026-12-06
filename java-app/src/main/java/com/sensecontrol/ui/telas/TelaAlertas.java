package com.sensecontrol.ui.telas;

import com.sensecontrol.modelo.Alerta;
import com.sensecontrol.modelo.Recomendacao;
import com.sensecontrol.repositorio.AlertaRepositorio;
import com.sensecontrol.repositorio.RecomendacaoRepositorio;
import com.sensecontrol.ui.componentes.CardAlerta;
import com.sensecontrol.ui.componentes.Estilos;
import com.sensecontrol.ui.componentes.Icone;
import com.sensecontrol.ui.componentes.PainelArredondado;
import com.sensecontrol.ui.componentes.RotuloTema;
import com.sensecontrol.ui.componentes.Secao;
import com.sensecontrol.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Tela "Alertas": histórico completo de alertas com as recomendações, filtro
 * "somente não lidos" e ações de marcar como lido (um ou todos).
 */
public class TelaAlertas extends JPanel {

    private static final int LIMITE_ALERTAS = 100;

    private final AlertaRepositorio alertaRepositorio = new AlertaRepositorio();
    private final RecomendacaoRepositorio recomendacaoRepositorio = new RecomendacaoRepositorio();
    private final JCheckBox somenteNaoLidos = new JCheckBox("Somente não lidos");
    private final JButton botaoMarcarTodos = Estilos.botaoSecundario("Marcar todos como lidos", Icone.Tipo.CHECK);
    private final RotuloTema resumo = RotuloTema.secundario(" ", 12.5f);
    private final JPanel lista = new JPanel();
    private final Consumer<Alerta> aoMarcarLido;
    private final Runnable aoAlterar;

    /**
     * @param aoMarcarLido marca um alerta como lido (a TelaPrincipal grava e atualiza as telas)
     * @param aoAlterar    avisa a TelaPrincipal que alertas mudaram (atualiza o contador do menu)
     */
    public TelaAlertas(Consumer<Alerta> aoMarcarLido, Runnable aoAlterar) {
        super(new BorderLayout(0, 16));
        this.aoMarcarLido = aoMarcarLido;
        this.aoAlterar = aoAlterar;
        setOpaque(false);

        PainelArredondado barra = new PainelArredondado(new BorderLayout());
        barra.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        esquerda.setOpaque(false);
        somenteNaoLidos.setOpaque(false);
        esquerda.add(somenteNaoLidos);
        esquerda.add(resumo);
        barra.add(esquerda, BorderLayout.CENTER);
        barra.add(botaoMarcarTodos, BorderLayout.EAST);
        add(barra, BorderLayout.NORTH);

        lista.setOpaque(false);
        lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
        JPanel envoltorio = new JPanel(new BorderLayout());
        envoltorio.setOpaque(false);
        envoltorio.add(lista, BorderLayout.NORTH);
        add(Secao.rolagem(envoltorio), BorderLayout.CENTER);

        somenteNaoLidos.addActionListener(e -> carregar());
        botaoMarcarTodos.addActionListener(e -> marcarTodos());
    }

    private record Resultado(List<Alerta> alertas, Map<String, Recomendacao> recomendacoes) {
    }

    public void carregar() {
        boolean apenasNaoLidos = somenteNaoLidos.isSelected();
        resumo.setText("Carregando...");
        new SwingWorker<Resultado, Void>() {
            @Override
            protected Resultado doInBackground() {
                List<Alerta> alertas = alertaRepositorio.listar(apenasNaoLidos, LIMITE_ALERTAS);
                List<String> ids = new ArrayList<>();
                for (Alerta alerta : alertas) {
                    ids.add(alerta.getId());
                }
                return new Resultado(alertas, recomendacaoRepositorio.buscarPorAlertas(ids));
            }

            @Override
            protected void done() {
                try {
                    exibir(get());
                } catch (Exception e) {
                    resumo.setText("Erro ao consultar o MongoDB: " + TelaLeituras.causa(e));
                    resumo.setCorFixa(Tema.PERIGO);
                }
            }
        }.execute();
    }

    private void exibir(Resultado resultado) {
        resumo.setCorFixa(null);
        long naoLidos = resultado.alertas().stream().filter(a -> !a.isLido()).count();
        resumo.setText(resultado.alertas().size() + " alertas exibidos · " + naoLidos + " não lidos");
        botaoMarcarTodos.setEnabled(naoLidos > 0);

        lista.removeAll();
        if (resultado.alertas().isEmpty()) {
            RotuloTema vazio = RotuloTema.secundario("Nenhum alerta para exibir.", 14f);
            vazio.setIcon(new Icone(Icone.Tipo.CHECK, 20, Tema.SUCESSO));
            vazio.setBorder(BorderFactory.createEmptyBorder(20, 8, 0, 0));
            vazio.setAlignmentX(Component.LEFT_ALIGNMENT);
            lista.add(vazio);
        } else {
            for (Alerta alerta : resultado.alertas()) {
                lista.add(new CardAlerta(alerta, resultado.recomendacoes().get(alerta.getId()), 640, aoMarcarLido));
                lista.add(Box.createVerticalStrut(12));
            }
        }
        lista.revalidate();
        lista.repaint();
    }

    private void marcarTodos() {
        botaoMarcarTodos.setEnabled(false);
        new SwingWorker<Long, Void>() {
            @Override
            protected Long doInBackground() {
                return alertaRepositorio.marcarTodosComoLidos();
            }

            @Override
            protected void done() {
                carregar();
                aoAlterar.run();
            }
        }.execute();
    }
}
