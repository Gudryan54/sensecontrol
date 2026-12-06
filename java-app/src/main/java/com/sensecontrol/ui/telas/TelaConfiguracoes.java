package com.sensecontrol.ui.telas;

import com.sensecontrol.config.ConfiguracaoSistema;
import com.sensecontrol.modelo.Configuracao;
import com.sensecontrol.repositorio.AlertaRepositorio;
import com.sensecontrol.repositorio.ConfiguracaoRepositorio;
import com.sensecontrol.repositorio.LeituraRepositorio;
import com.sensecontrol.repositorio.RecomendacaoRepositorio;
import com.sensecontrol.simulador.GeradorHistoricoDemo;
import com.sensecontrol.ui.componentes.Estilos;
import com.sensecontrol.ui.componentes.Icone;
import com.sensecontrol.ui.componentes.PainelArredondado;
import com.sensecontrol.ui.componentes.RotuloTema;
import com.sensecontrol.ui.componentes.Secao;
import com.sensecontrol.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.function.Supplier;

/**
 * Tela "Configurações": limites que disparam alertas, tarifas da estimativa
 * de custo (salvos no MongoDB, coleção "configuracoes") e ações sobre os
 * dados de demonstração.
 */
public class TelaConfiguracoes extends JPanel {

    private static final ZoneId FUSO_HORARIO = ZoneId.of("America/Sao_Paulo");
    private static final int DIAS_HISTORICO_DEMO = 6;
    private static final int LARGURA_MAXIMA = 780;

    private final ConfiguracaoRepositorio configuracaoRepositorio = new ConfiguracaoRepositorio();
    private final LeituraRepositorio leituraRepositorio = new LeituraRepositorio();
    private final AlertaRepositorio alertaRepositorio = new AlertaRepositorio();
    private final RecomendacaoRepositorio recomendacaoRepositorio = new RecomendacaoRepositorio();

    private final JSpinner limiteAgua = spinner(40.0, 1.0, 100000.0, 1.0, "#,##0");
    private final JSpinner limiteEnergia = spinner(500.0, 1.0, 1000000.0, 10.0, "#,##0");
    private final JSpinner tarifaAgua = spinner(12.0, 0.0, 1000.0, 0.10, "#,##0.00");
    private final JSpinner tarifaEnergia = spinner(0.90, 0.0, 100.0, 0.01, "#,##0.00");
    private final JButton botaoSalvar = Estilos.botaoPrimario("Salvar configurações", Icone.Tipo.CHECK);
    private final RotuloTema statusSalvar = RotuloTema.secundario(" ", 12.5f);
    private final RotuloTema statusDados = RotuloTema.secundario(" ", 12.5f);
    private final Runnable aoAlterarDados;

    /** @param aoAlterarDados avisa a TelaPrincipal para recarregar o Painel */
    public TelaConfiguracoes(Runnable aoAlterarDados) {
        super(new BorderLayout());
        this.aoAlterarDados = aoAlterarDados;
        setOpaque(false);

        JPanel coluna = new JPanel();
        coluna.setOpaque(false);
        coluna.setLayout(new BoxLayout(coluna, BoxLayout.Y_AXIS));

        coluna.add(card("Limites para alertas",
                "Quando o consumo do dia passa do limite, o sistema gera um alerta e uma recomendação.",
                formulario(
                        "Limite diário de água", limiteAgua, "litros por dia",
                        "Limite diário de energia", limiteEnergia, "Wh por dia")));
        coluna.add(Box.createVerticalStrut(16));

        coluna.add(card("Tarifas para estimativa de custo",
                "Valores de referência - ajuste conforme a conta da sua concessionária.",
                formulario(
                        "Tarifa de água", tarifaAgua, "R$ por m³ (1 m³ = 1.000 litros)",
                        "Tarifa de energia", tarifaEnergia, "R$ por kWh (1 kWh = 1.000 Wh)")));
        coluna.add(Box.createVerticalStrut(12));

        JPanel acoesSalvar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        acoesSalvar.setOpaque(false);
        acoesSalvar.add(botaoSalvar);
        acoesSalvar.add(Box.createHorizontalStrut(14));
        acoesSalvar.add(statusSalvar);
        alinhar(acoesSalvar);
        coluna.add(acoesSalvar);
        coluna.add(Box.createVerticalStrut(24));

        JButton gerarHistorico = Estilos.botaoSecundario("Gerar histórico dos últimos " + DIAS_HISTORICO_DEMO + " dias",
                Icone.Tipo.BANCO);
        JButton apagarTudo = Estilos.botaoPerigo("Apagar todos os dados", Icone.Tipo.LIXEIRA);
        JPanel acoesDados = new JPanel();
        acoesDados.setOpaque(false);
        acoesDados.setLayout(new BoxLayout(acoesDados, BoxLayout.Y_AXIS));
        JPanel botoesDados = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        botoesDados.setOpaque(false);
        botoesDados.add(gerarHistorico);
        botoesDados.add(Box.createHorizontalStrut(10));
        botoesDados.add(apagarTudo);
        alinhar(botoesDados);
        acoesDados.add(botoesDados);
        acoesDados.add(Box.createVerticalStrut(10));
        alinhar(statusDados);
        acoesDados.add(statusDados);
        coluna.add(card("Dados de demonstração",
                "Preenche o histórico com leituras simuladas dos dias anteriores, ou zera o banco.",
                acoesDados));

        JPanel envoltorio = new JPanel(new BorderLayout());
        envoltorio.setOpaque(false);
        envoltorio.add(coluna, BorderLayout.NORTH);
        add(Secao.rolagem(envoltorio), BorderLayout.CENTER);

        botaoSalvar.addActionListener(e -> salvar());
        gerarHistorico.addActionListener(e -> gerarHistoricoDemo());
        apagarTudo.addActionListener(e -> apagarTudo());
    }

    /** Preenche os campos com a configuração em uso. */
    public void preencher(Configuracao configuracao) {
        limiteAgua.setValue(configuracao.limiteAguaLitrosDia());
        limiteEnergia.setValue(configuracao.limiteEnergiaWhDia());
        tarifaAgua.setValue(configuracao.tarifaAguaReaisM3());
        tarifaEnergia.setValue(configuracao.tarifaEnergiaReaisKwh());
        statusSalvar.setText(" ");
    }

    private void salvar() {
        try {
            limiteAgua.commitEdit();
            limiteEnergia.commitEdit();
            tarifaAgua.commitEdit();
            tarifaEnergia.commitEdit();
        } catch (java.text.ParseException e) {
            mostrarStatus(statusSalvar, "Valor inválido: confira os campos.", true);
            return;
        }
        Configuracao nova = new Configuracao(valor(limiteAgua), valor(limiteEnergia), valor(tarifaAgua), valor(tarifaEnergia));
        executar(statusSalvar, "Salvando no MongoDB...", () -> {
            configuracaoRepositorio.salvar(nova);
            ConfiguracaoSistema.definir(nova);
            return "Configurações salvas no MongoDB (coleção \"configuracoes\").";
        });
    }

    private void gerarHistoricoDemo() {
        int resposta = JOptionPane.showConfirmDialog(this,
                "Gerar leituras de demonstração para os últimos " + DIAS_HISTORICO_DEMO + " dias?\n"
                        + "As leituras que já existirem nesses dias serão substituídas. Hoje não é alterado.",
                "Gerar histórico", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (resposta != JOptionPane.YES_OPTION) {
            return;
        }
        executar(statusDados, "Gerando histórico...", () -> {
            LocalDate hoje = LocalDate.now(FUSO_HORARIO);
            leituraRepositorio.excluirDoPeriodo(hoje.minusDays(DIAS_HISTORICO_DEMO), hoje);
            var leituras = GeradorHistoricoDemo.gerar(hoje, DIAS_HISTORICO_DEMO, System.nanoTime());
            leituraRepositorio.inserirVarias(leituras);
            return leituras.size() + " leituras de demonstração gravadas (insertMany).";
        });
    }

    private void apagarTudo() {
        int resposta = JOptionPane.showConfirmDialog(this,
                "Apagar TODAS as leituras, alertas e recomendações do MongoDB?\n"
                        + "Essa ação não pode ser desfeita. As configurações são mantidas.",
                "Apagar todos os dados", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (resposta != JOptionPane.YES_OPTION) {
            return;
        }
        executar(statusDados, "Apagando...", () -> {
            long total = leituraRepositorio.excluirTodas()
                    + alertaRepositorio.excluirTodos()
                    + recomendacaoRepositorio.excluirTodas();
            return total + " documentos apagados.";
        });
    }

    /** Roda uma operação de banco fora da thread da interface e mostra o resultado no rótulo. */
    private void executar(RotuloTema status, String mensagemEmAndamento, Supplier<String> operacao) {
        mostrarStatus(status, mensagemEmAndamento, false);
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return operacao.get();
            }

            @Override
            protected void done() {
                try {
                    mostrarStatus(status, get(), false);
                    aoAlterarDados.run();
                } catch (Exception e) {
                    mostrarStatus(status, "Erro: " + TelaLeituras.causa(e), true);
                }
            }
        }.execute();
    }

    private static void mostrarStatus(RotuloTema rotulo, String texto, boolean erro) {
        rotulo.setText(texto);
        rotulo.setCorFixa(erro ? Tema.PERIGO : null);
    }

    private static double valor(JSpinner spinner) {
        return ((Number) spinner.getValue()).doubleValue();
    }

    private static JSpinner spinner(double inicial, double minimo, double maximo, double passo, String formato) {
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(inicial, minimo, maximo, passo));
        JSpinner.NumberEditor editor = new JSpinner.NumberEditor(spinner, formato);
        editor.getFormat().setDecimalFormatSymbols(java.text.DecimalFormatSymbols.getInstance(Tema.PT_BR));
        spinner.setEditor(editor);
        spinner.setPreferredSize(new Dimension(140, 34));
        return spinner;
    }

    private static PainelArredondado card(String titulo, String descricao, JComponent conteudo) {
        PainelArredondado card = new PainelArredondado(new BorderLayout(0, 14));
        card.setBorder(BorderFactory.createEmptyBorder(18, 20, 20, 20));
        card.add(Secao.cabecalho(titulo, descricao), BorderLayout.NORTH);
        card.add(conteudo, BorderLayout.CENTER);
        alinhar(card);
        card.setMaximumSize(new Dimension(LARGURA_MAXIMA, Integer.MAX_VALUE));
        return card;
    }

    /** Duas linhas "rótulo | campo | unidade". */
    private static JPanel formulario(String rotulo1, JSpinner campo1, String unidade1,
                                     String rotulo2, JSpinner campo2, String unidade2) {
        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 0, 4, 14);
        adicionarLinha(formulario, c, 0, rotulo1, campo1, unidade1);
        adicionarLinha(formulario, c, 1, rotulo2, campo2, unidade2);
        return formulario;
    }

    private static void adicionarLinha(JPanel formulario, GridBagConstraints c, int linha,
                                       String rotulo, JSpinner campo, String unidade) {
        c.gridy = linha;
        c.gridx = 0;
        c.weightx = 0;
        RotuloTema texto = new RotuloTema(rotulo, 13.5f, Font.PLAIN, RotuloTema.Estilo.TEXTO);
        texto.setPreferredSize(new Dimension(190, 30));
        formulario.add(texto, c);
        c.gridx = 1;
        formulario.add(campo, c);
        c.gridx = 2;
        c.weightx = 1;
        formulario.add(RotuloTema.secundario(unidade, 12.5f), c);
    }

    private static void alinhar(JComponent componente) {
        componente.setAlignmentX(Component.LEFT_ALIGNMENT);
    }
}
