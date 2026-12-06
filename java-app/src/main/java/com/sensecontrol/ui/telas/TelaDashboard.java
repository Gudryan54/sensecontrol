package com.sensecontrol.ui.telas;

import com.sensecontrol.modelo.Alerta;
import com.sensecontrol.modelo.Configuracao;
import com.sensecontrol.regras.CalculadoraCusto;
import com.sensecontrol.servico.DadosDashboard;
import com.sensecontrol.ui.componentes.CardAlerta;
import com.sensecontrol.ui.componentes.CardKpi;
import com.sensecontrol.ui.componentes.GraficoBarras;
import com.sensecontrol.ui.componentes.GraficoLinha;
import com.sensecontrol.ui.componentes.Icone;
import com.sensecontrol.ui.componentes.PainelArredondado;
import com.sensecontrol.ui.componentes.RotuloTema;
import com.sensecontrol.ui.componentes.Secao;
import com.sensecontrol.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;

import java.util.function.Consumer;

/**
 * Tela principal (Painel): indicadores do dia, gráficos em tempo real,
 * histórico dos últimos dias e alertas recentes. Só desenha - quem busca os
 * dados no MongoDB é o DashboardServico, chamado pela TelaPrincipal.
 */
public class TelaDashboard extends JPanel {

    private static final int LARGURA_COLUNA_ALERTAS = 330;

    private final CardKpi cardAgua = new CardKpi("Água hoje", Icone.Tipo.GOTA, Tema.AGUA, true);
    private final CardKpi cardEnergia = new CardKpi("Energia hoje", Icone.Tipo.RAIO, Tema.ENERGIA, true);
    private final CardKpi cardCusto = new CardKpi("Custo estimado hoje", Icone.Tipo.DINHEIRO, Tema.CUSTO, false);
    private final CardKpi cardAlertas = new CardKpi("Alertas não lidos", Icone.Tipo.SINO, Tema.PERIGO, false);

    private final GraficoLinha linhaAgua = new GraficoLinha(Tema.AGUA, "litros");
    private final GraficoLinha linhaEnergia = new GraficoLinha(Tema.ENERGIA, "Wh");
    private final GraficoBarras barrasAgua = new GraficoBarras(Tema.AGUA, "litros");
    private final GraficoBarras barrasEnergia = new GraficoBarras(Tema.ENERGIA, "Wh");

    private final JPanel listaAlertas = new JPanel();
    private final Consumer<Alerta> aoMarcarLido;
    /** Evita recriar os cards de alerta a cada atualização quando nada mudou. */
    private String assinaturaAlertas = null;

    public TelaDashboard(Consumer<Alerta> aoMarcarLido) {
        super(new BorderLayout());
        this.aoMarcarLido = aoMarcarLido;
        setOpaque(false);

        JPanel cards = linha(4, cardAgua, cardEnergia, cardCusto, cardAlertas);
        cards.setBorder(BorderFactory.createEmptyBorder(0, 0, 16, 0));
        add(cards, BorderLayout.NORTH);

        JPanel graficos = new JPanel(new GridLayout(2, 1, 0, 16));
        graficos.setOpaque(false);
        graficos.add(linha(2,
                Secao.criar("Água em tempo real", "Últimas 30 leituras (litros por leitura)", linhaAgua),
                Secao.criar("Energia em tempo real", "Últimas 30 leituras (Wh por leitura)", linhaEnergia)));
        graficos.add(linha(2,
                Secao.criar("Água nos últimos 7 dias", "Consumo diário em litros", barrasAgua),
                Secao.criar("Energia nos últimos 7 dias", "Consumo diário em Wh", barrasEnergia)));

        JPanel centro = new JPanel(new BorderLayout(16, 0));
        centro.setOpaque(false);
        centro.add(graficos, BorderLayout.CENTER);
        centro.add(montarColunaAlertas(), BorderLayout.EAST);
        add(centro, BorderLayout.CENTER);

        cardAgua.atualizar("--", "Carregando...", 0, false);
        cardEnergia.atualizar("--", "Carregando...", 0, false);
        cardCusto.atualizar("--", "Carregando...", 0, false);
        cardAlertas.atualizar("--", "Carregando...", 0, false);
    }

    private static JPanel linha(int colunas, JComponent... componentes) {
        JPanel linha = new JPanel(new GridLayout(1, colunas, 16, 0));
        linha.setOpaque(false);
        for (JComponent componente : componentes) {
            linha.add(componente);
        }
        return linha;
    }

    private JComponent montarColunaAlertas() {
        PainelArredondado coluna = new PainelArredondado(new BorderLayout(0, 12));
        coluna.setPreferredSize(new Dimension(LARGURA_COLUNA_ALERTAS, 100));
        coluna.add(Secao.cabecalho("Alertas recentes", "Detecção automática de desperdício"), BorderLayout.NORTH);

        listaAlertas.setOpaque(false);
        listaAlertas.setLayout(new BoxLayout(listaAlertas, BoxLayout.Y_AXIS));
        JPanel envoltorio = new JPanel(new BorderLayout());
        envoltorio.setOpaque(false);
        envoltorio.add(listaAlertas, BorderLayout.NORTH);
        coluna.add(Secao.rolagem(envoltorio), BorderLayout.CENTER);
        return coluna;
    }

    public void atualizar(DadosDashboard dados, Configuracao configuracao) {
        double aguaHoje = dados.aguaHoje();
        double energiaHoje = dados.energiaHoje();
        double limiteAgua = configuracao.limiteAguaLitrosDia();
        double limiteEnergia = configuracao.limiteEnergiaWhDia();

        boolean aguaAcima = aguaHoje > limiteAgua;
        cardAgua.atualizar(Tema.numero(aguaHoje, 1) + " L",
                aguaAcima ? "Acima do limite diário (" + Tema.numero(limiteAgua, 0) + " L)"
                        : percentual(aguaHoje, limiteAgua) + " do limite diário (" + Tema.numero(limiteAgua, 0) + " L)",
                aguaHoje / limiteAgua, aguaAcima);

        boolean energiaAcima = energiaHoje > limiteEnergia;
        cardEnergia.atualizar(Tema.numero(energiaHoje, 0) + " Wh",
                energiaAcima ? "Acima do limite diário (" + Tema.numero(limiteEnergia, 0) + " Wh)"
                        : percentual(energiaHoje, limiteEnergia) + " do limite diário (" + Tema.numero(limiteEnergia, 0) + " Wh)",
                energiaHoje / limiteEnergia, energiaAcima);

        double custoAgua = CalculadoraCusto.custoAgua(aguaHoje, configuracao.tarifaAguaReaisM3());
        double custoEnergia = CalculadoraCusto.custoEnergia(energiaHoje, configuracao.tarifaEnergiaReaisKwh());
        cardCusto.atualizar(Tema.moeda(custoAgua + custoEnergia),
                "Água " + Tema.moeda(custoAgua) + "  ·  Energia " + Tema.moeda(custoEnergia), 0, false);

        long naoLidos = dados.alertasNaoLidos();
        cardAlertas.atualizar(String.valueOf(naoLidos),
                (naoLidos == 0) ? "Tudo sob controle" : "Veja as recomendações", 0, naoLidos > 0);

        linhaAgua.atualizar(dados.recentesAgua());
        linhaEnergia.atualizar(dados.recentesEnergia());
        barrasAgua.atualizar(dados.historicoAgua(), limiteAgua);
        barrasEnergia.atualizar(dados.historicoEnergia(), limiteEnergia);

        atualizarAlertas(dados);
    }

    private static String percentual(double valor, double limite) {
        return Tema.numero(limite <= 0 ? 0 : (valor / limite) * 100, 0) + "%";
    }

    private void atualizarAlertas(DadosDashboard dados) {
        StringBuilder assinatura = new StringBuilder(Tema.isEscuro() ? "escuro" : "claro");
        for (Alerta alerta : dados.alertasRecentes()) {
            assinatura.append('|').append(alerta.getId()).append(alerta.isLido());
        }
        if (assinatura.toString().equals(assinaturaAlertas)) {
            return;
        }
        assinaturaAlertas = assinatura.toString();

        listaAlertas.removeAll();
        if (dados.alertasRecentes().isEmpty()) {
            RotuloTema vazio = RotuloTema.secundario(Tema.inicioHtml(LARGURA_COLUNA_ALERTAS - 90) + "Nenhum alerta por enquanto. "
                    + "Ative <b>Simular vazamento</b> ou <b>Simular sobrecarga</b> para ver a detecção "
                    + "funcionando.</div></html>", 12.5f);
            vazio.setIcon(new Icone(Icone.Tipo.CHECK, 18, Tema.SUCESSO));
            vazio.setVerticalTextPosition(SwingConstants.TOP);
            vazio.setAlignmentX(Component.LEFT_ALIGNMENT);
            listaAlertas.add(vazio);
        } else {
            for (Alerta alerta : dados.alertasRecentes()) {
                listaAlertas.add(new CardAlerta(alerta, dados.recomendacoes().get(alerta.getId()),
                        LARGURA_COLUNA_ALERTAS - 110, aoMarcarLido));
                listaAlertas.add(Box.createVerticalStrut(10));
            }
        }
        listaAlertas.revalidate();
        listaAlertas.repaint();
    }

    /** Força recriar os cards de alerta (ex.: depois de trocar o tema). */
    public void invalidarAlertas() {
        assinaturaAlertas = null;
    }
}
