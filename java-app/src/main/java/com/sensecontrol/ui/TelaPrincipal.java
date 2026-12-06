package com.sensecontrol.ui;

import com.sensecontrol.conexao.ConexaoMongoDB;
import com.sensecontrol.modelo.Alerta;
import com.sensecontrol.modelo.ConsumoDiario;
import com.sensecontrol.modelo.Leitura;
import com.sensecontrol.modelo.Recomendacao;
import com.sensecontrol.modelo.Sensor;
import com.sensecontrol.repositorio.AlertaRepositorio;
import com.sensecontrol.repositorio.ConsumoDiarioRepositorio;
import com.sensecontrol.repositorio.LeituraRepositorio;
import com.sensecontrol.regras.DetectorDesperdicio;
import com.sensecontrol.repositorio.RecomendacaoRepositorio;
import com.sensecontrol.simulador.SimuladorSensores;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

/**
 * Janela principal da aplicação (Etapas 1-6 integradas): mostra o status da
 * conexão, os tiles e o histórico de consumo de água/energia, os alertas e
 * recomendações gerados, e os controles do simulador de sensores.
 *
 * Mesma ideia do dashboard React antigo (consumo atual + histórico,
 * atualizando por polling) - só que a atualização periódica aqui é feita
 * por um javax.swing.Timer chamando o banco numa thread de fundo
 * (SwingWorker), em vez de fetch() no navegador.
 */
public class TelaPrincipal extends JFrame {

    private static final int INTERVALO_ATUALIZACAO_MS = 5000;
    private static final int DIAS_HISTORICO = 7;
    /** Mesmo fuso assumido em ConsumoDiarioRepositorio - evita um dia "hoje" diferente entre os dois. */
    private static final ZoneId FUSO_HORARIO = ZoneId.of("America/Sao_Paulo");

    private static final Color COR_AGUA = new Color(0x2F, 0x8F, 0xD6);
    private static final Color COR_ENERGIA = new Color(0xE8, 0xA3, 0x3D);

    private final LeituraRepositorio leituraRepositorio = new LeituraRepositorio();
    private final ConsumoDiarioRepositorio consumoDiarioRepositorio = new ConsumoDiarioRepositorio();
    private final AlertaRepositorio alertaRepositorio = new AlertaRepositorio();
    private final RecomendacaoRepositorio recomendacaoRepositorio = new RecomendacaoRepositorio();
    private final SimuladorSensores simuladorSensores = new SimuladorSensores();

    private final JLabel statusLabel = new JLabel();
    private final ConsumoTilePanel tileAgua = new ConsumoTilePanel(Sensor.AGUA, COR_AGUA);
    private final ConsumoTilePanel tileEnergia = new ConsumoTilePanel(Sensor.ENERGIA, COR_ENERGIA);
    private final HistoricoPanel chartAgua = new HistoricoPanel(COR_AGUA);
    private final HistoricoPanel chartEnergia = new HistoricoPanel(COR_ENERGIA);
    private final PainelAlertas painelAlertas = new PainelAlertas();

    private final JButton botaoSimulador = new JButton("Iniciar simulação");
    private final JCheckBox checkboxAnomalia = new JCheckBox("Simular vazamento de água");
    private final JButton botaoLimpar = new JButton("Limpar dados de hoje");

    private final Timer timerAtualizacao = new Timer(INTERVALO_ATUALIZACAO_MS, e -> atualizarDadosEmBackground());

    public TelaPrincipal() {
        super("SenseControl - Java");
        montarLayout();
        definirStatus("Conectando ao MongoDB...", Color.GRAY);
        testarConexaoInicial();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                simuladorSensores.parar();
                timerAtualizacao.stop();
            }
        });
    }

    private void montarLayout() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(980, 680);
        setMinimumSize(new Dimension(760, 560));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(14, 14));
        ((JComponent) getContentPane()).setBorder(BorderFactory.createEmptyBorder(4, 4, 10, 10));

        // Título e status em linhas separadas (empilhados), de propósito: um JLabel de status
        // com mensagem de erro longa (ex.: "configure SENSECONTROL_MONGO_URI...") não quebra
        // linha sozinho, e colocá-lo ao lado do título na mesma linha (BorderLayout.WEST/EAST)
        // fazia as duas sobreporem quando o texto era maior que o espaço disponível.
        JPanel topo = new JPanel();
        topo.setLayout(new BoxLayout(topo, BoxLayout.Y_AXIS));
        topo.setBorder(BorderFactory.createEmptyBorder(8, 12, 0, 12));

        JLabel titulo = new JLabel("SenseControl");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 20f));
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        topo.add(titulo);
        topo.add(Box.createVerticalStrut(4));
        topo.add(statusLabel);
        add(topo, BorderLayout.NORTH);

        tileAgua.definirLimiteDiario(DetectorDesperdicio.LIMITE_AGUA_LITROS_POR_DIA);

        JPanel grade = new JPanel(new GridLayout(2, 2, 16, 16));
        grade.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 8));
        grade.add(tileAgua);
        grade.add(tileEnergia);
        grade.add(envolverComTitulo(chartAgua, "Histórico diário - água"));
        grade.add(envolverComTitulo(chartEnergia, "Histórico diário - energia"));
        add(grade, BorderLayout.CENTER);

        add(painelAlertas, BorderLayout.EAST);

        JPanel controles = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 10));
        controles.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0, 0, 0, 25)),
                BorderFactory.createEmptyBorder(6, 12, 8, 12)));
        botaoSimulador.addActionListener(e -> alternarSimulador());
        checkboxAnomalia.addActionListener(e -> simuladorSensores.alternarModoAnomalia(checkboxAnomalia.isSelected()));
        controles.add(botaoSimulador);
        controles.add(checkboxAnomalia);

        botaoLimpar.setToolTipText("Apaga leituras, alertas e recomendações de hoje para recomeçar a demonstração do zero");
        botaoLimpar.addActionListener(e -> limparDadosDeHoje());
        controles.add(botaoLimpar);
        add(controles, BorderLayout.SOUTH);
    }

    /**
     * Define o texto/cor do status, com quebra de linha forçada via HTML - mensagens de erro
     * do driver do MongoDB podem ser bem longas (ex.: IP não liberado no Network Access) e um
     * JLabel comum não quebra linha sozinho, só estoura a largura (foi exatamente isso que
     * sobrepôs o título "SenseControl" na primeira versão desta tela).
     */
    private void definirStatus(String texto, Color cor) {
        String textoEscapado = texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        statusLabel.setText("<html><div style='width:820px;'>" + textoEscapado + "</div></html>");
        statusLabel.setForeground(cor);
    }

    private JPanel envolverComTitulo(JComponent componente, String titulo) {
        JPanel painel = new JPanel(new BorderLayout());
        painel.setBorder(BorderFactory.createTitledBorder(titulo));
        painel.add(componente, BorderLayout.CENTER);
        return painel;
    }

    private void alternarSimulador() {
        if (simuladorSensores.estaRodando()) {
            simuladorSensores.parar();
            botaoSimulador.setText("Iniciar simulação");
        } else {
            simuladorSensores.iniciar();
            botaoSimulador.setText("Parar simulação");
        }
    }

    /**
     * Recomeça a demonstração do zero: para o simulador, desliga o vazamento e apaga do
     * MongoDB as leituras, alertas e recomendações de hoje (dias anteriores ficam intactos).
     * Necessário porque o detector só gera um alerta por dia - sem isso, uma segunda
     * demonstração no mesmo dia não mostraria o alerta aparecendo.
     */
    private void limparDadosDeHoje() {
        int resposta = JOptionPane.showConfirmDialog(this,
                "Apagar todas as leituras, alertas e recomendações de HOJE no MongoDB?\n"
                        + "Os dados de dias anteriores não são afetados.",
                "Limpar dados de hoje", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (resposta != JOptionPane.YES_OPTION) {
            return;
        }

        simuladorSensores.parar();
        simuladorSensores.alternarModoAnomalia(false);
        botaoSimulador.setText("Iniciar simulação");
        checkboxAnomalia.setSelected(false);
        botaoLimpar.setEnabled(false);
        definirStatus("Limpando dados de hoje...", Color.GRAY);

        new SwingWorker<Long, Void>() {
            @Override
            protected Long doInBackground() {
                LocalDate hoje = LocalDate.now(FUSO_HORARIO);
                return leituraRepositorio.excluirDoDia(hoje)
                        + alertaRepositorio.excluirCriadosHoje()
                        + recomendacaoRepositorio.excluirCriadasHoje();
            }

            @Override
            protected void done() {
                botaoLimpar.setEnabled(true);
                try {
                    long apagados = get();
                    definirStatus("Dados de hoje apagados (%d documentos). Conectado ao MongoDB".formatted(apagados),
                            new Color(0x1E7A34));
                    atualizarDadosEmBackground();
                } catch (Exception e) {
                    definirStatus("Erro ao limpar dados: " + e.getMessage(), new Color(0xB3261E));
                }
            }
        }.execute();
    }

    private void testarConexaoInicial() {
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return ConexaoMongoDB.testarConexao();
            }

            @Override
            protected void done() {
                String erro;
                try {
                    erro = get();
                } catch (Exception e) {
                    erro = e.getMessage();
                }

                if (erro == null) {
                    definirStatus("Conectado ao MongoDB", new Color(0x1E7A34));
                    timerAtualizacao.start();
                    atualizarDadosEmBackground();
                } else {
                    definirStatus("Falha ao conectar: " + erro, new Color(0xB3261E));
                }
            }
        }.execute();
    }

    /** Resultado de uma rodada de atualização, calculado fora da EDT. */
    private record DadosTela(
            double consumoAguaHoje, Optional<Leitura> ultimaAgua, List<ConsumoDiario> historicoAgua,
            double consumoEnergiaHoje, Optional<Leitura> ultimaEnergia, List<ConsumoDiario> historicoEnergia,
            List<Alerta> alertas, List<Recomendacao> recomendacoes) {
    }

    private void atualizarDadosEmBackground() {
        new SwingWorker<DadosTela, Void>() {
            @Override
            protected DadosTela doInBackground() {
                LocalDate hoje = LocalDate.now(FUSO_HORARIO);
                return new DadosTela(
                        consumoDiarioRepositorio.consumoDoDia(Sensor.AGUA.getId(), hoje),
                        leituraRepositorio.buscarUltima(Sensor.AGUA.getId()),
                        consumoDiarioRepositorio.historicoDiario(Sensor.AGUA.getId(), DIAS_HISTORICO),
                        consumoDiarioRepositorio.consumoDoDia(Sensor.ENERGIA.getId(), hoje),
                        leituraRepositorio.buscarUltima(Sensor.ENERGIA.getId()),
                        consumoDiarioRepositorio.historicoDiario(Sensor.ENERGIA.getId(), DIAS_HISTORICO),
                        alertaRepositorio.listarRecentes(10),
                        recomendacaoRepositorio.listarRecentes(10));
            }

            @Override
            protected void done() {
                try {
                    DadosTela dados = get();
                    tileAgua.atualizar(dados.consumoAguaHoje(), dados.ultimaAgua());
                    tileEnergia.atualizar(dados.consumoEnergiaHoje(), dados.ultimaEnergia());
                    chartAgua.atualizar(dados.historicoAgua(), Sensor.AGUA.getUnidadeMedida());
                    chartEnergia.atualizar(dados.historicoEnergia(), Sensor.ENERGIA.getUnidadeMedida());
                    painelAlertas.atualizar(dados.alertas(), dados.recomendacoes());

                    definirStatus("Conectado ao MongoDB", new Color(0x1E7A34));
                } catch (Exception e) {
                    tileAgua.exibirErro("Erro ao consultar o banco");
                    tileEnergia.exibirErro("Erro ao consultar o banco");
                    definirStatus("Erro ao atualizar: " + e.getMessage(), new Color(0xB3261E));
                }
            }
        }.execute();
    }
}
