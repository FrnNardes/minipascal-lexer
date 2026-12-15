package minipascal;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.CubicCurve2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.RoundRectangle2D;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/**
 * Visualizador animado do Autômato Finito Determinístico (AFD) em Java2D puro.
 * Exibe o caminho completo desde Q0 até o estado final (ou o estado onde ocorreu erro léxico),
 * incluindo a passagem por comentários ignorados, controles de animação e banner de status.
 */
public class PainelGrafoAFD extends JPanel {

    // Paleta Catppuccin Mocha (consistente com JanelaPrincipal)
    private static final Color BG_DARK = new Color(17, 17, 27);
    private static final Color BG_SURFACE = new Color(30, 30, 46);
    private static final Color BG_PANEL = new Color(40, 40, 60);
    private static final Color BORDER_COLOR = new Color(58, 60, 88);
    private static final Color TEXT_PRIMARY = new Color(205, 214, 244);
    private static final Color TEXT_MUTED = new Color(147, 153, 178);

    private static final Color COLOR_ACTIVE_EDGE = new Color(129, 140, 248);  // Indigo
    private static final Color COLOR_ACTIVE_FILL = new Color(79, 70, 229);
    private static final Color COLOR_VISITED_FILL = new Color(49, 46, 129);
    private static final Color COLOR_FINAL_FILL = new Color(5, 150, 105);     // Emerald
    private static final Color COLOR_FINAL_STROKE = new Color(52, 211, 153);
    private static final Color COLOR_ERROR_FILL = new Color(153, 27, 27);     // Red
    private static final Color COLOR_ERROR_STROKE = new Color(248, 113, 113);
    private static final Color COLOR_EDGE_NORMAL = new Color(59, 67, 90);
    private static final Color COLOR_NODE_NORMAL = new Color(26, 31, 44);

    /** Representa um passo da animação do AFD (token ou comentário). */
    public static class PassoAFD {
        public final String lexema;
        public final String tipo;
        public final int linha;
        public final int coluna;
        public final boolean ehErro;
        public final String mensagemErro;
        public final List<String> caminho;

        public PassoAFD(String lexema, String tipo, int linha, int coluna,
                        boolean ehErro, String mensagemErro, List<String> caminho) {
            this.lexema = lexema;
            this.tipo = tipo;
            this.linha = linha;
            this.coluna = coluna;
            this.ehErro = ehErro;
            this.mensagemErro = mensagemErro;
            this.caminho = caminho;
        }
    }

    private static class NodeDef {
        final String id;
        final String label;
        final String sub;
        final double x;
        final double y;
        final boolean isFinal;
        final String loopLabel;
        final boolean loopBelow;

        NodeDef(String id, String label, String sub, double x, double y, boolean isFinal,
                String loopLabel, boolean loopBelow) {
            this.id = id;
            this.label = label;
            this.sub = sub;
            this.x = x;
            this.y = y;
            this.isFinal = isFinal;
            this.loopLabel = loopLabel;
            this.loopBelow = loopBelow;
        }
    }

    private static class EdgeDef {
        final String from;
        final String to;
        final String label;
        final double curveOffsetY;

        EdgeDef(String from, String to, String label) {
            this(from, to, label, 0.0);
        }

        EdgeDef(String from, String to, String label, double curveOffsetY) {
            this.from = from;
            this.to = to;
            this.label = label;
            this.curveOffsetY = curveOffsetY;
        }
    }

    private final List<NodeDef> nodes = new ArrayList<>();
    private final Map<String, NodeDef> nodeMap = new LinkedHashMap<>();
    private final List<EdgeDef> edges = new ArrayList<>();

    private List<PassoAFD> passos = new ArrayList<>();
    private int stepIndex = 0;
    private boolean isPlaying = false;
    private boolean isCompleted = false;
    private boolean hasError = false;
    private int speedMs = 400;

    private final javax.swing.Timer timer;

    // Componentes da barra de controles e banners
    private final JButton btnPlayPause = criarBotaoControle("Animar AFD", true);
    private final JButton btnPasso = criarBotaoControle("Passo (+1)", false);
    private final JButton btnReset = criarBotaoControle("Reiniciar", false);
    private final JComboBox<String> cmbVelocidade = new JComboBox<>(
            new String[]{"Lento (650ms)", "Normal (400ms)", "Rápido (180ms)"});

    private final JPanel bannerPanel = new JPanel(new BorderLayout(10, 0));
    private final JLabel lblBanner = new JLabel("Clique em 'Compilar Tudo (F5)' para carregar os tokens no AFD.");
    private final JLabel lblBannerRight = new JLabel("");
    private final JLabel lblRodape = new JLabel("Nó Ativo: Q0   |   Círculo Duplo = Estado Final   |   Linha Azul = Caminho Percorrido");
    private final GrafoCanvas canvas = new GrafoCanvas();

    public PainelGrafoAFD() {
        setLayout(new BorderLayout(0, 5));
        setBackground(BG_SURFACE);
        setBorder(new EmptyBorder(6, 6, 6, 6));

        inicializarGrafo();

        // Timer da animação
        timer = new javax.swing.Timer(speedMs, e -> avancarPassoTimer());

        // 1. Topo compacto: Controles + Banner
        JPanel painelTopo = new JPanel(new BorderLayout(0, 5));
        painelTopo.setBackground(BG_SURFACE);
        painelTopo.add(criarBarraControles(), BorderLayout.NORTH);
        painelTopo.add(criarBannerStatus(), BorderLayout.CENTER);

        add(painelTopo, BorderLayout.NORTH);

        // 2. Centro: Canvas do Grafo (ocupa praticamente toda a aba)
        JPanel canvasWrapper = new JPanel(new BorderLayout());
        canvasWrapper.setBackground(BG_DARK);
        canvasWrapper.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));
        canvasWrapper.add(canvas, BorderLayout.CENTER);
        add(canvasWrapper, BorderLayout.CENTER);

        // 3. Rodapé fino
        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setBackground(BG_PANEL);
        rodape.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                new EmptyBorder(4, 8, 4, 8)));
        lblRodape.setFont(new Font("Consolas", Font.PLAIN, 11));
        lblRodape.setForeground(TEXT_MUTED);
        rodape.add(lblRodape, BorderLayout.WEST);
        add(rodape, BorderLayout.SOUTH);

        atualizarUI();
    }

    private void inicializarGrafo() {
        addNode("Q0", "Q0", "Estado Inicial", 65, 328, false, null, false);

        // Ramo 1: Identificador / Reservadas
        addNode("ID", "ID", "Identificador / Reservada", 285, 65, true, "[a-zA-Z0-9_]", false);

        // Ramo 2: Comentários (apenas /* ... */ conforme especificação)
        addNode("COMENT_FIM", "COM", "Comentário (/* ... */)", 285, 132, true, null, false);

        // Ramo 3: Inteiros, Reais e Exponenciais (notação científica)
        addNode("INT", "INT", "Número Inteiro", 285, 232, true, "[0-9]", false);
        addNode("REAL_PONTO", "REAL.", "Ponto Flutuante", 465, 232, false, null, false);
        addNode("REAL_FRAC", "REAL", "Número Real", 645, 232, true, "[0-9]", false);
        addNode("EXP_DIG", "EXP", "Exponencial (e+/-d)", 825, 232, true, "[0-9]", false);

        // Ramo 4: Operadores simples (+ - * / =)
        addNode("OPERADOR", "OP", "Aritmético / Igual", 285, 328, true, null, false);

        // Ramo 5: Operadores Relacionais (< > e compostos <= >= <>)
        addNode("REL", "< >", "Relacional (< | >)", 285, 392, true, null, false);
        addNode("REL2", "<=", "Composto (<= | >= | <>)", 465, 392, true, null, false);

        // Ramo 6: Dois Pontos e Atribuição
        addNode("DOIS_PONTOS", ":", "Dois Pontos", 285, 456, true, null, false);
        addNode("ATRIB", ":=", "Atribuição", 465, 456, true, null, false);

        // Ramo 7: Símbolos Especiais e Fim
        addNode("SIMBOLO", "SIMB", "Símbolo / Fim", 285, 518, true, null, false);

        // Ramo 8: Constantes String / Char
        addNode("STR_CORPO", "STR\"", "Corpo String | Char", 285, 580, false, "[^\"\\n]", true);
        addNode("STR_FIM", "STR", "Constante String | Char", 465, 580, true, null, false);

        edges.add(new EdgeDef("Q0", "ID", "[a-zA-Z_]"));
        edges.add(new EdgeDef("Q0", "COMENT_FIM", "/* ... */"));
        edges.add(new EdgeDef("Q0", "INT", "[0-9]"));
        edges.add(new EdgeDef("INT", "REAL_PONTO", "."));
        edges.add(new EdgeDef("REAL_PONTO", "REAL_FRAC", "[0-9]"));
        edges.add(new EdgeDef("REAL_FRAC", "EXP_DIG", "e | E"));
        edges.add(new EdgeDef("INT", "EXP_DIG", "e | E", 56.0));
        edges.add(new EdgeDef("Q0", "OPERADOR", "+ | - | * | / | ="));
        edges.add(new EdgeDef("Q0", "REL", "< | >"));
        edges.add(new EdgeDef("REL", "REL2", "= | >"));
        edges.add(new EdgeDef("Q0", "DOIS_PONTOS", ":"));
        edges.add(new EdgeDef("DOIS_PONTOS", "ATRIB", "="));
        edges.add(new EdgeDef("Q0", "SIMBOLO", "; | , | . | ( | )"));
        edges.add(new EdgeDef("Q0", "STR_CORPO", "\" | '"));
        edges.add(new EdgeDef("STR_CORPO", "STR_FIM", "\" | '"));
    }

    private void addNode(String id, String label, String sub, double x, double y,
                         boolean isFinal, String loopLabel, boolean loopBelow) {
        NodeDef n = new NodeDef(id, label, sub, x, y, isFinal, loopLabel, loopBelow);
        nodes.add(n);
        nodeMap.put(id, n);
    }

    private JPanel criarBarraControles() {
        JPanel barra = new JPanel(new BorderLayout(8, 0));
        barra.setBackground(BG_SURFACE);

        JLabel titulo = new JLabel("Autômato Finito Determinístico (AFD)");
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 13));
        titulo.setForeground(TEXT_PRIMARY);
        barra.add(titulo, BorderLayout.WEST);

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        botoes.setBackground(BG_SURFACE);

        cmbVelocidade.setSelectedIndex(1);
        cmbVelocidade.setBackground(BG_PANEL);
        cmbVelocidade.setForeground(TEXT_PRIMARY);
        cmbVelocidade.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cmbVelocidade.setFocusable(false);
        cmbVelocidade.addActionListener(e -> {
            int idx = cmbVelocidade.getSelectedIndex();
            speedMs = (idx == 0) ? 650 : (idx == 1 ? 400 : 180);
            timer.setDelay(speedMs);
        });

        btnPlayPause.addActionListener(e -> togglePlay());
        btnPasso.addActionListener(e -> avancarManual());
        btnReset.addActionListener(e -> reiniciar());

        botoes.add(btnPlayPause);
        botoes.add(btnPasso);
        botoes.add(btnReset);
        botoes.add(cmbVelocidade);

        barra.add(botoes, BorderLayout.EAST);
        return barra;
    }

    private JPanel criarBannerStatus() {
        bannerPanel.setBackground(BG_PANEL);
        bannerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                new EmptyBorder(7, 10, 7, 10)));

        lblBanner.setFont(new Font("Consolas", Font.BOLD, 12));
        lblBanner.setForeground(TEXT_PRIMARY);

        lblBannerRight.setFont(new Font("Consolas", Font.PLAIN, 11));
        lblBannerRight.setForeground(TEXT_MUTED);

        bannerPanel.add(lblBanner, BorderLayout.WEST);
        bannerPanel.add(lblBannerRight, BorderLayout.EAST);
        return bannerPanel;
    }

    private JButton criarBotaoControle(String texto, boolean primario) {
        JButton btn = new JButton(texto);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btn.setForeground(primario ? Color.WHITE : TEXT_PRIMARY);
        btn.setBackground(primario ? COLOR_ACTIVE_FILL : BG_PANEL);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(primario ? COLOR_ACTIVE_EDGE : BORDER_COLOR, 1),
                new EmptyBorder(5, 11, 5, 11)));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    /** Carrega um novo resultado de análise léxica no visualizador. */
    public void carregarResultado(String codigoFonte, Analisador.Resultado lexico) {
        timer.stop();
        isPlaying = false;
        isCompleted = false;
        hasError = false;
        stepIndex = 0;
        passos = construirPassos(codigoFonte, lexico);
        atualizarUI();
    }

    public void limpar() {
        timer.stop();
        isPlaying = false;
        isCompleted = false;
        hasError = false;
        stepIndex = 0;
        passos = new ArrayList<>();
        atualizarUI();
    }

    private void togglePlay() {
        if (passos.isEmpty()) return;
        if (isPlaying) {
            pararAnimacao();
            return;
        }
        if (isCompleted || hasError || stepIndex >= passos.size() - 1) {
            stepIndex = 0;
            isCompleted = false;
            hasError = false;
        }
        // Se já começa num erro léxico, para imediatamente nele
        if (passos.get(stepIndex).ehErro) {
            hasError = true;
            isPlaying = false;
            atualizarUI();
            return;
        }
        isPlaying = true;
        timer.setDelay(speedMs);
        timer.start();
        atualizarUI();
    }

    private void pararAnimacao() {
        timer.stop();
        isPlaying = false;
        atualizarUI();
    }

    private void avancarPassoTimer() {
        if (passos.isEmpty()) {
            pararAnimacao();
            return;
        }
        int proximo = stepIndex + 1;
        if (proximo < passos.size()) {
            stepIndex = proximo;
            if (passos.get(stepIndex).ehErro) {
                timer.stop();
                isPlaying = false;
                hasError = true;
                isCompleted = false;
            }
        } else {
            timer.stop();
            isPlaying = false;
            if (passos.get(stepIndex).ehErro) {
                hasError = true;
                isCompleted = false;
            } else {
                isCompleted = true;
                hasError = false;
            }
        }
        atualizarUI();
    }

    private void avancarManual() {
        if (passos.isEmpty() || isPlaying) return;
        PassoAFD atual = passos.get(stepIndex);
        if (atual.ehErro) {
            hasError = true;
            atualizarUI();
            return;
        }
        if (stepIndex >= passos.size() - 1) {
            isCompleted = true;
            atualizarUI();
            return;
        }
        stepIndex++;
        if (passos.get(stepIndex).ehErro) {
            hasError = true;
        } else if (stepIndex >= passos.size() - 1) {
            isCompleted = true;
        }
        atualizarUI();
    }

    private void reiniciar() {
        timer.stop();
        isPlaying = false;
        isCompleted = false;
        hasError = false;
        stepIndex = 0;
        atualizarUI();
    }

    private void atualizarUI() {
        btnPlayPause.setText(isPlaying ? "Pausar" : (isCompleted || hasError ? "Repetir" : "Animar AFD"));
        btnPlayPause.setBackground(isPlaying ? new Color(180, 83, 9) : COLOR_ACTIVE_FILL);
        btnPasso.setEnabled(!isPlaying && !passos.isEmpty() && !hasError);
        btnReset.setEnabled(!passos.isEmpty());

        PassoAFD atual = (!passos.isEmpty() && stepIndex < passos.size()) ? passos.get(stepIndex) : null;

        if (passos.isEmpty()) {
            bannerPanel.setBackground(BG_PANEL);
            bannerPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER_COLOR, 1), new EmptyBorder(5, 8, 5, 8)));
            lblBanner.setForeground(TEXT_MUTED);
            lblBanner.setText("Nenhum token carregado. Clique em 'Compilar Tudo (F5)'.");
            lblBannerRight.setText("");
            lblRodape.setText("Nó Ativo: Q0   |   Círculo Duplo = Estado Final   |   Linha Azul = Caminho Percorrido");
        } else if (isCompleted) {
            bannerPanel.setBackground(new Color(14, 52, 36));
            bannerPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(COLOR_FINAL_STROKE, 1), new EmptyBorder(5, 8, 5, 8)));
            lblBanner.setForeground(COLOR_FINAL_STROKE);
            lblBanner.setText("[OK] Análise Concluída com Sucesso! Todos os " + passos.size() + " passos aceitos pelo AFD.");
            lblBannerRight.setForeground(new Color(167, 243, 208));
            lblBannerRight.setText("Passo " + (stepIndex + 1) + "/" + passos.size());
        } else if (hasError && atual != null) {
            bannerPanel.setBackground(new Color(69, 20, 26));
            bannerPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(COLOR_ERROR_STROKE, 1), new EmptyBorder(5, 8, 5, 8)));
            lblBanner.setForeground(COLOR_ERROR_STROKE);
            String msg = (atual.mensagemErro != null && !atual.mensagemErro.isEmpty())
                    ? atual.mensagemErro : "símbolo inválido";
            lblBanner.setText("[ERRO] Análise Interrompida em \"" + atual.lexema + "\" (" + msg + ")");
            lblBannerRight.setForeground(new Color(254, 202, 202));
            lblBannerRight.setText("Linha " + atual.linha + ", Col " + atual.coluna);
        } else if (atual != null) {
            bannerPanel.setBackground(BG_PANEL);
            bannerPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(atual.ehErro ? COLOR_ERROR_STROKE : BORDER_COLOR, 1),
                    new EmptyBorder(5, 8, 5, 8)));
            lblBanner.setForeground(atual.ehErro ? COLOR_ERROR_STROKE : TEXT_PRIMARY);
            lblBanner.setText(String.format("Passo %d de %d:  \"%s\"   [%s]",
                    stepIndex + 1, passos.size(), truncar(atual.lexema, 28), atual.tipo));
            lblBannerRight.setForeground(TEXT_MUTED);
            lblBannerRight.setText("Linha " + atual.linha + ", Col " + atual.coluna);
        }

        if (atual != null) {
            String ativo = atual.caminho.get(atual.caminho.size() - 1);
            String caminhoStr = String.join(" -> ", atual.caminho);
            lblRodape.setText("Nó Ativo: " + ativo + "   |   Caminho: [" + caminhoStr + "]   |   Círculo Duplo = Estado Final");
        }

        canvas.repaint();
    }

    private static String truncar(String s, int max) {
        if (s == null) return "";
        String limpo = s.replace("\n", " ").replace("\r", "");
        return limpo.length() <= max ? limpo : limpo.substring(0, max - 3) + "...";
    }

    /** Constrói a lista ordenada de passos do AFD (tokens + comentários extraídos do código-fonte). */
    private static List<PassoAFD> construirPassos(String fonte, Analisador.Resultado lexico) {
        List<PassoAFD> lista = new ArrayList<>();
        if (lexico != null) {
            for (Token t : lexico.tokens) {
                lista.add(new PassoAFD(
                        t.getLexema(),
                        t.getTipo().name(),
                        t.getLinha(),
                        t.getColuna(),
                        t.ehErro(),
                        t.getMensagemErro(),
                        deduzirCaminho(t)
                ));
            }
        }
        // Extrai comentários válidos do fonte para animar o estado COM na ordem real
        if (fonte != null && !fonte.isEmpty()) {
            extrairComentarios(fonte, lista);
        }
        lista.sort(Comparator.comparingInt((PassoAFD p) -> p.linha).thenComparingInt(p -> p.coluna));
        return lista;
    }

    private static void extrairComentarios(String fonte, List<PassoAFD> destino) {
        int i = 0;
        int n = fonte.length();
        int linha = 1;
        int col = 1;
        while (i < n) {
            char c = fonte.charAt(i);
            // Ignora strings e chars para não confundir /* ou { dentro de literais
            if (c == '"' || c == '\'') {
                char delim = c;
                i++; col++;
                while (i < n && fonte.charAt(i) != delim && fonte.charAt(i) != '\n') {
                    i++; col++;
                }
                if (i < n && fonte.charAt(i) == delim) { i++; col++; }
                continue;
            }
            if (c == '/' && i + 1 < n && fonte.charAt(i + 1) == '*') {
                int lIni = linha, cIni = col;
                int start = i;
                i += 2; col += 2;
                boolean fechou = false;
                while (i < n) {
                    if (fonte.charAt(i) == '*' && i + 1 < n && fonte.charAt(i + 1) == '/') {
                        i += 2; col += 2;
                        fechou = true;
                        break;
                    }
                    if (fonte.charAt(i) == '\n') { linha++; col = 1; } else { col++; }
                    i++;
                }
                if (fechou) {
                    destino.add(new PassoAFD(fonte.substring(start, i), "COMENTARIO", lIni, cIni,
                            false, null, Arrays.asList("Q0", "COMENT_FIM")));
                }
                continue;
            }
            if (c == '\n') { linha++; col = 1; } else { col++; }
            i++;
        }
    }

    private static List<String> deduzirCaminho(Token t) {
        String lex = t.getLexema() != null ? t.getLexema() : "";
        switch (t.getTipo()) {
            case IDENTIFICADOR:
            case PALAVRA_RESERVADA:
                return Arrays.asList("Q0", "ID");
            case NUMERO_INTEIRO:
                return Arrays.asList("Q0", "INT");
            case NUMERO_REAL:
                if (lex.indexOf('e') >= 0 || lex.indexOf('E') >= 0) {
                    if (lex.indexOf('.') >= 0) {
                        return Arrays.asList("Q0", "INT", "REAL_PONTO", "REAL_FRAC", "EXP_DIG");
                    }
                    return Arrays.asList("Q0", "INT", "EXP_DIG");
                }
                return Arrays.asList("Q0", "INT", "REAL_PONTO", "REAL_FRAC");
            case OPERADOR_RELACIONAL:
                if ("<=".equals(lex) || ">=".equals(lex) || "<>".equals(lex)) {
                    return Arrays.asList("Q0", "REL", "REL2");
                }
                if ("<".equals(lex) || ">".equals(lex)) {
                    return Arrays.asList("Q0", "REL");
                }
                return Arrays.asList("Q0", "OPERADOR");
            case OPERADOR_ARITMETICO:
                if ("mod".equalsIgnoreCase(lex)) return Arrays.asList("Q0", "ID");
                return Arrays.asList("Q0", "OPERADOR");
            case OPERADOR_LOGICO:
                return Arrays.asList("Q0", "ID");
            case ATRIBUICAO:
                return Arrays.asList("Q0", "DOIS_PONTOS", "ATRIB");
            case CONSTANTE_STRING:
            case CONSTANTE_CHAR:
                return Arrays.asList("Q0", "STR_CORPO", "STR_FIM");
            case ERRO_LEXICO:
                if (lex.startsWith("\"") || lex.startsWith("'")) {
                    return Arrays.asList("Q0", "STR_CORPO");
                }
                if (lex.startsWith("/*")) {
                    return Arrays.asList("Q0", "COMENT_FIM");
                }
                if (lex.matches("[0-9]+\\..*[eE].*")) {
                    return Arrays.asList("Q0", "INT", "REAL_PONTO", "REAL_FRAC", "EXP_DIG");
                }
                if (lex.matches("[0-9]+[eE].*")) {
                    return Arrays.asList("Q0", "INT", "EXP_DIG");
                }
                if (lex.matches("[0-9]+\\.")) {
                    return Arrays.asList("Q0", "INT", "REAL_PONTO");
                }
                return Collections.singletonList("Q0");
            default:
                if (":".equals(lex)) return Arrays.asList("Q0", "DOIS_PONTOS");
                if (":=".equals(lex)) return Arrays.asList("Q0", "DOIS_PONTOS", "ATRIB");
                return Arrays.asList("Q0", "SIMBOLO");
        }
    }

    /** Canvas Java2D que desenha nós, arestas, auto-laços, setas e rótulos com escala responsiva. */
    private class GrafoCanvas extends JPanel {
        private static final double VIEW_W = 895.0;
        private static final double VIEW_H = 658.0;

        GrafoCanvas() {
            setBackground(BG_DARK);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // Escala proporcional aproveitando ao máximo o espaço do canvas
            double pad = 4.0;
            double availW = Math.max(100, getWidth() - 2 * pad);
            double availH = Math.max(100, getHeight() - 2 * pad);
            double scale = Math.min(availW / VIEW_W, availH / VIEW_H);
            double offsetX = (getWidth() - VIEW_W * scale) / 2.0;
            double offsetY = (getHeight() - VIEW_H * scale) / 2.0;

            g2.translate(offsetX, offsetY);
            g2.scale(scale, scale);

            PassoAFD atual = (!passos.isEmpty() && stepIndex < passos.size()) ? passos.get(stepIndex) : null;
            List<String> seq = (atual != null) ? atual.caminho : Collections.singletonList("Q0");
            boolean ehErro = (atual != null && atual.ehErro);
            String activeNodeId = seq.get(seq.size() - 1);

            Set<String> visitedNodes = new HashSet<>(seq);
            Set<String> activeEdges = new HashSet<>();
            for (int i = 1; i < seq.size(); i++) {
                activeEdges.add(seq.get(i - 1) + "->" + seq.get(i));
            }

            // 1. Seta inicial -> Q0
            NodeDef q0 = nodeMap.get("Q0");
            boolean erroEmQ0 = ehErro && "Q0".equals(activeNodeId);
            Color corInicio = erroEmQ0 ? COLOR_ERROR_STROKE : COLOR_ACTIVE_EDGE;
            g2.setColor(corInicio);
            g2.setStroke(new BasicStroke(2.2f));
            g2.draw(new Line2D.Double(14, q0.y, q0.x - 19, q0.y));
            desenharSeta(g2, 14, q0.y, q0.x - 19, q0.y, corInicio);
            g2.setFont(new Font("Consolas", Font.BOLD, 10));
            g2.drawString("início", 14, (float) (q0.y - 9));

            // 2. Arestas (retas e curvas)
            for (EdgeDef e : edges) {
                NodeDef from = nodeMap.get(e.from);
                NodeDef to = nodeMap.get(e.to);
                if (from == null || to == null) continue;

                boolean isActiveEdge = activeEdges.contains(e.from + "->" + e.to);
                boolean isErrorEdge = isActiveEdge && ehErro;

                Color corLinha = isErrorEdge ? COLOR_ERROR_STROKE
                        : (isActiveEdge ? COLOR_ACTIVE_EDGE : COLOR_EDGE_NORMAL);

                double labelX, labelY;

                if (Math.abs(e.curveOffsetY) > 0.1) {
                    // Aresta curva (ex.: INT -> EXP_DIG passando por baixo)
                    double ctrlX = (from.x + to.x) / 2.0;
                    double ctrlY = (from.y + to.y) / 2.0 + e.curveOffsetY * 2.0;

                    double rFrom = from.isFinal ? 22.0 : 17.0;
                    double rTo = to.isFinal ? 25.0 : 19.0;
                    double angStart = Math.atan2(ctrlY - from.y, ctrlX - from.x);
                    double angEnd = Math.atan2(ctrlY - to.y, ctrlX - to.x);
                    double sx = from.x + Math.cos(angStart) * rFrom;
                    double sy = from.y + Math.sin(angStart) * rFrom;
                    double ex = to.x + Math.cos(angEnd) * rTo;
                    double ey = to.y + Math.sin(angEnd) * rTo;

                    g2.setColor(corLinha);
                    g2.setStroke(new BasicStroke(isActiveEdge ? 3.0f : 1.5f));
                    g2.draw(new QuadCurve2D.Double(sx, sy, ctrlX, ctrlY, ex, ey));
                    desenharSeta(g2, ctrlX, ctrlY, ex, ey, corLinha);

                    // Ponto médio da curva quadrática em t = 0.5
                    labelX = 0.25 * sx + 0.5 * ctrlX + 0.25 * ex;
                    labelY = 0.25 * sy + 0.5 * ctrlY + 0.25 * ey;
                } else {
                    // Aresta reta
                    double dx = to.x - from.x;
                    double dy = to.y - from.y;
                    double dist = Math.hypot(dx, dy);
                    double raioDest = to.isFinal ? 25.0 : 19.0;
                    double endX = to.x - (dx / dist) * raioDest;
                    double endY = to.y - (dy / dist) * raioDest;

                    g2.setColor(corLinha);
                    g2.setStroke(new BasicStroke(isActiveEdge ? 3.0f : 1.5f));
                    g2.draw(new Line2D.Double(from.x, from.y, endX, endY));
                    desenharSeta(g2, from.x, from.y, endX, endY, corLinha);

                    labelX = (from.x + to.x) / 2.0;
                    labelY = (from.y + to.y) / 2.0;
                }

                // Caixa de rótulo
                g2.setFont(new Font("Consolas", isActiveEdge ? Font.BOLD : Font.PLAIN, 9));
                int textW = g2.getFontMetrics().stringWidth(e.label);
                double boxW = Math.max(66, textW + 14);
                double boxH = 16;

                g2.setColor(BG_DARK);
                g2.fill(new RoundRectangle2D.Double(labelX - boxW / 2, labelY - boxH / 2, boxW, boxH, 4, 4));
                g2.setColor(isErrorEdge ? COLOR_ERROR_STROKE : (isActiveEdge ? COLOR_ACTIVE_EDGE : BORDER_COLOR));
                g2.setStroke(new BasicStroke(1.0f));
                g2.draw(new RoundRectangle2D.Double(labelX - boxW / 2, labelY - boxH / 2, boxW, boxH, 4, 4));

                g2.setColor(isErrorEdge ? COLOR_ERROR_STROKE
                        : (isActiveEdge ? new Color(199, 210, 254) : TEXT_MUTED));
                desenharTextoCentralizado(g2, e.label, labelX, labelY + 3);
            }

            // 3. Auto-laços (self-loops)
            for (NodeDef n : nodes) {
                if (n.loopLabel == null) continue;
                boolean isActive = activeNodeId.equals(n.id);
                boolean isVisited = visitedNodes.contains(n.id);
                boolean isErr = isActive && ehErro;

                Color corLoop = isErr ? COLOR_ERROR_STROKE
                        : (isActive ? COLOR_FINAL_STROKE : (isVisited ? COLOR_ACTIVE_EDGE : COLOR_EDGE_NORMAL));

                double rOuter = n.isFinal ? 22.0 : 17.0;
                double dir = n.loopBelow ? 1.0 : -1.0;

                double sx = n.x - 10.0;
                double sy = n.y + dir * (rOuter - 2.0);
                double ex = n.x + 10.0;
                double ey = n.y + dir * (rOuter - 2.0);
                double c1x = n.x - 24.0;
                double c1y = n.y + dir * (rOuter + 28.0);
                double c2x = n.x + 24.0;
                double c2y = n.y + dir * (rOuter + 28.0);

                g2.setColor(corLoop);
                g2.setStroke(new BasicStroke(isActive ? 2.2f : 1.3f));
                g2.draw(new CubicCurve2D.Double(sx, sy, c1x, c1y, c2x, c2y, ex, ey));
                desenharSeta(g2, c2x, c2y, ex, ey, corLoop);

                g2.setFont(new Font("Consolas", isActive ? Font.BOLD : Font.PLAIN, 9));
                g2.setColor(isErr ? COLOR_ERROR_STROKE : (isActive ? COLOR_FINAL_STROKE : TEXT_MUTED));
                double lblY = n.loopBelow ? (n.y + rOuter + 33.0) : (n.y - rOuter - 24.0);
                desenharTextoCentralizado(g2, n.loopLabel, n.x, lblY);
            }

            // 4. Nós
            for (NodeDef n : nodes) {
                boolean isVisited = visitedNodes.contains(n.id);
                boolean isActive = activeNodeId.equals(n.id);
                boolean isStalledError = isActive && ehErro;

                // Círculo duplo para estados finais
                if (n.isFinal) {
                    double rOut = isActive ? 23.0 : (isVisited ? 21.5 : 20.5);
                    Color strokeOut = isStalledError ? COLOR_ERROR_STROKE
                            : (isActive ? COLOR_FINAL_STROKE : (isVisited ? COLOR_ACTIVE_EDGE : COLOR_EDGE_NORMAL));
                    g2.setColor(strokeOut);
                    g2.setStroke(new BasicStroke(2.0f));
                    g2.draw(new Ellipse2D.Double(n.x - rOut, n.y - rOut, rOut * 2, rOut * 2));
                }

                // Círculo principal
                double r = isActive ? 17.5 : 15.0;
                Color fill = isStalledError ? COLOR_ERROR_FILL
                        : (isActive ? (n.isFinal ? COLOR_FINAL_FILL : COLOR_ACTIVE_FILL)
                        : (isVisited ? COLOR_VISITED_FILL : COLOR_NODE_NORMAL));
                Color stroke = isStalledError ? COLOR_ERROR_STROKE
                        : (isActive ? (n.isFinal ? COLOR_FINAL_STROKE : COLOR_ACTIVE_EDGE)
                        : (isVisited ? COLOR_ACTIVE_EDGE : COLOR_EDGE_NORMAL));

                g2.setColor(fill);
                g2.fill(new Ellipse2D.Double(n.x - r, n.y - r, r * 2, r * 2));
                g2.setColor(stroke);
                g2.setStroke(new BasicStroke(isActive ? 2.5f : 1.5f));
                g2.draw(new Ellipse2D.Double(n.x - r, n.y - r, r * 2, r * 2));

                // Nome do estado
                g2.setFont(new Font("Consolas", Font.BOLD, 10));
                g2.setColor(Color.WHITE);
                desenharTextoCentralizado(g2, n.label, n.x, n.y + 4);

                // Legenda abaixo do nó (se o loop for embaixo, empurra um pouco pra baixo)
                g2.setFont(new Font("Segoe UI", isActive ? Font.BOLD : Font.PLAIN, 9));
                g2.setColor(isStalledError ? COLOR_ERROR_STROKE
                        : (isActive ? COLOR_FINAL_STROKE : (isVisited ? new Color(165, 180, 252) : TEXT_MUTED)));
                String legenda = isStalledError ? "[ERRO] Travou" : n.sub;
                double subOffset = (n.loopLabel != null && n.loopBelow) ? 62.0 : 34.0;
                desenharTextoCentralizado(g2, legenda, n.x, n.y + subOffset);
            }

            g2.dispose();
        }

        private void desenharSeta(Graphics2D g2, double x1, double y1, double x2, double y2, Color cor) {
            double angle = Math.atan2(y2 - y1, x2 - x1);
            int len = 8;
            AffineTransform old = g2.getTransform();
            g2.translate(x2, y2);
            g2.rotate(angle);
            Polygon arrow = new Polygon();
            arrow.addPoint(0, 0);
            arrow.addPoint(-len, -4);
            arrow.addPoint(-len, 4);
            g2.setColor(cor);
            g2.fill(arrow);
            g2.setTransform(old);
        }

        private void desenharTextoCentralizado(Graphics2D g2, String texto, double cx, double cy) {
            FontMetrics fm = g2.getFontMetrics();
            int w = fm.stringWidth(texto);
            g2.drawString(texto, (float) (cx - w / 2.0), (float) cy);
        }
    }
}
