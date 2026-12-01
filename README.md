# TPRO – Exercise 6: Tic-Tac-Toe (Java)

A two-player Tic-Tac-Toe application on an **N × N** board. The goal is to align **M** symbols in a row, column, or diagonal. The application uses a TCP server and two Java Swing graphical clients.

## Features

- TCP server that accepts two clients and assigns `X` to the first player and `O` to the second.
- Graphical interface built with Java Swing.
- Human mode: players click an empty cell to make a move.
- Optional AI mode using iterative deepening, Minimax, and Alpha-Beta pruning.
- Server-side turn management, move validation, win/draw detection, and move timeout.
- No external Java libraries required.

## Requirements

- Java JDK 17 or newer.
- Windows, Linux, or macOS.
- Three terminal windows to run one server and two clients.

Check that Java is installed:

```bash
java -version
javac -version
```

Both commands should print a Java version. If `javac` is not recognized, install a JDK (not only a JRE) and make sure its `bin` directory is added to `PATH`.

## Project structure

```text
TicTacToe_TPRO_Java/
├── GameServer.java   # TCP server and game coordination
├── GameClient.java   # Swing graphical client
├── Board.java        # Board state, legal moves, win detection, evaluation
├── AIPlayer.java     # Iterative deepening + Minimax + Alpha-Beta
├── README.md
└── .gitignore
```

## Compile

Open a terminal in the project folder (the folder containing the `.java` files).

```bash
javac -encoding UTF-8 *.java
```

If compilation succeeds, Java `.class` files are generated in the same folder.

## Run a human-vs-human game

You need **three terminals**. Keep the server terminal open while the clients are playing.

### Terminal 1 – Start the server

```bash
java GameServer 7 4 10
```

Arguments:

| Argument | Meaning | Example |
|---|---|---:|
| `N` | Board size (`N × N`) | `7` |
| `M` | Number of aligned symbols needed to win | `4` |
| `TMO_seconds` | Maximum time allowed for a move, in seconds | `10` |
| `port` | Optional TCP port; default is `12345` | `12345` |

General syntax:

```bash
java GameServer <N> <M> <TMO_seconds> [port]
```

For example, `java GameServer 7 4 10` starts a 7 × 7 game; four aligned symbols win; each player has 10 seconds per move; the server listens on port 12345.

### Terminal 2 – Start player X

```bash
java GameClient 127.0.0.1 12345 Alice 3 HUMAN
```

### Terminal 3 – Start player O

```bash
java GameClient 127.0.0.1 12345 Bob 3 HUMAN
```

The **first client to connect becomes X** and plays first. The second client becomes O. During their turn, players click an empty cell in their graphical window. The opponent's move appears in both windows.

General syntax:

```bash
java GameClient <host> <port> <name> <HMAX> [HUMAN|AI]
```

| Argument | Meaning | Example |
|---|---|---|
| `host` | Server address | `127.0.0.1` |
| `port` | Server TCP port | `12345` |
| `name` | Player name | `Alice` |
| `HMAX` | Maximum AI search depth | `3` |
| `HUMAN` / `AI` | Select manual play or AI play; defaults to `HUMAN` | `HUMAN` |

## Run AI mode

To let a client choose its moves automatically, replace `HUMAN` with `AI`.

Example: start one AI client as X:

```bash
java GameClient 127.0.0.1 12345 Alice 3 AI
```

Start the second client in another terminal. It can also use `AI` or `HUMAN`:

```bash
java GameClient 127.0.0.1 12345 Bob 3 HUMAN
```

`HMAX` controls the maximum search depth. The AI uses iterative deepening and keeps the best move from the last completed depth if the time limit is reached. Larger depths can require substantially more computation.

## Stop the game

- Close the two graphical client windows.
- In the server terminal, press `Ctrl + C`.

## Git – publish this project on GitHub

### 1. Create a GitHub repository

1. Sign in to [GitHub](https://github.com/).
2. Click **New repository**.
3. Choose a repository name, for example `TPRO-TicTacToe-Java`.
4. Choose Public or Private.
5. For the easiest first push, create it **without** adding a README, `.gitignore`, or license (this project already contains its README and `.gitignore`).
6. Create the repository and copy its HTTPS URL.

### 2. Configure Git identity (only once per computer)

Replace the example values with your GitHub name and email:

```bash
git config --global user.name "Your Name"
git config --global user.email "your-email@example.com"
```

### 3. Initialize Git and make the first commit

Open a terminal in the project folder and run:

```bash
git init
git add .
git status
git commit -m "Initial commit: Java Tic-Tac-Toe game"
```

Check `git status` before committing. The `.class` files are ignored by `.gitignore`; only source files and project documentation should be committed.

### 4. Connect the local project to GitHub and push

Replace the URL below with the HTTPS URL of **your own** GitHub repository:

```bash
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/TPRO-TicTacToe-Java.git
git push -u origin main
```

If Git asks you to authenticate, follow the browser sign-in flow or the Git Credential Manager prompt. GitHub no longer accepts your account password as the HTTPS Git password; use the authentication method GitHub offers.

### 5. Push future changes

After editing the code:

```bash
git status
git add .
git commit -m "Describe your changes"
git push
```

Useful Git commands:

```bash
git status          # Show changed and untracked files
git add .           # Stage all changes in this project
git diff            # Show unstaged changes
git log --oneline   # Show commit history
git remote -v       # Show the configured GitHub remote
git pull            # Download and integrate remote changes
```

## Application protocol (this project's server and clients)

Messages are line-based (each message ends with a newline). The project uses this protocol:

| Direction | Message | Purpose |
|---|---|---|
| Client → Server | `playerName` | Register the player's name |
| Server → Client | `PARAMS N M TMO SYMBOL` | Send game settings and assigned symbol |
| Server → active client | `YOURTURN` | Ask the player to play |
| Server → waiting client | `WAIT` | Tell the player to wait |
| Client → Server | `MOVE row column` | Send a move |
| Server → both clients | `MOVE SYMBOL row column` | Broadcast a move |
| Server → both clients | `GAMEOVER result reason` | Announce the end of the game |

Board coordinates are **zero-based**: the first row and first column are `0`.

`GAMEOVER result` is interpreted as:

- `1`: X wins
- `0`: draw
- `-1`: O wins

## Important compatibility note

This repository contains a self-contained Java server and Java clients that use the protocol described above. It is not automatically guaranteed to communicate with an instructor-provided server if that server uses different message strings or a different message format. If the assignment provides original C server/client files or a precise protocol specification, compare the messages and adapt `GameClient.java` (and, if necessary, `GameServer.java`) accordingly.

## Algorithms

- **Iterative deepening:** search depth 1, then 2, and so on, up to `HMAX`.
- **Minimax:** alternates between maximizing the current player's score and minimizing the opponent's score.
- **Alpha-Beta pruning:** cuts branches that cannot improve the current decision.
- **Evaluation:** estimates the potential of unblocked lines of length `M`.

## Limitations

- The project is designed for two players and one game per server process.
- The evaluation function is a simple educational heuristic, not a tournament-level strategy.
- Search complexity grows quickly with board size. Increase `HMAX` carefully.
- For a remote two-computer game, the server must be reachable over the network and the client must use the server computer's IP address instead of `127.0.0.1`. The firewall must allow the chosen TCP port.
