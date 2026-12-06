package com.sensecontrol.ui;

import com.sensecontrol.config.ConfiguracaoSistema;
import com.sensecontrol.conexao.ConexaoMongoDB;
import com.sensecontrol.modelo.Alerta;
import com.sensecontrol.modelo.Configuracao;
import com.sensecontrol.repositorio.AlertaRepositorio;
import com.sensecontrol.repositorio.ConfiguracaoRepositorio;
import com.sensecontrol.repositorio.LeituraRepositorio;
import com.sensecontrol.repositorio.RecomendacaoRepositorio;
import com.sensecontrol.servico.DadosDashboard;
import com.sensecontrol.servico.DashboardServico;
import com.sensecontrol.simulador.SimuladorSensores;
import com.sensecontrol.ui.componentes.BotaoAlternar;
import com.sensecontrol.ui.componentes.BotaoNavegacao;
import com.sensecontrol.ui.componentes.Estilos;
import com.sensecontrol.ui.componentes.Icone;
import com.sensecontrol.ui.componentes.Notificacao;
import com.sensecontrol.ui.componentes.PainelArredondado;
import com.sensecontrol.ui.componentes.PilulaStatus;
import com.sensecontrol.ui.componentes.RotuloTema;
import com.sensecontrol.ui.tema.Tema;
import com.sensecontrol.ui.telas.TelaAlertas;
import com.sensecontrol.ui.telas.TelaConfiguracoes;
import com.sensecontrol.ui.telas.TelaDashboard;
import com.sensecontrol.ui.telas.TelaLeituras;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Janela principal: menu lateral, cabeçalho com status da conexão, as quatro
 * telas (Painel, Leituras, Alertas, Configurações) e a barra de controle do
 * simulador.
 *
 * Também orquestra a atualização periódica: um javax.swing.Timer dispara a
 * cada 4 s uma consulta ao MongoDB numa thread de fundo (SwingWorker) - a
 * interface nunca trava esperando o banco - e entrega o resultado à tela.
 */
public class TelaPrincipal extends JFrame {

    private static final int INTERVALO_ATUALIZACAO_MS = SimuladorSensores.INTERVALO_SEGUNDOS * 1000;
    private static final int DIAS_HISTORICO = 7;
    private static final int PONTOS_TEMPO_REAL = 30;
    private static final int ALERTAS_NO_PAINEL = 6;
    private static final ZoneId FUSO_HORARIO = ZoneId.of("America/Sao_Paulo");

    private static final String PAINEL = "painel";
    private static final String LEITURAS = "leituras";
    private static final String ALERTAS = "alertas";
    private static final String CONFIGURACOES = "configuracoes";

    private final DashboardServico dashboardServico = new DashboardServico();
    private final LeituraRepositorio leituraRepositorio = new LeituraRepositorio();
    private final AlertaRepositorio alertaRepositorio = new AlertaRepositorio();
    private final RecomendacaoRepositorio recomendacaoRepositorio = new RecomendacaoRepositorio();
    private final ConfiguracaoRepositorio configuracaoRepositorio = new ConfiguracaoRepositorio();
    private final SimuladorSensores simuladorSensores = new SimuladorSensores();

    private final TelaDashboard telaDashboard = new TelaDashboard(this::marcarComoLido);
    private final TelaLeituras telaLeituras = new TelaLeituras();
    private final TelaAlertas telaAlertas = new TelaAlertas(this::marcarComoLido, this::atualizarDados);
    private final TelaConfiguracoes telaConfiguracoes = new TelaConfiguracoes(this::atualizarDados);

    private final CardLayout cartoes = new CardLayout();
    private final JPanel areaTelas = new JPanel(cartoes);
    private final Map<String, BotaoNavegacao> menu = new LinkedHashMap<>();
    private final RotuloTema tituloTela = RotuloTema.titulo(" ", 22f);
    private final RotuloTema subtituloTela = RotuloTema.secundario(" ", 13f);
    private final PilulaStatus statusConexao = new PilulaStatus();
    private final PilulaStatus statusSimulacao = new PilulaStatus();
    private final JButton botaoTema = Estilos.botaoSecundario(null, Icone.Tipo.LUA);

    private final JButton botaoSimulacao = Estilos.botaoPrimario("Iniciar simulação", Icone.Tipo.PLAY);
    private final BotaoAlternar botaoVazamento =
            Estilos.botaoAlternar("Simular vazamento de água", Icone.Tipo.GOTA, Tema.AGUA);
    private final BotaoAlternar botaoSobrecarga =
            Estilos.botaoAlternar("Simular sobrecarga de energia", Icone.Tipo.RAIO, Tema.ENERGIA);
    private final JButton botaoLimpar = Estilos.botaoPerigo("Limpar dados de hoje", Icone.Tipo.LIXEIRA);

    private final Timer timerAtualizacao = new Timer(INTERVALO_ATUALIZACAO_MS, e -> atualizarDados());
    private final AtomicBoolean atualizando = new AtomicBoolean(false);
    private volatile boolean conectado;
    /** Ids dos alertas já vistos - para notificar só os novos (null até a primeira carga). */
    private Set<String> alertasConhecidos;
    private String telaAtual = PAINEL;

    public TelaPrincipal() {
        super("SenseControl - Monitoramento de Água e Energia");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1360, 880);
        setMinimumSize(new Dimension(1180, 760));
        setLocationRelativeTo(null);
        setIconImage(criarIconeJanela());

        JPanel raiz = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(Tema.fundoApp());
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        setContentPane(raiz);
        raiz.add(montarMenuLateral(), BorderLayout.WEST);

        JPanel conteudo = new JPanel(new BorderLayout(0, 18));
        conteudo.setOpaque(false);
        conteudo.setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 26));
        conteudo.add(montarCabecalho(), BorderLayout.NORTH);

        areaTelas.setOpaque(false);
        areaTelas.add(telaDashboard, PAINEL);
        areaTelas.add(telaLeituras, LEITURAS);
        areaTelas.add(telaAlertas, ALERTAS);
        areaTelas.add(telaConfiguracoes, CONFIGURACOES);
        conteudo.add(areaTelas, BorderLayout.CENTER);
        conteudo.add(montarBarraControle(), BorderLayout.SOUTH);
        raiz.add(conteudo, BorderLayout.CENTER);

        navegar(PAINEL);
        statusConexao.setStatus("Conectando ao MongoDB...", Tema.NEUTRA);
        statusSimulacao.setStatus("Simulação parada", Tema.NEUTRA);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                simuladorSensores.parar();
                timerAtualizacao.stop();
            }
        });
    }

    /** Abre a janela e conecta ao MongoDB (separado do construtor para facilitar testes visuais). */
    public void iniciar() {
        setVisible(true);
        conectar();
    }

    // ------------------------------------------------------------------ montagem da tela

    private JComponent montarMenuLateral() {
        JPanel lateral = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(Tema.lateral());
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        lateral.setLayout(new BoxLayout(lateral, BoxLayout.Y_AXIS));
        lateral.setBorder(BorderFactory.createEmptyBorder(24, 14, 18, 14));
        lateral.setPreferredSize(new Dimension(236, 100));

        JPanel marca = new JPanel(new BorderLayout(10, 0));
        marca.setOpaque(false);
        marca.setAlignmentX(Component.LEFT_ALIGNMENT);
        marca.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        marca.add(new LogoMarca(), BorderLayout.WEST);
        JPanel nomes = new JPanel(new GridLayout(2, 1));
        nomes.setOpaque(false);
        JLabel nome = new JLabel("SenseControl");
        nome.setFont(Tema.fonte(18f, Font.BOLD));
        nome.setForeground(Color.WHITE);
        JLabel slogan = new JLabel("Água & Energia");
        slogan.setFont(Tema.fonte(12f, Font.PLAIN));
        slogan.setForeground(Tema.lateralTexto());
        nomes.add(nome);
        nomes.add(slogan);
        marca.add(nomes, BorderLayout.CENTER);
        lateral.add(marca);
        lateral.add(Box.createVerticalStrut(30));

        JLabel secao = new JLabel("MENU");
        secao.setFont(Tema.fonte(11f, Font.BOLD));
        secao.setForeground(new Color(0x64748B));
        secao.setBorder(BorderFactory.createEmptyBorder(0, 14, 8, 0));
        secao.setAlignmentX(Component.LEFT_ALIGNMENT);
        lateral.add(secao);

        adicionarItemMenu(lateral, PAINEL, "Painel", Icone.Tipo.PAINEL);
        adicionarItemMenu(lateral, LEITURAS, "Leituras", Icone.Tipo.LISTA);
        adicionarItemMenu(lateral, ALERTAS, "Alertas", Icone.Tipo.SINO);
        adicionarItemMenu(lateral, CONFIGURACOES, "Configurações", Icone.Tipo.CONFIG);

        lateral.add(Box.createVerticalGlue());

        JLabel banco = new JLabel("Java Swing + MongoDB", new Icone(Icone.Tipo.BANCO, 15, new Color(0x64748B)),
                SwingConstants.LEFT);
        banco.setFont(Tema.fonte(11.5f, Font.PLAIN));
        banco.setForeground(new Color(0x94A3B8));
        banco.setIconTextGap(8);
        banco.setBorder(BorderFactory.createEmptyBorder(0, 14, 4, 0));
        banco.setAlignmentX(Component.LEFT_ALIGNMENT);
        lateral.add(banco);
        JLabel projeto = new JLabel("UPX 3 · ADS · FACENS");
        projeto.setFont(Tema.fonte(11.5f, Font.PLAIN));
        projeto.setForeground(new Color(0x64748B));
        projeto.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 0));
        projeto.setAlignmentX(Component.LEFT_ALIGNMENT);
        lateral.add(projeto);
        return lateral;
    }

    private void adicionarItemMenu(JPanel lateral, String chave, String texto, Icone.Tipo icone) {
        BotaoNavegacao botao = new BotaoNavegacao(texto, icone);
        botao.addActionListener(e -> navegar(chave));
        menu.put(chave, botao);
        lateral.add(botao);
        lateral.add(Box.createVerticalStrut(4));
    }

    private JComponent montarCabecalho() {
        JPanel cabecalho = new JPanel(new BorderLayout());
        cabecalho.setOpaque(false);

        JPanel titulos = new JPanel();
        titulos.setOpaque(false);
        titulos.setLayout(new BoxLayout(titulos, BoxLayout.Y_AXIS));
        titulos.add(tituloTela);
        titulos.add(Box.createVerticalStrut(2));
        titulos.add(subtituloTela);
        cabecalho.add(titulos, BorderLayout.CENTER);

        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        direita.setOpaque(false);
        direita.add(statusSimulacao);
        direita.add(statusConexao);
        botaoTema.setToolTipText("Alternar tema claro/escuro");
        botaoTema.setMargin(new Insets(7, 9, 7, 9));
        botaoTema.addActionListener(e -> alternarTema());
        direita.add(botaoTema);
        cabecalho.add(direita, BorderLayout.EAST);
        return cabecalho;
    }

    private JComponent montarBarraControle() {
        PainelArredondado barra = new PainelArredondado(new BorderLayout());
        barra.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        esquerda.setOpaque(false);
        botaoSimulacao.addActionListener(e -> alternarSimulacao());
        botaoVazamento.addActionListener(e -> simuladorSensores.alternarModoAnomalia(botaoVazamento.isSelected()));
        botaoSobrecarga.addActionListener(e -> simuladorSensores.alternarModoSobrecarga(botaoSobrecarga.isSelected()));
        botaoVazamento.setToolTipText("Passa a gravar 8 litros por leitura - consumo alto e constante, típico de vazamento");
        botaoSobrecarga.setToolTipText("Passa a gravar 60 Wh por leitura - como um aparelho potente esquecido ligado");
        esquerda.add(botaoSimulacao);
        esquerda.add(botaoVazamento);
        esquerda.add(botaoSobrecarga);
        barra.add(esquerda, BorderLayout.CENTER);

        botaoLimpar.setToolTipText("Apaga leituras, alertas e recomendações de hoje para recomeçar a demonstração");
        botaoLimpar.addActionListener(e -> limparDadosDeHoje());
        barra.add(botaoLimpar, BorderLayout.EAST);
        return barra;
    }

    // ------------------------------------------------------------------ navegação e tema

    private void navegar(String chave) {
        telaAtual = chave;
        cartoes.show(areaTelas, chave);
        menu.forEach((k, botao) -> botao.setSelecionado(k.equals(chave)));

        switch (chave) {
            case LEITURAS -> {
                definirTitulo("Leituras", "Todas as leituras gravadas na coleção \"leituras\" do MongoDB");
                if (conectado) {
                    telaLeituras.carregar();
                }
            }
            case ALERTAS -> {
                definirTitulo("Alertas e recomendações", "Gerados automaticamente quando o consumo passa do limite");
                if (conectado) {
                    telaAlertas.carregar();
                }
            }
            case CONFIGURACOES -> {
                definirTitulo("Configurações", "Limites, tarifas e dados de demonstração");
                telaConfiguracoes.preencher(ConfiguracaoSistema.atual());
            }
            default -> {
                String hoje = LocalDate.now(FUSO_HORARIO)
                        .format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", Tema.PT_BR));
                definirTitulo("Painel de consumo", Character.toUpperCase(hoje.charAt(0)) + hoje.substring(1));
            }
        }
    }

    private void definirTitulo(String titulo, String subtitulo) {
        tituloTela.setText(titulo);
        subtituloTela.setText(subtitulo);
    }

    private void alternarTema() {
        Tema.aplicar(!Tema.isEscuro());
        SwingUtilities.updateComponentTreeUI(this);
        botaoTema.setIcon(new Icone(Tema.isEscuro() ? Icone.Tipo.SOL : Icone.Tipo.LUA, 16));
        telaDashboard.invalidarAlertas();
        if (ALERTAS.equals(telaAtual) && conectado) {
            telaAlertas.carregar();
        }
        atualizarDados();
        repaint();
    }

    // ------------------------------------------------------------------ conexão e atualização

    private void conectar() {
        new SwingWorker<Configuracao, Void>() {
            private String erro;

            @Override
            protected Configuracao doInBackground() {
                try {
                    erro = ConexaoMongoDB.testarConexao();
                    return (erro == null) ? configuracaoRepositorio.carregar() : null;
                } catch (RuntimeException e) {
                    erro = e.getMessage();
                    return null;
                }
            }

            @Override
            protected void done() {
                Configuracao configuracao = null;
                try {
                    configuracao = get();
                } catch (Exception e) {
                    erro = e.getMessage();
                }
                if (configuracao == null) {
                    statusConexao.setStatus("Sem conexão com o MongoDB", Tema.PERIGO);
                    statusConexao.setToolTipText(erro);
                    JOptionPane.showMessageDialog(TelaPrincipal.this,
                            "Não foi possível conectar ao MongoDB:\n\n" + erro
                                    + "\n\nConfira a connection string (config.properties ou SENSECONTROL_MONGO_URI)"
                                    + "\ne se o seu IP está liberado em Network Access no MongoDB Atlas.",
                            "SenseControl", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                ConfiguracaoSistema.definir(configuracao);
                conectado = true;
                statusConexao.setStatus("Conectado ao MongoDB", Tema.SUCESSO);
                statusConexao.setToolTipText("Banco: " + com.sensecontrol.config.ConfiguracaoMongo.obterNomeBanco());
                timerAtualizacao.start();
                atualizarDados();
            }
        }.execute();
    }

    /** Busca os dados do Painel numa thread de fundo; ignora se a anterior ainda não terminou. */
    private void atualizarDados() {
        if (!conectado || !atualizando.compareAndSet(false, true)) {
            return;
        }
        new SwingWorker<DadosDashboard, Void>() {
            @Override
            protected DadosDashboard doInBackground() {
                return dashboardServico.carregar(DIAS_HISTORICO, PONTOS_TEMPO_REAL, ALERTAS_NO_PAINEL);
            }

            @Override
            protected void done() {
                atualizando.set(false);
                try {
                    exibirDados(get());
                    statusConexao.setStatus("Conectado ao MongoDB", Tema.SUCESSO);
                } catch (Exception e) {
                    statusConexao.setStatus("Erro ao consultar o MongoDB", Tema.PERIGO);
                    statusConexao.setToolTipText(e.getMessage());
                }
            }
        }.execute();
    }

    /** Entrega os dados às telas e notifica alertas novos. Público para testes visuais com dados fictícios. */
    public void exibirDados(DadosDashboard dados) {
        telaDashboard.atualizar(dados, ConfiguracaoSistema.atual());
        menu.get(ALERTAS).setContador((int) dados.alertasNaoLidos());
        notificarAlertasNovos(dados);
    }

    private void notificarAlertasNovos(DadosDashboard dados) {
        if (alertasConhecidos == null) {
            alertasConhecidos = new HashSet<>();
            for (Alerta alerta : dados.alertasRecentes()) {
                alertasConhecidos.add(alerta.getId());
            }
            return;
        }
        boolean haNovos = false;
        for (Alerta alerta : dados.alertasRecentes()) {
            if (alertasConhecidos.add(alerta.getId())) {
                haNovos = true;
                if (!alerta.isLido()) {
                    Notificacao.mostrar(this, alerta.getTitulo(), alerta.getDescricao(), Tema.PERIGO);
                }
            }
        }
        if (haNovos && ALERTAS.equals(telaAtual)) {
            telaAlertas.carregar();
        }
    }

    // ------------------------------------------------------------------ ações

    private void alternarSimulacao() {
        if (!conectado) {
            JOptionPane.showMessageDialog(this, "Sem conexão com o MongoDB - não é possível gravar leituras.",
                    "SenseControl", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (simuladorSensores.estaRodando()) {
            simuladorSensores.parar();
        } else {
            simuladorSensores.iniciar();
        }
        atualizarEstadoSimulacao();
    }

    private void atualizarEstadoSimulacao() {
        if (simuladorSensores.estaRodando()) {
            botaoSimulacao.setText("Pausar simulação");
            botaoSimulacao.setIcon(new Icone(Icone.Tipo.PAUSE, 16, Color.WHITE));
            statusSimulacao.setStatus("Ao vivo · nova leitura a cada " + SimuladorSensores.INTERVALO_SEGUNDOS + " s",
                    Tema.SUCESSO);
        } else {
            botaoSimulacao.setText("Iniciar simulação");
            botaoSimulacao.setIcon(new Icone(Icone.Tipo.PLAY, 16, Color.WHITE));
            statusSimulacao.setStatus("Simulação parada", Tema.NEUTRA);
        }
    }

    private void marcarComoLido(Alerta alerta) {
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                alertaRepositorio.marcarComoLido(alerta.getId());
                return null;
            }

            @Override
            protected void done() {
                atualizarDados();
                if (ALERTAS.equals(telaAtual)) {
                    telaAlertas.carregar();
                }
            }
        }.execute();
    }

    /**
     * Recomeça a demonstração do zero: para o simulador, desliga os modos de
     * anomalia e apaga do MongoDB as leituras, alertas e recomendações de hoje
     * (dias anteriores ficam intactos). Necessário porque o detector só gera
     * um alerta de cada tipo por dia.
     */
    private void limparDadosDeHoje() {
        if (!conectado) {
            return;
        }
        int resposta = JOptionPane.showConfirmDialog(this,
                "Apagar todas as leituras, alertas e recomendações de HOJE no MongoDB?\n"
                        + "Os dados de dias anteriores não são afetados.",
                "Limpar dados de hoje", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (resposta != JOptionPane.YES_OPTION) {
            return;
        }

        simuladorSensores.parar();
        botaoVazamento.setSelected(false);
        botaoSobrecarga.setSelected(false);
        simuladorSensores.alternarModoAnomalia(false);
        simuladorSensores.alternarModoSobrecarga(false);
        atualizarEstadoSimulacao();
        botaoLimpar.setEnabled(false);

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
                    Notificacao.mostrar(TelaPrincipal.this, "Dados de hoje apagados",
                            apagados + " documentos removidos do MongoDB. Pronto para uma nova demonstração.",
                            Tema.SUCESSO);
                } catch (Exception e) {
                    statusConexao.setStatus("Erro ao limpar dados", Tema.PERIGO);
                    statusConexao.setToolTipText(e.getMessage());
                }
                atualizarDados();
            }
        }.execute();
    }

    // ------------------------------------------------------------------ logo

    private static Image criarIconeJanela() {
        BufferedImage imagem = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = imagem.createGraphics();
        new LogoMarca().pintar(g2, 64);
        g2.dispose();
        return imagem;
    }

    /** Logo: gota (água) com um raio (energia) por cima, num quadrado arredondado. */
    private static final class LogoMarca extends JComponent {
        LogoMarca() {
            setPreferredSize(new Dimension(42, 42));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Tema.suavizar(g);
            pintar(g2, 42);
            g2.dispose();
        }

        void pintar(Graphics2D g2, int tamanho) {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, Tema.AGUA, tamanho, tamanho, Tema.PRIMARIA));
            g2.fillRoundRect(0, 0, tamanho, tamanho, tamanho / 3, tamanho / 3);
            int icone = (int) (tamanho * 0.62);
            int deslocamento = (tamanho - icone) / 2;
            new Icone(Icone.Tipo.GOTA, icone, Color.WHITE).paintIcon(null, g2, deslocamento, deslocamento);
            int raio = (int) (tamanho * 0.34);
            new Icone(Icone.Tipo.RAIO, raio, Tema.ENERGIA)
                    .paintIcon(null, g2, (tamanho - raio) / 2, (int) (tamanho * 0.42));
        }
    }
}
