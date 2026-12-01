import java.util.List;

public class AIPlayer {
    private static final int INF = 2_000_000;
    private long deadline;
    private boolean timedOut;
    private int nodes;
    private int bestRow, bestCol;

    public int[] chooseMove(Board board, char symbol, int m, int maxDepth, int timeLimitSeconds) {
        List<int[]> legal = board.legalMoves();
        if (legal.isEmpty()) return null;

        // Always keep a legal fallback in case the time limit is extremely short.
        int[] fallback = legal.get(0);
        bestRow = fallback[0];
        bestCol = fallback[1];
        deadline = System.nanoTime() + Math.max(1, timeLimitSeconds) * 1_000_000_000L;
        nodes = 0;

        for (int depth = 1; depth <= Math.max(1, maxDepth); depth++) {
            timedOut = false;
            int localBestR = bestRow, localBestC = bestCol;
            int bestValue = -INF;
            int alpha = -INF, beta = INF;
            try {
                for (int[] move : orderedMoves(board)) {
                    checkTime();
                    board.play(move[0], move[1], symbol);
                    int value = minimax(board, depth - 1, false, symbol, m, alpha, beta);
                    board.undo(move[0], move[1]);
                    if (value > bestValue) {
                        bestValue = value;
                        localBestR = move[0];
                        localBestC = move[1];
                    }
                    alpha = Math.max(alpha, bestValue);
                }
                // Publish only a fully completed iteration.
                bestRow = localBestR;
                bestCol = localBestC;
                if (Math.abs(bestValue) >= 1_000_000) break;
            } catch (SearchTimeout ex) {
                break;
            }
        }
        return new int[]{bestRow, bestCol};
    }

    private int minimax(Board b, int depth, boolean maximizing, char me, int m, int alpha, int beta) {
        checkTime();
        nodes++;
        char opponent = me == 'X' ? 'O' : 'X';
        if (b.hasWon(me, m)) return 1_000_000 + depth;
        if (b.hasWon(opponent, m)) return -1_000_000 - depth;
        if (b.isFull() || depth == 0) return b.evaluate(me, m);

        char current = maximizing ? me : opponent;
        if (maximizing) {
            int value = -INF;
            for (int[] move : orderedMoves(b)) {
                checkTime();
                b.play(move[0], move[1], current);
                value = Math.max(value, minimax(b, depth - 1, false, me, m, alpha, beta));
                b.undo(move[0], move[1]);
                alpha = Math.max(alpha, value);
                if (alpha >= beta) break; // beta cut
            }
            return value;
        } else {
            int value = INF;
            for (int[] move : orderedMoves(b)) {
                checkTime();
                b.play(move[0], move[1], current);
                value = Math.min(value, minimax(b, depth - 1, true, me, m, alpha, beta));
                b.undo(move[0], move[1]);
                beta = Math.min(beta, value);
                if (alpha >= beta) break; // alpha cut
            }
            return value;
        }
    }

    private List<int[]> orderedMoves(Board b) {
        List<int[]> moves = b.legalMoves();
        int center = b.size() / 2;
        moves.sort((a, c) -> {
            int da = Math.abs(a[0]-center) + Math.abs(a[1]-center);
            int dc = Math.abs(c[0]-center) + Math.abs(c[1]-center);
            return Integer.compare(da, dc);
        });
        return moves;
    }

    private void checkTime() {
        if (System.nanoTime() >= deadline) throw new SearchTimeout();
    }

    public int getNodes() { return nodes; }

    private static class SearchTimeout extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
