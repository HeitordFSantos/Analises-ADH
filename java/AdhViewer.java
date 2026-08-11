import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import javax.swing.event.ListSelectionListener;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Interface Swing para exibir os indicadores do ADH Brasil enquanto a
 * analise (analysis/analyze.py) roda em Python. O botao "Executar analise"
 * dispara o script Python, que grava analysis/adh_analysis.csv; esta janela
 * le esse arquivo e mostra tabela + grafico de tendencia por indicador.
 */
public class AdhViewer extends JFrame {

    private static final String[] COLUMNS = {"Indicador", "Unidade", "1991", "2000", "2010", "Var. 91-10 (%)"};

    private final File analyzeScript;
    private final File outputCsv;

    private final JComboBox<String> categoriaCombo = new JComboBox<>();
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private final TrendChartPanel chartPanel = new TrendChartPanel();
    private final JLabel statusLabel = new JLabel("Nenhuma analise carregada ainda.");
    private final JButton runButton = new JButton("Executar analise (Python)");

    private List<IndicatorRow> allRows = new ArrayList<>();

    public AdhViewer() {
        super("Panorama ADH Brasil - 1991 a 2010");

        File javaDir = new File(".").getAbsoluteFile();
        File candidateFromRoot = new File("analysis/analyze.py");
        if (candidateFromRoot.exists()) {
            analyzeScript = candidateFromRoot;
            outputCsv = new File("analysis/adh_analysis.csv");
        } else {
            analyzeScript = new File("../analysis/analyze.py");
            outputCsv = new File("../analysis/adh_analysis.csv");
        }

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 620);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(buildTopBar(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 10, 6, 10));

        if (outputCsv.exists()) {
            loadCsv();
        }
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        runButton.addActionListener(e -> runPythonAnalysis());
        bar.add(runButton);

        bar.add(new JLabel("Categoria:"));
        categoriaCombo.addItem("Todas");
        categoriaCombo.addActionListener(e -> applyFilter());
        bar.add(categoriaCombo);
        return bar;
    }

    private JSplitPane buildCenter() {
        table.setRowHeight(24);
        table.setAutoCreateRowSorter(true);
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setPreferredSize(new Dimension(560, 400));

        ListSelectionListener sel = e -> {
            if (e.getValueIsAdjusting()) return;
            onRowSelected();
        };
        table.getSelectionModel().addListSelectionListener(sel);

        chartPanel.setPreferredSize(new Dimension(400, 400));
        chartPanel.showEmpty();

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableScroll, chartPanel);
        split.setResizeWeight(0.58);
        return split;
    }

    private void onRowSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) { chartPanel.showEmpty(); return; }
        int modelRow = table.convertRowIndexToModel(viewRow);
        String indicador = (String) tableModel.getValueAt(modelRow, 0);
        String unidade = (String) tableModel.getValueAt(modelRow, 1);
        Double v1991 = parseOrNull((String) tableModel.getValueAt(modelRow, 2));
        Double v2000 = parseOrNull((String) tableModel.getValueAt(modelRow, 3));
        Double v2010 = parseOrNull((String) tableModel.getValueAt(modelRow, 4));
        chartPanel.setSeries(indicador, unidade, v1991, v2000, v2010);
    }

    private Double parseOrNull(String s) {
        if (s == null || s.isEmpty()) return null;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private void runPythonAnalysis() {
        runButton.setEnabled(false);
        statusLabel.setText("Executando analise em Python...");

        SwingWorker<Integer, Void> worker = new SwingWorker<Integer, Void>() {
            private String output = "";
            private String error = "";

            @Override
            protected Integer doInBackground() throws Exception {
                List<String> command = new ArrayList<>();
                command.add(findPythonExecutable());
                command.add(analyzeScript.getName());

                ProcessBuilder pb = new ProcessBuilder(command);
                pb.directory(analyzeScript.getParentFile().getAbsoluteFile());
                pb.redirectErrorStream(false);
                Process process = pb.start();

                output = readStream(process.getInputStream());
                error = readStream(process.getErrorStream());
                return process.waitFor();
            }

            @Override
            protected void done() {
                runButton.setEnabled(true);
                try {
                    int code = get();
                    if (code == 0) {
                        loadCsv();
                        statusLabel.setText("Analise concluida. " + output.trim().split("\n")[0]);
                    } else {
                        statusLabel.setText("Erro ao executar analise (codigo " + code + "): " + error.trim());
                    }
                } catch (Exception ex) {
                    statusLabel.setText("Falha ao executar Python: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private String findPythonExecutable() {
        for (String candidate : new String[]{"python3", "python"}) {
            try {
                Process p = new ProcessBuilder(candidate, "--version").redirectErrorStream(true).start();
                if (p.waitFor() == 0) return candidate;
            } catch (IOException | InterruptedException ignored) {
                // try next candidate
            }
        }
        return "python3";
    }

    private String readStream(java.io.InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }

    private void loadCsv() {
        try {
            allRows = CsvIndicatorReader.read(outputCsv);
            LinkedHashSet<String> categorias = new LinkedHashSet<>();
            for (IndicatorRow r : allRows) categorias.add(r.categoria);

            String previouslySelected = (String) categoriaCombo.getSelectedItem();
            categoriaCombo.removeAllItems();
            categoriaCombo.addItem("Todas");
            for (String c : categorias) categoriaCombo.addItem(c);
            if (previouslySelected != null) categoriaCombo.setSelectedItem(previouslySelected);

            applyFilter();
            statusLabel.setText("Carregado " + outputCsv.getPath() + " (" + allRows.size() + " indicadores).");
        } catch (IOException ex) {
            statusLabel.setText("Erro ao ler " + outputCsv.getPath() + ": " + ex.getMessage());
        }
    }

    private void applyFilter() {
        String categoria = (String) categoriaCombo.getSelectedItem();
        tableModel.setRowCount(0);
        for (IndicatorRow r : allRows) {
            if (categoria == null || categoria.equals("Todas") || categoria.equals(r.categoria)) {
                tableModel.addRow(new Object[]{
                        r.indicador, r.unidade, r.y1991, r.y2000, r.y2010, r.variacaoPct
                });
            }
        }
        chartPanel.showEmpty();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AdhViewer().setVisible(true));
    }
}
