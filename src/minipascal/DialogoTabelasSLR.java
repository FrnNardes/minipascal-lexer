package minipascal;

import minipascal.parser.AcaoSLR;
import minipascal.parser.EstadoLR;
import minipascal.parser.Gramatica;
import minipascal.parser.Producao;
import minipascal.parser.SimboloGramatical;
import minipascal.parser.TabelaSLR;

import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/**
 * Janela auxiliar escura para inspecionar os artefatos formais do motor SLR(1):
 * Produções da GLC Canônica, Conjuntos FIRST/FOLLOW e Tabela ACTION/GOTO.
 */
public class DialogoTabelasSLR extends JDialog {

    private static final Color BG_DARK = new Color(24, 24, 37);
    private static final Color BG_SURFACE = new Color(30, 30, 46);
    private static final Color BG_PANEL = new Color(40, 40, 60);
    private static final Color BORDER_COLOR = new Color(58, 60, 88);
    private static final Color TEXT_PRIMARY = new Color(205, 214, 244);
    private static final Color TEXT_MUTED = new Color(166, 173, 200);
    private static final Color ACCENT_PURPLE = new Color(203, 166, 247);
    private static final Color ACCENT_CYAN = new Color(148, 226, 213);
    private static final Color ACCENT_GREEN = new Color(166, 227, 161);

    public DialogoTabelasSLR(JFrame parent, TabelaSLR tabela) {
        super(parent, "Motor SLR(1) — Produções, FIRST / FOLLOW e Tabela ACTION / GOTO", true);
        setSize(980, 640);
        setMinimumSize(new Dimension(760, 480));
        setLocationRelativeTo(parent);
        getContentPane().setBackground(BG_DARK);
        setLayout(new BorderLayout(0, 8));

        Gramatica g = tabela.getGramatica();

        // Cabeçalho resumo
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(BG_SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR),
                new EmptyBorder(10, 14, 10, 14)));

        JLabel titulo = new JLabel("Artefatos Formais do Analisador Sintático SLR(1)");
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 14));
        titulo.setForeground(ACCENT_PURPLE);

        JLabel resumo = new JLabel(String.format(
                "Produções: %d   |   Não-Terminais: %d   |   Terminais: %d   |   Estados LR(0): %d   |   Conflitos S/R: %d (resolvido via Shift)",
                g.getProducoes().size(), g.getNaoTerminais().size(), g.getTerminais().size(),
                tabela.getEstados().size(), tabela.getConflitosShiftReduce()));
        resumo.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        resumo.setForeground(TEXT_MUTED);

        JPanel textos = new JPanel(new GridLayout(2, 1, 0, 2));
        textos.setOpaque(false);
        textos.add(titulo);
        textos.add(resumo);
        header.add(textos, BorderLayout.WEST);

        add(header, BorderLayout.NORTH);

        // Abas internas
        JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP, JTabbedPane.SCROLL_TAB_LAYOUT);
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 12));
        tabs.setBackground(BG_DARK);
        tabs.setForeground(TEXT_PRIMARY);
        tabs.setFocusable(false);
        tabs.setUI(new BasicTabbedPaneUI() {
            @Override
            protected void installDefaults() {
                super.installDefaults();
                tabInsets = new Insets(6, 12, 6, 12);
                contentBorderInsets = new Insets(2, 0, 0, 0);
            }
            @Override
            protected void paintTabBackground(Graphics g, int p, int i, int x, int y, int w, int h, boolean sel) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(sel ? new Color(79, 70, 229) : BG_SURFACE);
                g2.fillRoundRect(x + 2, y + 2, w - 4, h - 2, 8, 8);
                g2.dispose();
            }
            @Override
            protected void paintTabBorder(Graphics g, int p, int i, int x, int y, int w, int h, boolean sel) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(sel ? ACCENT_PURPLE : BORDER_COLOR);
                g2.drawRoundRect(x + 2, y + 2, w - 5, h - 3, 8, 8);
                g2.dispose();
            }
            @Override
            protected void paintText(Graphics g, int p, Font f, FontMetrics fm, int i, String t, Rectangle r, boolean sel) {
                g.setFont(f);
                g.setColor(sel ? Color.WHITE : TEXT_MUTED);
                g.drawString(t, r.x, r.y + fm.getAscent());
            }
            @Override
            protected void paintContentBorder(Graphics g, int p, int sel) {
                int top = calculateTabAreaHeight(p, runCount, maxTabHeight);
                g.setColor(BORDER_COLOR);
                g.fillRect(0, top, tabPane.getWidth(), 1);
            }
            @Override
            protected void paintFocusIndicator(Graphics g, int p, Rectangle[] r, int i, Rectangle ir, Rectangle tr, boolean sel) {}
        });

        tabs.addTab("FIRST & FOLLOW (" + g.getNaoTerminais().size() + ")", criarAbaFirstFollow(g));
        tabs.addTab("Produções GLC (" + g.getProducoes().size() + ")", criarAbaProducoes(g));
        tabs.addTab("Tabela ACTION / GOTO (" + tabela.getEstados().size() + " estados)", criarAbaActionGoto(tabela));

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(BG_DARK);
        center.setBorder(new EmptyBorder(0, 10, 10, 10));
        center.add(tabs, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
    }

    private JScrollPane criarAbaFirstFollow(Gramatica g) {
        DefaultTableModel model = new DefaultTableModel(
                new String[]{"Não-Terminal", "FIRST(NT)", "FOLLOW(NT)"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        for (SimboloGramatical nt : g.getNaoTerminais()) {
            List<String> first = new ArrayList<>(g.getFirst(nt));
            List<String> follow = new ArrayList<>(g.getFollow(nt));
            Collections.sort(first);
            Collections.sort(follow);
            model.addRow(new Object[]{
                    nt.getNome(),
                    "{ " + String.join(", ", first) + " }",
                    "{ " + String.join(", ", follow) + " }"
            });
        }

        JTable table = criarTabelaEstilizada(model);
        table.getColumnModel().getColumn(0).setPreferredWidth(160);
        table.getColumnModel().getColumn(0).setMaxWidth(210);
        table.getColumnModel().getColumn(1).setPreferredWidth(360);
        table.getColumnModel().getColumn(2).setPreferredWidth(380);
        return envolverScroll(table);
    }

    private JScrollPane criarAbaProducoes(Gramatica g) {
        DefaultTableModel model = new DefaultTableModel(
                new String[]{"#", "Não-Terminal", "Regra de Produção (GLC Canônica)"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        for (Producao p : g.getProducoes()) {
            model.addRow(new Object[]{p.getId(), p.getCabeca().getNome(), p.toString()});
        }

        JTable table = criarTabelaEstilizada(model);
        table.getColumnModel().getColumn(0).setMaxWidth(55);
        table.getColumnModel().getColumn(1).setPreferredWidth(170);
        table.getColumnModel().getColumn(1).setMaxWidth(220);
        return envolverScroll(table);
    }

    private JScrollPane criarAbaActionGoto(TabelaSLR tabela) {
        DefaultTableModel model = new DefaultTableModel(
                new String[]{"Estado", "Ações ACTION (terminal -> ação)", "Desvios GOTO (NT -> estado)"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        Gramatica g = tabela.getGramatica();
        List<String> terminais = new ArrayList<>();
        for (SimboloGramatical t : g.getTerminais()) terminais.add(t.getNome());
        Collections.sort(terminais);

        List<String> nts = new ArrayList<>();
        for (SimboloGramatical nt : g.getNaoTerminais()) nts.add(nt.getNome());
        Collections.sort(nts);

        for (EstadoLR est : tabela.getEstados()) {
            int id = est.getId();
            List<String> acoes = new ArrayList<>();
            for (String term : terminais) {
                AcaoSLR a = tabela.obterAcao(id, term);
                if (!a.ehError()) {
                    acoes.add(term + " -> " + a.toString());
                }
            }
            List<String> desvios = new ArrayList<>();
            for (String nt : nts) {
                Integer dest = tabela.obterDesvio(id, nt);
                if (dest != null) {
                    desvios.add(nt + " -> " + dest);
                }
            }
            model.addRow(new Object[]{
                    "I" + id,
                    String.join("  |  ", acoes),
                    desvios.isEmpty() ? "—" : String.join("  |  ", desvios)
            });
        }

        JTable table = criarTabelaEstilizada(model);
        table.getColumnModel().getColumn(0).setMaxWidth(70);
        table.getColumnModel().getColumn(1).setPreferredWidth(540);
        table.getColumnModel().getColumn(2).setPreferredWidth(280);
        return envolverScroll(table);
    }

    private JTable criarTabelaEstilizada(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setBackground(BG_SURFACE);
        t.setForeground(TEXT_PRIMARY);
        t.setGridColor(BORDER_COLOR);
        t.setRowHeight(24);
        t.setFont(new Font("Consolas", Font.PLAIN, 12));
        t.setSelectionBackground(new Color(69, 71, 90));
        t.setSelectionForeground(Color.WHITE);

        JTableHeader h = t.getTableHeader();
        h.setBackground(BG_PANEL);
        h.setForeground(ACCENT_PURPLE);
        h.setFont(new Font("Segoe UI", Font.BOLD, 12));
        h.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));

        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? BG_SURFACE : BG_PANEL);
                    if (column == 0) c.setForeground(ACCENT_PURPLE);
                    else if (column == 1) c.setForeground(ACCENT_CYAN);
                    else c.setForeground(ACCENT_GREEN);
                }
                return c;
            }
        });
        return t;
    }

    private JScrollPane envolverScroll(JTable t) {
        JScrollPane sc = new JScrollPane(t);
        sc.getViewport().setBackground(BG_SURFACE);
        sc.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));
        return sc;
    }
}
