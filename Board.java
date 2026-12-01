import java.util.ArrayList;
import java.util.List;

public class Board {
    private final int n;
    private final char[][] cells;

    public Board(int n) {
        if (n < 1 || n > 15) throw new IllegalArgumentException("N must be between 1 and 15.");
        this.n = n;
        this.cells = new char[n][n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++) cells[i][j] = '.';
    }

    private Board(int n, char[][] source) {
        this.n = n;
        this.cells = new char[n][n];
        for (int i = 0; i < n; i++) this.cells[i] = source[i].clone();
    }

    public int size() { return n; }
    public char get(int r, int c) { return cells[r][c]; }
    public boolean isEmpty(int r, int c) { return cells[r][c] == '.'; }

    public boolean play(int r, int c, char symbol) {
        if (r < 0 || r >= n || c < 0 || c >= n || cells[r][c] != '.') return false;
        if (symbol != 'X' && symbol != 'O') return false;
        cells[r][c] = symbol;
        return true;
    }

    public void undo(int r, int c) { cells[r][c] = '.'; }

    public Board copy() { return new Board(n, cells); }

    public List<int[]> legalMoves() {
        List<int[]> moves = new ArrayList<>();
        for (int r = 0; r < n; r++)
            for (int c = 0; c < n; c++)
                if (cells[r][c] == '.') moves.add(new int[]{r, c});
        return moves;
    }

    public boolean hasWon(char s, int m) {
        int[][] dirs = {{0,1},{1,0},{1,1},{1,-1},{-1,0},{0,-1},{-1,-1},{-1,1}};
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                if (cells[r][c] != s) continue;
                for (int[] d : dirs) {
                    int endR = r + (m - 1) * d[0];
                    int endC = c + (m - 1) * d[1];
                    if (endR < 0 || endR >= n || endC < 0 || endC >= n) continue;
                    boolean ok = true;
                    for (int k = 1; k < m; k++) {
                        int rr = r + k * d[0], cc = c + k * d[1];
                        if (cells[rr][cc] != s) { ok = false; break; }
                    }
                    if (ok) return true;
                }
            }
        }
        return false;
    }

    public boolean isFull() {
        for (int r = 0; r < n; r++)
            for (int c = 0; c < n; c++)
                if (cells[r][c] == '.') return false;
        return true;
    }

    public int evaluate(char me, int m) {
        char opponent = me == 'X' ? 'O' : 'X';
        if (hasWon(me, m)) return 1_000_000;
        if (hasWon(opponent, m)) return -1_000_000;

        int score = 0;
        int[][] dirs = {{0,1},{1,0},{1,1},{1,-1}};
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                for (int[] d : dirs) {
                    int er = r + (m - 1) * d[0], ec = c + (m - 1) * d[1];
                    if (er < 0 || er >= n || ec < 0 || ec >= n) continue;
                    int mine = 0, theirs = 0;
                    for (int k = 0; k < m; k++) {
                        char v = cells[r + k*d[0]][c + k*d[1]];
                        if (v == me) mine++;
                        else if (v == opponent) theirs++;
                    }
                    if (mine > 0 && theirs == 0) score += weight(mine);
                    if (theirs > 0 && mine == 0) score -= weight(theirs);
                }
            }
        }
        return score;
    }

    private int weight(int count) {
        int value = 1;
        for (int i = 0; i < count; i++) value *= 8;
        return value;
    }
}
