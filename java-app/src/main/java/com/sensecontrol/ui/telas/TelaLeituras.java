package com.sensecontrol.ui.telas;

import com.sensecontrol.modelo.Leitura;
import com.sensecontrol.modelo.Sensor;
import com.sensecontrol.repositorio.LeituraRepositorio;
import com.sensecontrol.ui.componentes.Estilos;
import com.sensecontrol.ui.componentes.Icone;
import com.sensecontrol.ui.componentes.PainelArredondado;
import com.sensecontrol.ui.componentes.RotuloTema;
import com.sensecontrol.ui.tema.Tema;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Tela "Leituras": tabela com as leituras gravadas no MongoDB, filtro por
 * sensor e exportação para CSV (abre direto no Excel, com acentos e vírgula
 * decimal no padrão brasileiro).
 */
public class TelaLeituras extends JPanel {

    private static final ZoneId FUSO_HORARIO = ZoneId.of("America/Sao_Paulo");
    private static final DateTimeFormatter FORMATO_DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final String[] FILTROS = {"Todos os sensores", "Água", "Energia"};
    private static final Integer[] QUANTIDADES = {100, 500, 1000};

    private final LeituraRepositorio repositorio = new LeituraRepositorio();
    private final ModeloLeituras modelo = new ModeloLeituras();
    private final JComboBox<String> filtro = new JComboBox<>(FILTROS);
    private final JComboBox<Integer> quantidade = new JComboBox<>(QUANTIDADES);
    private final JButton botaoAtualizar = Estilos.botaoSecundario("Atualizar", Icone.Tipo.ATUALIZAR);
    private final JButton botaoExportar = Estilos.botaoPrimario("Exportar CSV", Icone.Tipo.DOWNLOAD);
    private final RotuloTema resumo = RotuloTema.secundario(" ", 12.5f);

    public TelaLeituras() {
        super(new BorderLayout(0, 16));
        setOpaque(false);

        PainelArredondado barra = new PainelArredondado(new BorderLayout());
        barra.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filtros.setOpaque(false);
        filtros.add(RotuloTema.secundario("Sensor:", 13f));
        filtros.add(filtro);
        filtros.add(Box.createHorizontalStrut(8));
        filtros.add(RotuloTema.secundario("Mostrar:", 13f));
        filtros.add(quantidade);
        filtros.add(Box.createHorizontalStrut(8));
        filtros.add(botaoAtualizar);
        filtros.add(Box.createHorizontalStrut(8));
        filtros.add(resumo);
        barra.add(filtros, BorderLayout.CENTER);
        barra.add(botaoExportar, BorderLayout.EAST);
        add(barra, BorderLayout.NORTH);

        JTable tabela = new JTable(modelo);
        tabela.setRowHeight(32);
        tabela.setShowVerticalLines(false);
        tabela.setFillsViewportHeight(true);
        tabela.setIntercellSpacing(new Dimension(0, 1));
        tabela.getTableHeader().setReorderingAllowed(false);
        tabela.setDefaultRenderer(Object.class, new RenderizadorCelula());
        tabela.getColumnModel().getColumn(0).setPreferredWidth(200);
        tabela.getColumnModel().getColumn(1).setPreferredWidth(160);
        tabela.getColumnModel().getColumn(2).setPreferredWidth(140);
        tabela.getColumnModel().getColumn(3).setPreferredWidth(120);

        PainelArredondado cardTabela = new PainelArredondado(new BorderLayout());
        cardTabela.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JScrollPane rolagem = new JScrollPane(tabela);
        rolagem.setBorder(BorderFactory.createEmptyBorder());
        cardTabela.add(rolagem, BorderLayout.CENTER);
        add(cardTabela, BorderLayout.CENTER);

        filtro.addActionListener(e -> carregar());
        quantidade.addActionListener(e -> carregar());
        botaoAtualizar.addActionListener(e -> carregar());
        botaoExportar.addActionListener(e -> exportarCsv());
    }

    /** Busca as leituras no MongoDB numa thread de fundo e preenche a tabela. */
    public void carregar() {
        Integer sensorId = switch (filtro.getSelectedIndex()) {
            case 1 -> Sensor.AGUA.getId();
            case 2 -> Sensor.ENERGIA.getId();
            default -> null;
        };
        int limite = (Integer) quantidade.getSelectedItem();
        resumo.setText("Carregando...");
        botaoAtualizar.setEnabled(false);

        new SwingWorker<List<Leitura>, Void>() {
            @Override
            protected List<Leitura> doInBackground() {
                return repositorio.listarRecentes(sensorId, limite);
            }

            @Override
            protected void done() {
                botaoAtualizar.setEnabled(true);
                try {
                    List<Leitura> leituras = get();
                    modelo.definir(leituras);
                    resumo.setText(leituras.size() + " leituras exibidas (mais recentes primeiro)");
                    resumo.setCorFixa(null);
                } catch (Exception e) {
                    resumo.setText("Erro ao consultar o MongoDB: " + causa(e));
                    resumo.setCorFixa(Tema.PERIGO);
                }
            }
        }.execute();
    }

    private void exportarCsv() {
        if (modelo.leituras.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Não há leituras na tabela para exportar.",
                    "Exportar CSV", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JFileChooser seletor = new JFileChooser();
        seletor.setDialogTitle("Salvar leituras em CSV");
        seletor.setFileFilter(new FileNameExtensionFilter("Arquivo CSV (*.csv)", "csv"));
        seletor.setSelectedFile(new java.io.File("leituras-sensecontrol.csv"));
        if (seletor.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path destino = seletor.getSelectedFile().toPath();
        if (!destino.getFileName().toString().toLowerCase().endsWith(".csv")) {
            destino = destino.resolveSibling(destino.getFileName() + ".csv");
        }

        StringBuilder csv = new StringBuilder("﻿"); // BOM: o Excel reconhece UTF-8 (acentos corretos)
        csv.append("data_hora;sensor;valor;unidade\n");
        for (Leitura leitura : modelo.leituras) {
            csv.append(leitura.getTimestamp().atZone(FUSO_HORARIO).format(FORMATO_DATA_HORA)).append(';')
                    .append(nomeSensor(leitura.getSensorId())).append(';')
                    .append(Tema.numero(leitura.getValor(), 3).replace(".", "")).append(';')
                    .append(leitura.getUnidadeMedida()).append('\n');
        }
        try {
            Files.writeString(destino, csv.toString(), StandardCharsets.UTF_8);
            JOptionPane.showMessageDialog(this, modelo.leituras.size() + " leituras exportadas para:\n" + destino,
                    "Exportar CSV", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Não foi possível salvar o arquivo:\n" + e.getMessage(),
                    "Exportar CSV", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String nomeSensor(int sensorId) {
        return (sensorId == Sensor.AGUA.getId()) ? "Água" : "Energia";
    }

    static String causa(Exception e) {
        Throwable raiz = (e.getCause() != null) ? e.getCause() : e;
        return raiz.getMessage();
    }

    /** Modelo da tabela: uma linha por leitura. */
    private static final class ModeloLeituras extends AbstractTableModel {
        private static final String[] COLUNAS = {"Data e hora", "Sensor", "Valor", "Unidade"};
        private List<Leitura> leituras = new ArrayList<>();

        void definir(List<Leitura> novas) {
            this.leituras = new ArrayList<>(novas);
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return leituras.size();
        }

        @Override
        public int getColumnCount() {
            return COLUNAS.length;
        }

        @Override
        public String getColumnName(int coluna) {
            return COLUNAS[coluna];
        }

        @Override
        public Object getValueAt(int linha, int coluna) {
            Leitura leitura = leituras.get(linha);
            return switch (coluna) {
                case 0 -> leitura.getTimestamp().atZone(FUSO_HORARIO).format(FORMATO_DATA_HORA);
                case 1 -> leitura.getSensorId();
                case 2 -> Tema.numero(leitura.getValor(), 3);
                default -> leitura.getUnidadeMedida();
            };
        }
    }

    /** Renderizador: ícone colorido na coluna do sensor, valor alinhado à direita. */
    private static final class RenderizadorCelula extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabela, Object valor, boolean selecionada,
                                                       boolean foco, int linha, int coluna) {
            super.getTableCellRendererComponent(tabela, valor, selecionada, false, linha, coluna);
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            setIcon(null);
            setHorizontalAlignment(coluna == 2 ? SwingConstants.RIGHT : SwingConstants.LEFT);
            if (coluna == 1 && valor instanceof Integer sensorId) {
                boolean agua = sensorId == Sensor.AGUA.getId();
                setText(agua ? "Água" : "Energia");
                setIcon(new Icone(agua ? Icone.Tipo.GOTA : Icone.Tipo.RAIO, 15, agua ? Tema.AGUA : Tema.ENERGIA));
                setIconTextGap(8);
            }
            return this;
        }
    }
}
