package minipascal;

import minipascal.parser.ErroSintatico;
import minipascal.parser.PassoExecucaoSLR;
import minipascal.semantic.ErroSemantico;
import minipascal.semantic.Escopo;
import minipascal.semantic.SimboloSemantico;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/**
 * Interface gráfica moderna em Java Swing com suporte completo às Unidades I e II:
 * Analisador Léxico (AFD), Analisador Sintático SLR(1) e Analisador Semântico.
 */
public class JanelaPrincipal extends JFrame {

    // Paleta de cores escuro moderno (Catppuccin Mocha inspired)
    private static final Color BG_DARK = new Color(24, 24, 37);       // #181825
    private static final Color BG_SURFACE = new Color(30, 30, 46);    // #1E1E2E
    private static final Color BG_PANEL = new Color(40, 40, 60);      // #2A2A3C
    private static final Color BORDER_COLOR = new Color(58, 60, 88);   // #3A3C58
    private static final Color TEXT_PRIMARY = new Color(205, 214, 244);// #CDD6F4
    private static final Color TEXT_MUTED = new Color(166, 173, 200);  // #A6ADC8

    // Cores de acento
    private static final Color ACCENT_PURPLE = new Color(203, 166, 247);// #CBA6F7
    private static final Color ACCENT_CYAN = new Color(148, 226, 213);  // #94E2D5
    private static final Color ACCENT_BLUE = new Color(137, 180, 250);  // #89B4FA
    private static final Color ACCENT_GREEN = new Color(166, 227, 161); // #A6E3A1
    private static final Color ACCENT_ORANGE = new Color(250, 179, 135);// #FAB387
    private static final Color ACCENT_RED = new Color(243, 139, 168);   // #F38BA8

    private final JTextArea editor = new JTextArea();

    // Modelos de Tabelas
    private final DefaultTableModel modeloTokens = new DefaultTableModel(
            new String[]{"Linha", "Coluna", "Lexema", "Categoria / Token"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable tabelaTokens = new JTable(modeloTokens);

    private final DefaultTableModel modeloSLR = new DefaultTableModel(
            new String[]{"Passo", "Pilha Estados", "Pilha Símbolos", "Token Entrada", "Ação SLR(1)"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable tabelaSLR = new JTable(modeloSLR);

    private final DefaultTableModel modeloSemantico = new DefaultTableModel(
            new String[]{"Identificador", "Tipo", "Categoria", "Escopo", "Linha"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable tabelaSemantico = new JTable(modeloSemantico);

    private final DefaultTableModel modeloSimbolos = new DefaultTableModel(
            new String[]{"Identificador", "1ª Linha", "Ocorrências"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable tabelaSimb = new JTable(modeloSimbolos);

    private final JTextArea areaSaidaOficial = new JTextArea();
    private final JTextArea areaErros = new JTextArea();
    private final PainelGrafoAFD painelGrafoAFD = new PainelGrafoAFD();
    private final JTabbedPane abas = new JTabbedPane(JTabbedPane.TOP, JTabbedPane.SCROLL_TAB_LAYOUT);

    private static final int ABA_TOKENS_IDX = 4;
    private static final int ABA_ERROS_IDX = 5;

    // Cards de métricas
    private final JLabel lblTotalTokens = criarValorCard("0");
    private final JLabel lblStatusSintatico = criarValorCard("AGUARDANDO");
    private final JLabel lblStatusSemantico = criarValorCard("AGUARDANDO");
    private final JLabel lblTotalLinhas = criarValorCard("1");

    // Barra de status
    private final JLabel statusDot = new JLabel("● ");
    private final JLabel statusText = new JLabel("Pronto.");

    private Analisador.CompilacaoResultado ultimoResultado;
    private File arquivoAtual;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new JanelaPrincipal().setVisible(true));
    }

    public JanelaPrincipal() {
        super("MiniPascal Compiler — Léxico, Sintático SLR(1) & Semântico (UESB)");
        configurarLookAndFeel();

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1240, 780);
        setMinimumSize(new Dimension(1000, 650));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_DARK);
        setLayout(new BorderLayout());

        // 1. Cabeçalho + Métricas + Barra de Ações
        JPanel painelTopo = new JPanel(new BorderLayout());
        painelTopo.setBackground(BG_SURFACE);
        painelTopo.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));

        painelTopo.add(criarHeaderBanner(), BorderLayout.NORTH);
        painelTopo.add(criarPainelMetrics(), BorderLayout.CENTER);
        painelTopo.add(criarBarraFerramentas(), BorderLayout.SOUTH);

        add(painelTopo, BorderLayout.NORTH);

        // 2. Área Central (Editor + Resultados em Abas)
        JSplitPane divisao = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, criarPainelEditor(), criarPainelAbas());
        divisao.setResizeWeight(0.44);
        divisao.setBorder(null);
        divisao.setBackground(BG_DARK);
        divisao.setDividerSize(6);

        add(divisao, BorderLayout.CENTER);

        // 3. Barra de Status Inferior
        add(criarBarraStatus(), BorderLayout.SOUTH);

        // Atalhos de teclado
        getRootPane().registerKeyboardAction(e -> analisar(),
                KeyStroke.getKeyStroke("F5"), JComponent.WHEN_IN_FOCUSED_WINDOW);

        // Atualizar contagem de linhas ao digitar
        editor.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { atualizarLinhasEditor(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { atualizarLinhasEditor(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { atualizarLinhasEditor(); }
        });
        atualizarLinhasEditor();

        // Código de boas-vindas inicial no editor
        editor.setText("program Teste;\n" +
                "var\n" +
                "  x, y: integer;\n" +
                "  media: real;\n" +
                "begin\n" +
                "  x := 10;\n" +
                "  y := 20;\n" +
                "  media := (x + y) / 2.0;\n" +
                "  writeln(\"Media obtida: \", media);\n" +
                "end.\n");
    }

    private void configurarLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {}
    }

    private JPanel criarHeaderBanner() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_SURFACE);
        header.setBorder(new EmptyBorder(12, 18, 8, 18));

        JLabel titulo = new JLabel("MINIPASCAL COMPILER — I & II UNIDADES");
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titulo.setForeground(ACCENT_PURPLE);

        JLabel subtitulo = new JLabel("Compiladores UESB | AFD Léxico + Sintático SLR(1) + Semântico com Escopos");
        subtitulo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitulo.setForeground(TEXT_MUTED);

        JPanel textos = new JPanel(new GridLayout(2, 1, 0, 2));
        textos.setOpaque(false);
        textos.add(titulo);
        textos.add(subtitulo);

        header.add(textos, BorderLayout.WEST);
        return header;
    }

    private JPanel criarPainelMetrics() {
        JPanel painel = new JPanel(new GridLayout(1, 4, 12, 0));
        painel.setBackground(BG_SURFACE);
        painel.setBorder(new EmptyBorder(4, 18, 12, 18));

        painel.add(criarCardMetric("TOKENS LÉXICOS", lblTotalTokens, ACCENT_BLUE));
        painel.add(criarCardMetric("SINTÁTICO SLR(1)", lblStatusSintatico, ACCENT_PURPLE));
        painel.add(criarCardMetric("ANÁLISE SEMÂNTICA", lblStatusSemantico, ACCENT_CYAN));
        painel.add(criarCardMetric("LINHAS DE CÓDIGO", lblTotalLinhas, ACCENT_GREEN));

        return painel;
    }

    private JPanel criarCardMetric(String titulo, JLabel lblValor, Color corAcento) {
        JPanel card = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BG_PANEL);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.setColor(BORDER_COLOR);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(8, 12, 8, 12));

        JLabel lblTit = new JLabel(titulo);
        lblTit.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblTit.setForeground(TEXT_MUTED);

        lblValor.setForeground(corAcento);

        card.add(lblTit, BorderLayout.NORTH);
        card.add(lblValor, BorderLayout.CENTER);
        return card;
    }

    private static JLabel criarValorCard(String val) {
        JLabel label = new JLabel(val);
        label.setFont(new Font("Segoe UI", Font.BOLD, 16));
        return label;
    }

    private JPanel criarBarraFerramentas() {
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        barra.setBackground(BG_PANEL);
        barra.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        JButton bAbrir = criarBotaoElegante("Abrir Fonte...", false);
        JButton bAnalisar = criarBotaoElegante("▶ Compilar Tudo (F5)", true);
        JButton bSalvar = criarBotaoElegante("Salvar Tokens .txt...", false);
        JButton bLimpar = criarBotaoElegante("Limpar", false);

        bAbrir.addActionListener(e -> abrir());
        bAnalisar.addActionListener(e -> analisar());
        bSalvar.addActionListener(e -> salvar());
        bLimpar.addActionListener(e -> { editor.setText(""); limparResultados(); });

        barra.add(bAbrir);
        barra.add(bAnalisar);
        barra.add(bSalvar);
        barra.add(bLimpar);

        return barra;
    }

    private JButton criarBotaoElegante(String texto, boolean destaque) {
        JButton btn = new JButton(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = destaque ? ACCENT_PURPLE : BG_SURFACE;
                if (getModel().isPressed()) {
                    bg = bg.darker();
                } else if (getModel().isRollover()) {
                    bg = bg.brighter();
                }
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.setColor(destaque ? ACCENT_PURPLE.brighter() : BORDER_COLOR);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(destaque ? BG_DARK : TEXT_PRIMARY);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(7, 14, 7, 14));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JPanel criarPainelEditor() {
        JPanel painel = new JPanel(new BorderLayout());
        painel.setBackground(BG_DARK);
        painel.setBorder(new EmptyBorder(10, 10, 10, 5));

        JLabel titulo = new JLabel("  Código-fonte (MiniPascal)");
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 13));
        titulo.setForeground(TEXT_PRIMARY);
        titulo.setBorder(new EmptyBorder(0, 0, 6, 0));
        painel.add(titulo, BorderLayout.NORTH);

        editor.setFont(new Font("Consolas", Font.PLAIN, 14));
        editor.setBackground(BG_SURFACE);
        editor.setForeground(TEXT_PRIMARY);
        editor.setCaretColor(ACCENT_PURPLE);
        editor.setTabSize(2);
        editor.setBorder(new EmptyBorder(8, 10, 8, 10));

        JScrollPane scEditor = new JScrollPane(editor);
        scEditor.getViewport().setBackground(BG_SURFACE);
        scEditor.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));

        painel.add(scEditor, BorderLayout.CENTER);
        return painel;
    }

    private JPanel criarPainelAbas() {
        JPanel painel = new JPanel(new BorderLayout());
        painel.setBackground(BG_DARK);
        painel.setBorder(new EmptyBorder(10, 5, 10, 10));

        abas.setBackground(BG_DARK);
        abas.setForeground(TEXT_PRIMARY);
        abas.setFont(new Font("Segoe UI", Font.BOLD, 12));
        abas.setFocusable(false);
        abas.setUI(new DarkTabbedPaneUI());

        // Estilizar tabelas
        estilizarTabela(tabelaTokens);
        estilizarTabela(tabelaSLR);
        estilizarTabela(tabelaSemantico);
        estilizarTabela(tabelaSimb);

        tabelaTokens.getColumnModel().getColumn(0).setMaxWidth(60);
        tabelaTokens.getColumnModel().getColumn(1).setMaxWidth(60);
        tabelaTokens.setDefaultRenderer(Object.class, new TokenCellRenderer());

        tabelaSLR.getColumnModel().getColumn(0).setMaxWidth(60);
        tabelaSLR.getColumnModel().getColumn(4).setMinWidth(150);

        tabelaSemantico.getColumnModel().getColumn(4).setMaxWidth(60);

        tabelaSimb.getColumnModel().getColumn(1).setMaxWidth(90);
        tabelaSimb.getColumnModel().getColumn(2).setMaxWidth(110);
        tabelaSimb.setDefaultRenderer(Object.class, new SimboloCellRenderer());

        // Área de Saída Oficial (OK ou Erros)
        areaSaidaOficial.setEditable(false);
        areaSaidaOficial.setFont(new Font("Consolas", Font.BOLD, 14));
        areaSaidaOficial.setBackground(BG_SURFACE);
        areaSaidaOficial.setForeground(ACCENT_GREEN);
        areaSaidaOficial.setBorder(new EmptyBorder(14, 14, 14, 14));
        areaSaidaOficial.setText("Aguardando análise... Clique em 'Compilar Tudo (F5)'.");

        areaErros.setEditable(false);
        areaErros.setFont(new Font("Consolas", Font.PLAIN, 13));
        areaErros.setBackground(BG_SURFACE);
        areaErros.setForeground(ACCENT_RED);
        areaErros.setBorder(new EmptyBorder(10, 10, 10, 10));

        JScrollPane scSaida = new JScrollPane(areaSaidaOficial);
        scSaida.getViewport().setBackground(BG_SURFACE);
        scSaida.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));

        JScrollPane scTokens = new JScrollPane(tabelaTokens);
        scTokens.getViewport().setBackground(BG_SURFACE);
        scTokens.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));

        JScrollPane scSLR = new JScrollPane(tabelaSLR);
        scSLR.getViewport().setBackground(BG_SURFACE);
        scSLR.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));

        JScrollPane scSemantico = new JScrollPane(tabelaSemantico);
        scSemantico.getViewport().setBackground(BG_SURFACE);
        scSemantico.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));

        JScrollPane scErros = new JScrollPane(areaErros);
        scErros.getViewport().setBackground(BG_SURFACE);
        scErros.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));

        JScrollPane scSimb = new JScrollPane(tabelaSimb);
        scSimb.getViewport().setBackground(BG_SURFACE);
        scSimb.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));

        abas.addTab("Saída Oficial", scSaida);
        abas.addTab("Sintático SLR(1)", scSLR);
        abas.addTab("Semântico / Escopos", scSemantico);
        abas.addTab("Grafo AFD", painelGrafoAFD);
        abas.addTab("Tokens (0)", scTokens);
        abas.addTab("Erros (0)", scErros);
        abas.addTab("Símbolos Globais", scSimb);

        painel.add(abas, BorderLayout.CENTER);
        return painel;
    }

    private void estilizarTabela(JTable tabela) {
        tabela.setBackground(BG_SURFACE);
        tabela.setForeground(TEXT_PRIMARY);
        tabela.setGridColor(BORDER_COLOR);
        tabela.setRowHeight(24);
        tabela.setFont(new Font("Consolas", Font.PLAIN, 12));
        tabela.setSelectionBackground(new Color(69, 71, 90));
        tabela.setSelectionForeground(TEXT_PRIMARY);

        JTableHeader header = tabela.getTableHeader();
        header.setBackground(BG_PANEL);
        header.setForeground(ACCENT_PURPLE);
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));
    }

    private JPanel criarBarraStatus() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        bar.setBackground(BG_SURFACE);
        bar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));

        statusDot.setFont(new Font("Segoe UI", Font.BOLD, 14));
        statusDot.setForeground(ACCENT_GREEN);

        statusText.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusText.setForeground(TEXT_MUTED);

        bar.add(statusDot);
        bar.add(statusText);
        return bar;
    }

    private void atualizarLinhasEditor() {
        lblTotalLinhas.setText(String.valueOf(editor.getLineCount()));
    }

    private void limparResultados() {
        modeloTokens.setRowCount(0);
        modeloSLR.setRowCount(0);
        modeloSemantico.setRowCount(0);
        modeloSimbolos.setRowCount(0);
        areaSaidaOficial.setText("");
        areaErros.setText("Nenhum erro verificado.");
        lblStatusSintatico.setText("AGUARDANDO");
        lblStatusSintatico.setForeground(ACCENT_PURPLE);
        lblStatusSemantico.setText("AGUARDANDO");
        lblStatusSemantico.setForeground(ACCENT_CYAN);
        painelGrafoAFD.limpar();
    }

    private void abrir() {
        JFileChooser fc = new JFileChooser(new File("tests"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            arquivoAtual = fc.getSelectedFile();
            editor.setText(Analisador.lerArquivo(arquivoAtual.toPath()));
            statusText.setText("Arquivo carregado: " + arquivoAtual.getName());
            analisar();
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Erro ao abrir arquivo:\n" + ex.getMessage(),
                    "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void analisar() {
        String codigo = editor.getText();
        ultimoResultado = Analisador.compilar(codigo);

        // 1. Preenche Tokens
        modeloTokens.setRowCount(0);
        if (ultimoResultado.lexico != null) {
            for (Token t : ultimoResultado.lexico.tokens) {
                modeloTokens.addRow(new Object[]{t.getLinha(), t.getColuna(), t.getLexema(), t.getTipo().name()});
            }
            lblTotalTokens.setText(String.valueOf(ultimoResultado.lexico.tokens.size()));
        }
        painelGrafoAFD.carregarResultado(codigo, ultimoResultado.lexico);

        // 2. Preenche Passos da Análise Sintática SLR(1)
        modeloSLR.setRowCount(0);
        if (ultimoResultado.sintatico != null) {
            for (PassoExecucaoSLR p : ultimoResultado.sintatico.getPassos()) {
                modeloSLR.addRow(new Object[]{
                        p.getNumeroPasso(), p.getPilhaEstados(), p.getPilhaSimbolos(), p.getTokenAtual(), p.getAcao()
                });
            }
            if (ultimoResultado.sintatico.isSucesso()) {
                lblStatusSintatico.setText("OK");
                lblStatusSintatico.setForeground(ACCENT_GREEN);
            } else {
                lblStatusSintatico.setText("ERRO");
                lblStatusSintatico.setForeground(ACCENT_RED);
            }
        }

        // 3. Preenche Tabela Semântica
        modeloSemantico.setRowCount(0);
        if (ultimoResultado.semantico != null && ultimoResultado.semantico.getEscopoGlobal() != null) {
            preencherTabelaEscopos(ultimoResultado.semantico.getEscopoGlobal());
            if (ultimoResultado.semantico.isSucesso()) {
                lblStatusSemantico.setText("OK");
                lblStatusSemantico.setForeground(ACCENT_GREEN);
            } else {
                lblStatusSemantico.setText("ERRO");
                lblStatusSemantico.setForeground(ACCENT_RED);
            }
        } else {
            lblStatusSemantico.setText(ultimoResultado.sintatico != null && !ultimoResultado.sintatico.isSucesso() ? "INTERROMPIDO" : "ERRO");
            lblStatusSemantico.setForeground(ACCENT_ORANGE);
        }

        // 4. Preenche Símbolos Léxicos (I Unidade)
        modeloSimbolos.setRowCount(0);
        if (ultimoResultado.lexico != null) {
            for (SymbolTable.Entrada e : ultimoResultado.lexico.tabela.listarIdentificadores()) {
                modeloSimbolos.addRow(new Object[]{e.getChave(), e.getPrimeiraLinha(), e.getOcorrencias()});
            }
        }

        // 5. Saída Oficial e Erros
        String saidaOficial = ultimoResultado.obterSaidaOficial();
        if (ultimoResultado.isSucessoGeral()) {
            areaSaidaOficial.setForeground(ACCENT_GREEN);
            areaSaidaOficial.setText("==================================================\n" +
                                     "  SAÍDA OFICIAL: OK\n" +
                                     "==================================================\n\n" +
                                     "[OK] O programa é sintática e semanticamente válido!\n" +
                                     "• Análise Léxica: 0 erros\n" +
                                     "• Análise Sintática SLR(1): Sucesso (aceitação)\n" +
                                     "• Análise Semântica: 0 erros (tipos e escopos verificados)\n");
            statusDot.setForeground(ACCENT_GREEN);
            statusText.setText("Compilação concluída com sucesso: OK");
            areaErros.setText("Nenhum erro encontrado.");
        } else {
            areaSaidaOficial.setForeground(ACCENT_RED);
            areaSaidaOficial.setText("==================================================\n" +
                                     "  SAÍDA OFICIAL: ERRO ENCONTRADO\n" +
                                     "==================================================\n\n" +
                                     saidaOficial);
            statusDot.setForeground(ACCENT_RED);
            statusText.setText("Erros encontrados durante a compilação.");
            areaErros.setText(saidaOficial);
        }

        int totalErros = 0;
        if (ultimoResultado.lexico != null) totalErros += ultimoResultado.lexico.erros.size();
        if (ultimoResultado.sintatico != null) totalErros += ultimoResultado.sintatico.getErros().size();
        if (ultimoResultado.semantico != null) totalErros += ultimoResultado.semantico.getErros().size();

        abas.setTitleAt(ABA_TOKENS_IDX, "Tokens (" + (ultimoResultado.lexico != null ? ultimoResultado.lexico.tokens.size() : 0) + ")");
        abas.setTitleAt(ABA_ERROS_IDX, "Erros (" + totalErros + ")");
    }

    private void preencherTabelaEscopos(Escopo escopo) {
        if (escopo == null) return;
        for (SimboloSemantico s : escopo.getSimbolos()) {
            modeloSemantico.addRow(new Object[]{
                    s.getNome(),
                    s.getTipo().getNome(),
                    s.getCategoria().getDescricao(),
                    s.getNomeEscopo() + " (nv " + s.getNivelEscopo() + ")",
                    s.getLinhaDeclaracao()
            });
        }
        for (Escopo filho : escopo.getFilhos()) {
            preencherTabelaEscopos(filho);
        }
    }

    private void salvar() {
        if (ultimoResultado == null || ultimoResultado.lexico == null) analisar();
        JFileChooser fc = new JFileChooser(new File("."));
        String base = arquivoAtual != null ? arquivoAtual.getName().replaceAll("\\.txt$", "") : "programa";
        fc.setSelectedFile(new File(base + "_saida.txt"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            Path destino = fc.getSelectedFile().toPath();
            Analisador.gravarSaida(destino, ultimoResultado.lexico.tokens);
            statusDot.setForeground(ACCENT_CYAN);
            statusText.setText("Saída salva com sucesso em: " + destino.getFileName());
            JOptionPane.showMessageDialog(this, "Arquivo de saída gerado com sucesso!\n" + destino,
                    "Saída Salva", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Erro ao gravar saída:\n" + ex.getMessage(),
                    "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Renderizador customizado para células da tabela de tokens. */
    private static class TokenCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

            String tipoStr = String.valueOf(table.getValueAt(row, 3));
            if (!isSelected) {
                c.setBackground(row % 2 == 0 ? BG_SURFACE : BG_PANEL);
                switch (tipoStr) {
                    case "PALAVRA_RESERVADA":
                        c.setForeground(ACCENT_PURPLE);
                        break;
                    case "IDENTIFICADOR":
                        c.setForeground(ACCENT_BLUE);
                        break;
                    case "NUMERO_INTEIRO":
                    case "NUMERO_REAL":
                        c.setForeground(ACCENT_ORANGE);
                        break;
                    case "OPERADOR_ARITMETICO":
                    case "OPERADOR_RELACIONAL":
                    case "OPERADOR_LOGICO":
                        c.setForeground(ACCENT_CYAN);
                        break;
                    case "CONSTANTE_STRING":
                    case "CONSTANTE_CHAR":
                        c.setForeground(ACCENT_GREEN);
                        break;
                    case "ERRO_LEXICO":
                        c.setForeground(ACCENT_RED);
                        c.setBackground(new Color(60, 20, 30));
                        break;
                    default:
                        c.setForeground(TEXT_PRIMARY);
                }
            }
            return c;
        }
    }

    /** Renderizador customizado para a tabela de símbolos. */
    private static class SimboloCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                c.setBackground(row % 2 == 0 ? BG_SURFACE : BG_PANEL);
                c.setForeground(column == 0 ? ACCENT_CYAN : TEXT_PRIMARY);
            }
            return c;
        }
    }

    /** UI customizada escura para JTabbedPane (corrige contraste da aba selecionada no Metal LAF). */
    private static class DarkTabbedPaneUI extends BasicTabbedPaneUI {
        private static final Color TAB_SELECTED_BG = new Color(79, 70, 229);   // Indigo vibrante
        private static final Color TAB_UNSELECTED_BG = new Color(30, 30, 46);  // BG_SURFACE

        @Override
        protected void installDefaults() {
            super.installDefaults();
            tabAreaInsets = new Insets(4, 2, 0, 2);
            tabInsets = new Insets(7, 13, 7, 13);
            selectedTabPadInsets = new Insets(0, 0, 0, 0);
            contentBorderInsets = new Insets(2, 0, 0, 0);
        }

        @Override
        protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex,
                                          int x, int y, int w, int h, boolean isSelected) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isSelected ? TAB_SELECTED_BG : TAB_UNSELECTED_BG);
            g2.fillRoundRect(x + 2, y + 2, w - 4, h - 2, 8, 8);
            g2.dispose();
        }

        @Override
        protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex,
                                      int x, int y, int w, int h, boolean isSelected) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isSelected ? ACCENT_PURPLE : BORDER_COLOR);
            g2.drawRoundRect(x + 2, y + 2, w - 5, h - 3, 8, 8);
            g2.dispose();
        }

        @Override
        protected void paintText(Graphics g, int tabPlacement, Font font, FontMetrics metrics,
                                 int tabIndex, String title, Rectangle textRect, boolean isSelected) {
            g.setFont(font);
            g.setColor(isSelected ? Color.WHITE : TEXT_MUTED);
            g.drawString(title, textRect.x, textRect.y + metrics.getAscent());
        }

        @Override
        protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
            int width = tabPane.getWidth();
            int top = calculateTabAreaHeight(tabPlacement, runCount, maxTabHeight);
            g.setColor(BORDER_COLOR);
            g.fillRect(0, top, width, 1);
        }

        @Override
        protected void paintFocusIndicator(Graphics g, int tabPlacement, Rectangle[] rects,
                                           int tabIndex, Rectangle iconRect, Rectangle textRect,
                                           boolean isSelected) {
            // Sem borda pontilhada de foco
        }
    }
}
