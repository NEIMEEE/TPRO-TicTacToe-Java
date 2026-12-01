import java.io.*;
import java.net.*;
import java.util.concurrent.*;

public class GameServer {
    private final int n, m, tmo, port;
    private final ExecutorService pool = Executors.newCachedThreadPool();

    public GameServer(int n, int m, int tmo, int port) {
        this.n = n; this.m = m; this.tmo = tmo; this.port = port;
    }

    public void start() throws IOException {
        try (ServerSocket server = new ServerSocket(port)) {
            System.out.println("Server listening on port " + port);
            System.out.println("Waiting for two clients...");
            Socket xSocket = server.accept();
            System.out.println("Client X connected.");
            Socket oSocket = server.accept();
            System.out.println("Client O connected.");
            xSocket.setTcpNoDelay(true);
            oSocket.setTcpNoDelay(true);
            try (Player x = new Player(xSocket, 'X');
                 Player o = new Player(oSocket, 'O')) {
                String xName = x.in.readLine();
                String oName = o.in.readLine();
                if (xName == null || oName == null) throw new IOException("A client disconnected during registration.");

                x.send("PARAMS " + n + " " + m + " " + tmo + " X");
                o.send("PARAMS " + n + " " + m + " " + tmo + " O");
                System.out.println(xName + " is X; " + oName + " is O.");

                Board board = new Board(n);
                char current = 'X';
                while (true) {
                    Player active = current == 'X' ? x : o;
                    Player waiting = current == 'X' ? o : x;
                    active.send("YOURTURN");
                    waiting.send("WAIT");
                    Future<String> future = pool.submit(active.in::readLine);
                    String line;
                    try {
                        line = future.get(tmo, TimeUnit.SECONDS);
                    } catch (TimeoutException e) {
                        future.cancel(true);
                        finish(x, o, current == 'X' ? -1 : 1, "TIMEOUT");
                        break;
                    } catch (ExecutionException e) {
                        finish(x, o, current == 'X' ? -1 : 1, "DISCONNECT");
                        break;
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        finish(x, o, current == 'X' ? -1 : 1, "SERVER_INTERRUPTED");
                        break;
                    }
                    if (line == null) {
                        finish(x, o, current == 'X' ? -1 : 1, "DISCONNECT");
                        break;
                    }

                    String[] p = line.trim().split("\\s+");
                    if (p.length != 3 || !p[0].equals("MOVE")) {
                        finish(x, o, current == 'X' ? -1 : 1, "ILLEGAL");
                        break;
                    }
                    int r, c;
                    try { r = Integer.parseInt(p[1]); c = Integer.parseInt(p[2]); }
                    catch (NumberFormatException ex) {
                        finish(x, o, current == 'X' ? -1 : 1, "ILLEGAL");
                        break;
                    }
                    if (!board.play(r, c, current)) {
                        finish(x, o, current == 'X' ? -1 : 1, "ILLEGAL");
                        break;
                    }

                    String moveMessage = "MOVE " + current + " " + r + " " + c;
                    x.send(moveMessage);
                    o.send(moveMessage);

                    if (board.hasWon(current, m)) {
                        finish(x, o, current == 'X' ? 1 : -1, "WIN_" + current);
                        break;
                    }
                    if (board.isFull()) {
                        finish(x, o, 0, "DRAW");
                        break;
                    }
                    current = current == 'X' ? 'O' : 'X';
                }
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private void finish(Player x, Player o, int result, String reason) {
        String msg = "GAMEOVER " + result + " " + reason;
        try { x.send(msg); } catch (Exception ignored) {}
        try { o.send(msg); } catch (Exception ignored) {}
        System.out.println(msg);
    }

    private static class Player implements Closeable {
        final Socket socket;
        final BufferedReader in;
        final PrintWriter out;
        Player(Socket socket, char symbol) throws IOException {
            this.socket = socket;
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);
        }
        void send(String s) { out.println(s); }
        public void close() throws IOException { socket.close(); }
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 3 || args.length > 4) {
            System.out.println("Usage: java GameServer <N> <M> <TMO_seconds> [port]");
            System.out.println("Example: java GameServer 7 4 10 12345");
            return;
        }
        int n = Integer.parseInt(args[0]);
        int m = Integer.parseInt(args[1]);
        int tmo = Integer.parseInt(args[2]);
        int port = args.length == 4 ? Integer.parseInt(args[3]) : 12345;
        if (m < 1 || m > n || tmo < 1 || port < 1 || port > 65535)
            throw new IllegalArgumentException("Require 1 <= M <= N, TMO >= 1, and a valid port.");
        new GameServer(n, m, tmo, port).start();
    }
}
