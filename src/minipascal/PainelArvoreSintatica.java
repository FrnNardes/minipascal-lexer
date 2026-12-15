package minipascal;

import minipascal.parser.NoSintatico;
import minipascal.parser.Producao;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.CubicCurve2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;

/**
 * Visualizador da Árvore Sintática Concreta gerada pelo Parser SLR(1).
 * Oferece dois modos com alternância em 1 clique:
 *  1) Grafo Visual (Java2D de cima para baixo, com zoom e arraste)
 *  2) Hierarquia Expansível (JTree escura com Expandir/Recolher)
 */
public class PainelArvoreSintatica extends JPanel {

    // Paleta Catppuccin Mocha
    private static final Color BG_DARK = new Color(17, 17, 27);
    private static final Color BG_SURFACE = new Color(30, 30, 46);
    private static final Color BG_PANEL = new Color(40, 40, 60);
    private static final Color BORDER_COLOR = new Color(58, 60, 88);
    private static final Color TEXT_PRIMARY = new Color(205, 214, 244);
    private static final Color TEXT_MUTED = new Color(147, 153, 178);

    private static final Color NODE_NT_FILL = new Color(49, 46, 129);      // Indigo escuro
    private static final Color NODE_NT_STROKE = new Color(165, 180, 252);  // Indigo claro
    private static final Color NODE_LEAF_FILL = new Color(15, 62, 48);     // Emerald escuro
    private static final Color NODE_LEAF_STROKE = new Color(52, 211, 153); // Emerald claro
    private static final Color NODE_EPS_FILL = new Color(55, 48, 68);
    private static final Color NODE_EPS_STROKE = new Color(148, 163, 184);
    private static final Color NODE_SEL_STROKE = new Color(250, 179, 135); // Laranja destaque
    private static final Color EDGE_COLOR = new Color(88, 95, 128);

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel containerModos = new JPanel(cardLayout);

    private final GrafoArvoreCanvas canvasGrafo = new GrafoArvoreCanvas();
    private final JScrollPane scrollGrafo;

    private final DefaultMutableTreeNode raizTreeVazia = new DefaultMutableTreeNode("Aguardando compilação...");
    private final JTree arvoreLista = new JTree(raizTreeVazia);
    private final JScrollPane scrollLista;

    private final JButton btnModoGrafo = criarBotao("Grafo Visual", true);
    private final JButton btnModoLista = criarBotao("Hierarquia (Lista)", false);
    private final JButton btnZoomMenos = criarBotao("-", false);
    private final JButton btnZoomReset = criarBotao("100%", false);
    private final JButton btnZoomMais = criarBotao("+", false);
    private final JButton btnExpandir = criarBotao("Expandir Tudo", false);
    private final JButton btnRecolher = criarBotao("Recolher", false);

    private final JPanel painelControlesGrafo = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
    private final JPanel painelControlesLista = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
    private final JLabel lblInfo = new JLabel("Clique em 'Compilar (F5)' para gerar a Árvore Sintática.");

    private NoSintatico raizAtual;
    private boolean modoGrafo = true;

    public PainelArvoreSintatica() {
        setLayout(new BorderLayout(0, 5));
        setBackground(BG_SURFACE);
        setBorder(new EmptyBorder(6, 6, 6, 6));

        // 1. Barra de Controles Superior
        add(criarBarraTopo(), BorderLayout.NORTH);

        // 2. Modo 1: Grafo Java2D com scroll + arrastar
        scrollGrafo = new JScrollPane(canvasGrafo);
        scrollGrafo.getViewport().setBackground(BG_DARK);
        scrollGrafo.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));
        scrollGrafo.getVerticalScrollBar().setUnitIncrement(20);
        scrollGrafo.getHorizontalScrollBar().setUnitIncrement(20);
        habilitarArraste(canvasGrafo, scrollGrafo);

        // 3. Modo 2: JTree Hierárquica
        configurarJTree();
        scrollLista = new JScrollPane(arvoreLista);
        scrollLista.getViewport().setBackground(BG_DARK);
        scrollLista.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));

        containerModos.setBackground(BG_DARK);
        containerModos.add(scrollGrafo, "GRAFO");
        containerModos.add(scrollLista, "LISTA");
        add(containerModos, BorderLayout.CENTER);

        // 4. Rodapé informativo
        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setBackground(BG_PANEL);
        rodape.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                new EmptyBorder(4, 8, 4, 8)));
        lblInfo.setFont(new Font("Consolas", Font.PLAIN, 11));
        lblInfo.setForeground(TEXT_MUTED);
        rodape.add(lblInfo, BorderLayout.WEST);
        add(rodape, BorderLayout.SOUTH);

        alternarModo(true);
    }

    private JPanel criarBarraTopo() {
        JPanel topo = new JPanel(new BorderLayout(8, 0));
        topo.setBackground(BG_SURFACE);

        JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        esquerda.setOpaque(false);
        JLabel titulo = new JLabel("Árvore Sintática (SLR)");
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 12));
        titulo.setForeground(TEXT_PRIMARY);
        esquerda.add(titulo);
        esquerda.add(btnModoGrafo);
        esquerda.add(btnModoLista);

        btnModoGrafo.addActionListener(e -> alternarModo(true));
        btnModoLista.addActionListener(e -> alternarModo(false));

        // Controles do modo Grafo
        painelControlesGrafo.setOpaque(false);
        btnZoomMenos.addActionListener(e -> canvasGrafo.ajustarZoom(-0.15));
        btnZoomReset.addActionListener(e -> canvasGrafo.resetZoom());
        btnZoomMais.addActionListener(e -> canvasGrafo.ajustarZoom(0.15));
        painelControlesGrafo.add(btnZoomMenos);
        painelControlesGrafo.add(btnZoomReset);
        painelControlesGrafo.add(btnZoomMais);

        // Controles do modo Lista
        painelControlesLista.setOpaque(false);
        btnExpandir.addActionListener(e -> expandirTodosNos(true));
        btnRecolher.addActionListener(e -> expandirTodosNos(false));
        painelControlesLista.add(btnExpandir);
        painelControlesLista.add(btnRecolher);

        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        direita.setOpaque(false);
        direita.add(painelControlesGrafo);
        direita.add(painelControlesLista);

        topo.add(esquerda, BorderLayout.WEST);
        topo.add(direita, BorderLayout.EAST);
        return topo;
    }

    private void alternarModo(boolean grafo) {
        modoGrafo = grafo;
        cardLayout.show(containerModos, grafo ? "GRAFO" : "LISTA");
        painelControlesGrafo.setVisible(grafo);
        painelControlesLista.setVisible(!grafo);

        estilizarBotaoAtivo(btnModoGrafo, grafo);
        estilizarBotaoAtivo(btnModoLista, !grafo);
    }

    private void estilizarBotaoAtivo(JButton btn, boolean ativo) {
        btn.setBackground(ativo ? new Color(79, 70, 229) : BG_PANEL);
        btn.setForeground(ativo ? Color.WHITE : TEXT_PRIMARY);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ativo ? NODE_NT_STROKE : BORDER_COLOR, 1),
                new EmptyBorder(4, 10, 4, 10)));
    }

    private JButton criarBotao(String texto, boolean ativo) {
        JButton btn = new JButton(texto);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        estilizarBotaoAtivo(btn, ativo);
        return btn;
    }

    private void configurarJTree() {
        arvoreLista.setBackground(BG_DARK);
        arvoreLista.setForeground(TEXT_PRIMARY);
        arvoreLista.setFont(new Font("Consolas", Font.PLAIN, 12));
        arvoreLista.setRowHeight(22);
        arvoreLista.setBorder(new EmptyBorder(6, 8, 6, 8));
        arvoreLista.setShowsRootHandles(true);

        DefaultTreeCellRenderer renderer = new DefaultTreeCellRenderer() {
            @Override
            public Component getTreeCellRendererComponent(JTree tree, Object value, boolean sel,
                                                          boolean expanded, boolean leaf, int row, boolean hasFocus) {
                super.getTreeCellRendererComponent(tree, value, sel, expanded, leaf, row, hasFocus);
                setBackgroundNonSelectionColor(BG_DARK);
                setBackgroundSelectionColor(new Color(69, 71, 90));
                setBorderSelectionColor(NODE_NT_STROKE);
                setLeafIcon(null);
                setOpenIcon(null);
                setClosedIcon(null);

                DefaultMutableTreeNode node = (DefaultMutableTreeNode) value;
                Object obj = node.getUserObject();
                if (obj instanceof NoSintatico) {
                    NoSintatico ns = (NoSintatico) obj;
                    if (ns.getToken() != null) {
                        setText("• " + ns.getSimbolo().getNome() + "  \"" + ns.getToken().getLexema() + "\"");
                        setForeground(sel ? Color.WHITE : NODE_LEAF_STROKE);
                    } else if (ns.getFilhos().isEmpty()) {
                        setText("◦ " + ns.getSimbolo().getNome() + "  (ε)");
                        setForeground(sel ? Color.WHITE : TEXT_MUTED);
                    } else {
                        String prod = ns.getProducao() != null ? "   [" + ns.getProducao() + "]" : "";
                        setText((expanded ? "[-] " : "[+] ") + ns.getSimbolo().getNome() + prod);
                        setForeground(sel ? Color.WHITE : NODE_NT_STROKE);
                    }
                } else {
                    setForeground(TEXT_MUTED);
                }
                return this;
            }
        };
        arvoreLista.setCellRenderer(renderer);

        arvoreLista.addTreeSelectionListener(e -> {
            Object comp = arvoreLista.getLastSelectedPathComponent();
            if (comp instanceof DefaultMutableTreeNode) {
                Object obj = ((DefaultMutableTreeNode) comp).getUserObject();
                if (obj instanceof NoSintatico) {
                    mostrarDetalheNo((NoSintatico) obj);
                }
            }
        });
    }

    private void mostrarDetalheNo(NoSintatico ns) {
        if (ns == null) return;
        if (ns.getToken() != null) {
            lblInfo.setText(String.format("Terminal: %s  |  Lexema: \"%s\"  |  Tipo: %s  |  Linha %d, Col %d",
                    ns.getSimbolo().getNome(), ns.getToken().getLexema(),
                    ns.getToken().getTipo().name(), ns.getLinha(), ns.getColuna()));
        } else if (ns.getProducao() != null) {
            lblInfo.setText(String.format("Não-Terminal: %s  |  Produção: %s  |  Filhos: %d  |  Linha %d",
                    ns.getSimbolo().getNome(), ns.getProducao().toString(),
                    ns.getFilhos().size(), ns.getLinha()));
        } else {
            lblInfo.setText("Nó: " + ns.getSimbolo().getNome());
        }
    }

    /** Atualiza a árvore com a raiz produzida pelo ParserSLR. */
    public void carregarArvore(NoSintatico raiz, boolean sintaticoOk) {
        this.raizAtual = (sintaticoOk ? raiz : null);

        if (raizAtual == null) {
            String msg = sintaticoOk
                    ? "Nenhuma árvore disponível."
                    : "Árvore sintática não gerada devido a erro sintático.";
            arvoreLista.setModel(new DefaultTreeModel(new DefaultMutableTreeNode(msg)));
            canvasGrafo.setRaiz(null, msg);
            lblInfo.setText(msg);
            return;
        }

        DefaultMutableTreeNode rootTree = construirTreeNode(raizAtual);
        arvoreLista.setModel(new DefaultTreeModel(rootTree));
        expandirNiveisIniciais(4);

        canvasGrafo.setRaiz(raizAtual, null);
        int totalNos = contarNos(raizAtual);
        lblInfo.setText("Árvore gerada com sucesso (" + totalNos
                + " nós)  |  Clique em um nó para ver a produção  |  Arraste para mover");

        // Centraliza o scroll horizontal no topo (raiz PROG)
        SwingUtilities.invokeLater(() -> {
            Point posRaiz = canvasGrafo.getPosicaoRaizTela();
            if (posRaiz != null) {
                JViewport vp = scrollGrafo.getViewport();
                int vx = Math.max(0, posRaiz.x - vp.getWidth() / 2);
                vp.setViewPosition(new Point(vx, 0));
            }
        });
    }

    public void limpar() {
        carregarArvore(null, true);
    }

    private DefaultMutableTreeNode construirTreeNode(NoSintatico ns) {
        DefaultMutableTreeNode node = new DefaultMutableTreeNode(ns);
        for (NoSintatico filho : ns.getFilhos()) {
            node.add(construirTreeNode(filho));
        }
        return node;
    }

    private int contarNos(NoSintatico ns) {
        int c = 1;
        for (NoSintatico f : ns.getFilhos()) c += contarNos(f);
        return c;
    }

    private void expandirNiveisIniciais(int maxNivel) {
        for (int i = 0; i < arvoreLista.getRowCount(); i++) {
            if (arvoreLista.getPathForRow(i).getPathCount() <= maxNivel) {
                arvoreLista.expandRow(i);
            }
        }
    }

    private void expandirTodosNos(boolean expandir) {
        if (expandir) {
            for (int i = 0; i < arvoreLista.getRowCount(); i++) {
                arvoreLista.expandRow(i);
            }
        } else {
            for (int i = arvoreLista.getRowCount() - 1; i >= 1; i--) {
                arvoreLista.collapseRow(i);
            }
        }
    }

    private void habilitarArraste(JComponent comp, JScrollPane scroll) {
        MouseAdapter ma = new MouseAdapter() {
            private Point origem;

            @Override
            public void mousePressed(MouseEvent e) {
                origem = SwingUtilities.convertPoint(comp, e.getPoint(), scroll);
                comp.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                origem = null;
                comp.setCursor(Cursor.getDefaultCursor());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (origem == null) return;
                Point atual = SwingUtilities.convertPoint(comp, e.getPoint(), scroll);
                JViewport vp = scroll.getViewport();
                Point viewPos = vp.getViewPosition();
                viewPos.translate(origem.x - atual.x, origem.y - atual.y);
                int maxX = Math.max(0, comp.getWidth() - vp.getWidth());
                int maxY = Math.max(0, comp.getHeight() - vp.getHeight());
                viewPos.x = Math.max(0, Math.min(viewPos.x, maxX));
                viewPos.y = Math.max(0, Math.min(viewPos.y, maxY));
                vp.setViewPosition(viewPos);
                origem = atual;
            }
        };
        comp.addMouseListener(ma);
        comp.addMouseMotionListener(ma);
    }

    /** Canvas Java2D que desenha a árvore sintática de cima para baixo com layout limpo sem sobreposição. */
    private class GrafoArvoreCanvas extends JPanel {
        private static final int NODE_H = 30;
        private static final int LEVEL_GAP = 64;
        private static final int SIBLING_GAP = 16;
        private static final int PAD = 32;

        private NoSintatico raiz;
        private String mensagemVazia = "Clique em 'Compilar (F5)' para visualizar a Árvore Sintática.";
        private NoSintatico noSelecionado;

        private final Map<NoSintatico, Rectangle> posicoes = new HashMap<>();
        private final Map<NoSintatico, Integer> largurasSubarvore = new HashMap<>();
        private int totalW = 600;
        private int totalH = 400;
        private double zoom = 1.0;

        GrafoArvoreCanvas() {
            setBackground(BG_DARK);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (raiz == null) return;
                    double mx = e.getX() / zoom;
                    double my = e.getY() / zoom;
                    for (Map.Entry<NoSintatico, Rectangle> entry : posicoes.entrySet()) {
                        if (entry.getValue().contains(mx, my)) {
                            noSelecionado = entry.getKey();
                            mostrarDetalheNo(noSelecionado);
                            repaint();
                            return;
                        }
                    }
                }
            });
        }

        void setRaiz(NoSintatico raiz, String msgVazia) {
            this.raiz = raiz;
            this.noSelecionado = null;
            if (msgVazia != null) this.mensagemVazia = msgVazia;
            posicoes.clear();
            largurasSubarvore.clear();

            if (raiz != null) {
                calcularLargura(raiz);
                int profMax = calcularProfundidade(raiz);
                totalW = largurasSubarvore.get(raiz) + PAD * 2;
                totalH = profMax * LEVEL_GAP + PAD * 2 + NODE_H;
                posicionar(raiz, PAD, PAD);
            } else {
                totalW = 600;
                totalH = 380;
            }
            atualizarTamanhoPreferido();
            repaint();
        }

        void ajustarZoom(double delta) {
            zoom = Math.max(0.35, Math.min(2.0, zoom + delta));
            btnZoomReset.setText(Math.round(zoom * 100) + "%");
            atualizarTamanhoPreferido();
            repaint();
        }

        void resetZoom() {
            zoom = 1.0;
            btnZoomReset.setText("100%");
            atualizarTamanhoPreferido();
            repaint();
        }

        Point getPosicaoRaizTela() {
            if (raiz == null || !posicoes.containsKey(raiz)) return null;
            Rectangle r = posicoes.get(raiz);
            return new Point((int) ((r.x + r.width / 2.0) * zoom), (int) (r.y * zoom));
        }

        private void atualizarTamanhoPreferido() {
            setPreferredSize(new Dimension((int) Math.ceil(totalW * zoom), (int) Math.ceil(totalH * zoom)));
            revalidate();
        }

        private String rotuloDoNo(NoSintatico n) {
            if (n.getToken() != null) {
                String lex = n.getToken().getLexema();
                if (lex.length() > 16) lex = lex.substring(0, 13) + "...";
                return lex;
            }
            if (n.getFilhos().isEmpty()) {
                return n.getSimbolo().getNome() + " (ε)";
            }
            return n.getSimbolo().getNome();
        }

        private int larguraCaixa(NoSintatico n) {
            String txt = rotuloDoNo(n);
            return Math.max(54, txt.length() * 8 + 18);
        }

        private int calcularLargura(NoSintatico n) {
            int propria = larguraCaixa(n);
            List<NoSintatico> filhos = n.getFilhos();
            if (filhos.isEmpty()) {
                largurasSubarvore.put(n, propria);
                return propria;
            }
            int soma = 0;
            for (int i = 0; i < filhos.size(); i++) {
                if (i > 0) soma += SIBLING_GAP;
                soma += calcularLargura(filhos.get(i));
            }
            int w = Math.max(propria, soma);
            largurasSubarvore.put(n, w);
            return w;
        }

        private int calcularProfundidade(NoSintatico n) {
            int max = 1;
            for (NoSintatico f : n.getFilhos()) {
                max = Math.max(max, 1 + calcularProfundidade(f));
            }
            return max;
        }

        private void posicionar(NoSintatico n, int leftX, int y) {
            int subW = largurasSubarvore.get(n);
            int boxW = larguraCaixa(n);
            int boxX = leftX + (subW - boxW) / 2;
            posicoes.put(n, new Rectangle(boxX, y, boxW, NODE_H));

            List<NoSintatico> filhos = n.getFilhos();
            if (filhos.isEmpty()) return;

            int somaFilhos = 0;
            for (int i = 0; i < filhos.size(); i++) {
                if (i > 0) somaFilhos += SIBLING_GAP;
                somaFilhos += largurasSubarvore.get(filhos.get(i));
            }
            int curX = leftX + (subW - somaFilhos) / 2;
            for (NoSintatico f : filhos) {
                posicionar(f, curX, y + LEVEL_GAP);
                curX += largurasSubarvore.get(f) + SIBLING_GAP;
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            if (raiz == null) {
                g2.setColor(TEXT_MUTED);
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(mensagemVazia)) / 2;
                int y = getHeight() / 2;
                g2.drawString(mensagemVazia, Math.max(12, x), y);
                g2.dispose();
                return;
            }

            g2.scale(zoom, zoom);

            // 1. Arestas suaves (curvas Bézier verticais)
            g2.setStroke(new BasicStroke(1.5f));
            desenharArestas(g2, raiz);

            // 2. Caixas dos nós
            desenharNos(g2, raiz);

            g2.dispose();
        }

        private void desenharArestas(Graphics2D g2, NoSintatico n) {
            Rectangle rPai = posicoes.get(n);
            if (rPai == null) return;
            double x1 = rPai.x + rPai.width / 2.0;
            double y1 = rPai.y + rPai.height;

            for (NoSintatico f : n.getFilhos()) {
                Rectangle rFilho = posicoes.get(f);
                if (rFilho != null) {
                    double x2 = rFilho.x + rFilho.width / 2.0;
                    double y2 = rFilho.y;
                    double midY = (y1 + y2) / 2.0;

                    g2.setColor(EDGE_COLOR);
                    g2.draw(new CubicCurve2D.Double(x1, y1, x1, midY, x2, midY, x2, y2));
                    desenharArestas(g2, f);
                }
            }
        }

        private void desenharNos(Graphics2D g2, NoSintatico n) {
            Rectangle r = posicoes.get(n);
            if (r != null) {
                boolean ehFolhaToken = (n.getToken() != null);
                boolean ehEpsilon = (!ehFolhaToken && n.getFilhos().isEmpty());
                boolean selecionado = (n == noSelecionado);

                Color fill = ehFolhaToken ? NODE_LEAF_FILL : (ehEpsilon ? NODE_EPS_FILL : NODE_NT_FILL);
                Color stroke = selecionado ? NODE_SEL_STROKE
                        : (ehFolhaToken ? NODE_LEAF_STROKE : (ehEpsilon ? NODE_EPS_STROKE : NODE_NT_STROKE));

                RoundRectangle2D box = new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 10, 10);
                g2.setColor(fill);
                g2.fill(box);
                g2.setColor(stroke);
                g2.setStroke(new BasicStroke(selecionado ? 2.4f : 1.4f));
                g2.draw(box);

                String txt = rotuloDoNo(n);
                g2.setFont(new Font("Consolas", Font.BOLD, 11));
                g2.setColor(ehFolhaToken ? new Color(209, 250, 229) : Color.WHITE);
                FontMetrics fm = g2.getFontMetrics();
                int tx = r.x + (r.width - fm.stringWidth(txt)) / 2;
                int ty = r.y + (r.height + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(txt, tx, ty);
            }
            for (NoSintatico f : n.getFilhos()) {
                desenharNos(g2, f);
            }
        }
    }
}
