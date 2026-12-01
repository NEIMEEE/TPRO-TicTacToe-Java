import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.*;

public class GameClient {
    private JFrame frame;
    private JPanel gridPanel;
    private JLabel status;
    private JButton[][] buttons;
    private Board board;
    private char symbol;
    private int n, m, tmo, hmax;
    private boolean myTurn = false;
    private PrintWriter out;
    private BufferedReader in;
    private AIPlayer ai;
    private String playerName;
    private boolean humanMode = true;
    private boolean movePending = false;

    private static class CellButton extends JButton {
        private char mark = ' ';

        CellButton() {
            setText("");
            setFocusPainted(false);
            setOpaque(true);
            setContentAreaFilled(true);
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createLineBorder(Color.GRAY, 1));
        }

        void setMark(char mark) {
            this.mark = mark;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (mark == 'X' || mark == 'O') {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setFont(new Font("Arial", Font.BOLD, 34));
                g2.setColor(mark == 'X' ? new Color(25, 85, 200) : new Color(200, 45, 45));
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(String.valueOf(mark))) / 2;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(String.valueOf(mark), x, y);
                g2.dispose();
            }
        }
    }

    public GameClient(String host, int port, String name, int hmax, boolean humanMode) {
        this.playerName = name;
        this.hmax = hmax;
        this.humanMode = humanMode;
        this.ai = new AIPlayer();
        connect(host, port);
    }

    private void connect(String host, int port) {
        try {
            Socket socket = new Socket();
            socket.connect(new InetSocketAddress(host, port), 5000);
            socket.setTcpNoDelay(true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);
            out.println(playerName);

            String params = in.readLine();
            if (params == null || !params.startsWith("PARAMS ")) throw new IOException("Invalid server response: " + params);
            String[] p = params.split("\\s+");
            n = Integer.parseInt(p[1]);
            m = Integer.parseInt(p[2]);
            tmo = Integer.parseInt(p[3]);
            symbol = p[4].charAt(0);
            board = new Board(n);
            SwingUtilities.invokeLater(this::buildGUI);
            new Thread(this::listenLoop, "server-listener").start();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null, "Cannot connect: " + ex.getMessage(),
                    "Connection error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void buildGUI() {
        frame = new JFrame("TPRO Tic-Tac-Toe — " + playerName + " (" + symbol + ")");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout(10, 10));
        status = new JLabel("Connected as " + symbol + " — waiting for the game...", SwingConstants.CENTER);
        status.setFont(new Font("SansSerif", Font.BOLD, 16));
        frame.add(status, BorderLayout.NORTH);

        gridPanel = new JPanel(new GridLayout(n, n, 4, 4));
        gridPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        buttons = new JButton[n][n];
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                final int rr = r, cc = c;
                CellButton b = new CellButton();
                b.setPreferredSize(new Dimension(64, 64));
                b.setEnabled(false);
                b.addActionListener(e -> sendHumanMove(rr, cc));
                buttons[r][c] = b;
                gridPanel.add(b);
            }
        }
        frame.add(gridPanel, BorderLayout.CENTER);
        JLabel footer = new JLabel("N=" + n + "   M=" + m + "   TMO=" + tmo + " s   HMAX=" + hmax,
                SwingConstants.CENTER);
        frame.add(footer, BorderLayout.SOUTH);
        frame.pack();
        frame.setMinimumSize(new Dimension(420, 460));
        frame.setLocationByPlatform(true);
        frame.setVisible(true);
        refreshBoard();
    }

    private void listenLoop() {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                String msg = line;
                if (msg.startsWith("YOURTURN")) {
                    myTurn = true;
                    movePending = false;
                    SwingUtilities.invokeLater(() -> {
                        setStatus(humanMode ? "Your turn (" + symbol + ") — click an empty cell."
                                : "Your turn (" + symbol + ") — AI is thinking...");
                        refreshBoard();
                    });
                    if (!humanMode) makeAIMove();
                } else if (msg.startsWith("WAIT")) {
                    myTurn = false;
                    SwingUtilities.invokeLater(() -> {
                        setStatus("Opponent's turn — waiting...");
                        refreshBoard();
                    });
                } else if (msg.startsWith("MOVE ")) {
                    String[] p = msg.split("\\s+");
                    char s = p[1].charAt(0);
                    int r = Integer.parseInt(p[2]), c = Integer.parseInt(p[3]);
                    SwingUtilities.invokeLater(() -> {
                        board.play(r, c, s);
                        refreshBoard();
                    });
                } else if (msg.startsWith("GAMEOVER ")) {
                    String[] p = msg.split("\\s+");
                    int result = Integer.parseInt(p[1]);
                    String reason = p.length > 2 ? p[2] : "";
                    String outcome = result == 0 ? "Draw" :
                            ((result == 1 && symbol == 'X') || (result == -1 && symbol == 'O') ? "You won!" : "You lost.");
                    SwingUtilities.invokeLater(() -> {
                        setStatus("Game over — " + outcome + " (" + reason + ")");
                        JOptionPane.showMessageDialog(frame, outcome + "\nReason: " + reason);
                    });
                    break;
                }
            }
        } catch (Exception ex) {
            SwingUtilities.invokeLater(() -> setStatus("Connection closed: " + ex.getMessage()));
        }
    }

    private void sendHumanMove(int row, int col) {
        if (!humanMode || !myTurn || movePending || !board.isEmpty(row, col)) return;
        movePending = true;
        myTurn = false;
        out.println("MOVE " + row + " " + col);
        setStatus("Move sent: (" + row + ", " + col + ") — waiting for server...");
        refreshBoard();
    }

    private void makeAIMove() {
        // Search runs away from the Swing event-dispatch thread.
        new Thread(() -> {
            int searchSeconds = Math.max(1, tmo - 1); // Keep one second to transmit the move.
            int[] move = ai.chooseMove(board.copy(), symbol, m, hmax, searchSeconds);
            if (move == null) return;
            out.println("MOVE " + move[0] + " " + move[1]);
            SwingUtilities.invokeLater(() -> setStatus("Move sent: (" + move[0] + ", " + move[1] +
                    ") — explored " + ai.getNodes() + " nodes"));
        }, "ai-search").start();
    }

    private void refreshBoard() {
        if (buttons == null) return;
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                char v = board.get(r, c);
                ((CellButton) buttons[r][c]).setMark(v == '.' ? ' ' : v);
                buttons[r][c].setEnabled(humanMode && myTurn && !movePending && v == '.');
            }
        }
    }

    private void setStatus(String s) {
        if (status != null) status.setText(s);
    }

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "127.0.0.1";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 12345;
        String name = args.length > 2 ? args[2] : "JavaClient";
        int hmax = args.length > 3 ? Integer.parseInt(args[3]) : 3;
        boolean humanMode = args.length <= 4 || !args[4].equalsIgnoreCase("AI");
        new GameClient(host, port, name, hmax, humanMode);
    }
}
