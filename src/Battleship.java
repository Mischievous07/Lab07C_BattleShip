import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

/**
 * Battleship.java
 *
 *
 *
 * Compile: javac Battleship.java
 * Run:     java Battleship
 */
public class Battleship {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.start();
        });
    }
}

/* -------------------------
   Model classes
   ------------------------- */

enum ShotResult {
    HIT, MISS, ALREADY, SUNK, WIN, LOSE
}

class BattleshipGame {
    public static final int SIZE = 10;
    private Board board;
    private List<Ship> ships;
    private int missCounter;   // consecutive misses
    private int strikeCounter; // increments when missCounter reaches 5
    private int totalMiss;
    private int totalHit;

    // ship sizes descending
    private final int[] SHIP_SIZES = {5, 4, 3, 3, 2};

    public BattleshipGame() {
        resetGame();
    }

    public void resetGame() {
        board = new Board(SIZE);
        ships = new ArrayList<>();
        missCounter = 0;
        strikeCounter = 0;
        totalMiss = 0;
        totalHit = 0;
        placeShipsRandomly();
    }

    private void placeShipsRandomly() {
        // Place ships in descending order
        Random rnd = new Random();
        for (int size : SHIP_SIZES) {
            boolean placed = false;
            int tries = 0;
            while (!placed) {
                tries++;
                if (tries > 10000) {
                    // should not happen, but reset board and start over to avoid infinite loops
                    board = new Board(SIZE);
                    ships.clear();
                    tries = 0;
                }
                boolean horizontal = rnd.nextBoolean();
                int r = rnd.nextInt(SIZE);
                int c = rnd.nextInt(SIZE);

                // adjust start so ship fits
                if (horizontal) {
                    if (c + size > SIZE) c = SIZE - size;
                } else {
                    if (r + size > SIZE) r = SIZE - size;
                }

                // find random start positions along the chosen row/col that fit and are free
                // to make it more random, choose start offset within allowable positions
                List<int[]> possibleStarts = new ArrayList<>();
                if (horizontal) {
                    for (int startC = 0; startC <= SIZE - size; startC++) {
                        boolean ok = true;
                        for (int cc = startC; cc < startC + size; cc++) {
                            if (board.getCell(r, cc).isOccupied()) {
                                ok = false; break;
                            }
                        }
                        if (ok) possibleStarts.add(new int[]{r, startC});
                    }
                } else {
                    for (int startR = 0; startR <= SIZE - size; startR++) {
                        boolean ok = true;
                        for (int rr = startR; rr < startR + size; rr++) {
                            if (board.getCell(rr, c).isOccupied()) {
                                ok = false; break;
                            }
                        }
                        if (ok) possibleStarts.add(new int[]{startR, c});
                    }
                }

                if (possibleStarts.isEmpty()) {
                    // randomize different row/col next iteration
                    continue;
                } else {
                    int[] pick = possibleStarts.get(rnd.nextInt(possibleStarts.size()));
                    Ship ship = new Ship(size);
                    if (horizontal) {
                        int rr = pick[0];
                        for (int cc = pick[1]; cc < pick[1] + size; cc++) {
                            Cell cell = board.getCell(rr, cc);
                            cell.setShip(ship);
                            ship.addCell(cell);
                        }
                    } else {
                        int cc = pick[1];
                        for (int rr = pick[0]; rr < pick[0] + size; rr++) {
                            Cell cell = board.getCell(rr, cc);
                            cell.setShip(ship);
                            ship.addCell(cell);
                        }
                    }
                    ships.add(ship);
                    placed = true;
                }
            }
        }
    }

    public ShotResult processShot(int row, int col) {
        Cell cell = board.getCell(row, col);
        if (cell.isFired()) {
            return ShotResult.ALREADY;
        }
        cell.fire();
        if (cell.isOccupied()) {
            totalHit++;
            missCounter = 0;
            Ship ship = cell.getShip();
            boolean justSunk = ship.registerHit();
            if (justSunk) {
                if (totalHit == totalShipCells()) {
                    return ShotResult.WIN;
                } else {
                    return ShotResult.SUNK;
                }
            } else {
                return ShotResult.HIT;
            }
        } else {
            // miss
            totalMiss++;
            missCounter++;
            if (missCounter >= 5) {
                // strike
                strikeCounter++;
                missCounter = 0;
                if (strikeCounter >= 3) {
                    return ShotResult.LOSE;
                } else {
                    return ShotResult.MISS;
                }
            } else {
                return ShotResult.MISS;
            }
        }
    }

    private int totalShipCells() {
        int total = 0;
        for (int s : SHIP_SIZES) total += s;
        return total;
    }

    // getters for UI
    public int getMissCounter() { return missCounter; }
    public int getStrikeCounter() { return strikeCounter; }
    public int getTotalMiss() { return totalMiss; }
    public int getTotalHit() { return totalHit; }
    public Board getBoard() { return board; }
    public List<Ship> getShips() { return ships; }
}

/* Board holds cells */
class Board {
    private final int size;
    private final Cell[][] cells;

    public Board(int size) {
        this.size = size;
        cells = new Cell[size][size];
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                cells[r][c] = new Cell(r, c);
            }
        }
    }

    public Cell getCell(int r, int c) {
        return cells[r][c];
    }

    public void reset() {
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                cells[r][c].reset();
            }
        }
    }
}

/* Cell represents one square */
class Cell {
    private final int row, col;
    private Ship ship;
    private boolean fired;

    public Cell(int r, int c) {
        this.row = r; this.col = c;
        this.ship = null;
        this.fired = false;
    }

    public boolean isOccupied() { return ship != null; }
    public boolean isFired() { return fired; }
    public void setShip(Ship s) { this.ship = s; }
    public Ship getShip() { return ship; }
    public void fire() { fired = true; }
    public void reset() { ship = null; fired = false; }
}

/* Ship class */
class Ship {
    private final int size;
    private final List<Cell> cells;
    private int hits;

    public Ship(int size) {
        this.size = size;
        this.cells = new ArrayList<>();
        this.hits = 0;
    }

    public void addCell(Cell c) {
        cells.add(c);
    }

    /**
     * Register a hit on the ship (one of its cells was fired on).
     * Returns true if this call caused the ship to be sunk.
     */
    public boolean registerHit() {
        hits++;
        return isSunk();
    }

    public boolean isSunk() {
        return hits >= size;
    }

    public int getSize() { return size; }
}

/* -------------------------
   View / Controller - Swing UI
   ------------------------- */

class MainFrame extends JFrame {
    private final BoardPanel boardPanel;
    private final StatusPanel statusPanel;
    private final JButton playAgainButton;
    private final JButton quitButton;
    private final GameController controller;

    public MainFrame() {
        super("Battleship - Single Player");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(900, 700);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // instantiate controller AFTER panels so controller can reference them
        boardPanel = new BoardPanel();
        statusPanel = new StatusPanel();

        this.controller = new GameController(this, boardPanel, statusPanel);

        boardPanel.setCellListener(controller::handleCellClick);

        JPanel rightPanel = new JPanel();
        rightPanel.setLayout(new BorderLayout(10,10));
        rightPanel.add(statusPanel.getPanel(), BorderLayout.NORTH);

        JPanel buttons = new JPanel();
        buttons.setLayout(new GridLayout(2,1,5,5));
        playAgainButton = new JButton("Play Again");
        quitButton = new JButton("Quit");
        buttons.add(playAgainButton);
        buttons.add(quitButton);

        rightPanel.add(buttons, BorderLayout.SOUTH);

        add(boardPanel.getPanel(), BorderLayout.CENTER);
        add(rightPanel, BorderLayout.EAST);

        // listeners
        playAgainButton.addActionListener(e -> controller.playAgain());
        quitButton.addActionListener(e -> controller.quit());

        // Confirm on close
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                controller.quit();
            }
        });
    }

    public void start() {
        setVisible(true);
        controller.startGame();
    }
}

class BoardPanel {
    private final JPanel panel;
    private final JButton[][] buttons;
    private final int size = BattleshipGame.SIZE;

    public BoardPanel() {
        panel = new JPanel(new GridLayout(size, size));
        buttons = new JButton[size][size];

        Font f = new Font(Font.MONOSPACED, Font.BOLD, 14);

        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                JButton b = new JButton("~"); // blank wave character
                b.setFont(f);
                b.setFocusPainted(false);
                b.setMargin(new Insets(1,1,1,1));
                b.setBackground(new Color(173, 216, 230)); // light blue
                buttons[r][c] = b;
                panel.add(b);
            }
        }
    }

    public JPanel getPanel() { return panel; }

    /** Install a callback to be invoked on cell click with (row,col) */
    public void setCellListener(BiCellListener listener) {
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                final int rr = r, cc = c;
                JButton b = buttons[r][c];
                // remove previous listeners
                for (ActionListener al : b.getActionListeners()) b.removeActionListener(al);
                b.addActionListener(e -> listener.cellClicked(rr, cc));
            }
        }
    }

    public void updateCellToHit(int row, int col) {
        JButton b = buttons[row][col];
        b.setText("X");
        b.setEnabled(false);
        b.setForeground(Color.WHITE);
        b.setBackground(new Color(200, 30, 30)); // red-ish
    }

    public void updateCellToMiss(int row, int col) {
        JButton b = buttons[row][col];
        b.setText("M");
        b.setEnabled(false);
        b.setForeground(Color.BLACK);
        b.setBackground(new Color(255, 223, 85)); // yellow-ish
    }

    public void resetAll() {
        for (int r = 0; r < size; r++) {
            for (int c=0;c<size;c++) {
                JButton b = buttons[r][c];
                b.setText("~");
                b.setEnabled(true);
                b.setBackground(new Color(173, 216, 230));
                b.setForeground(Color.BLACK);
            }
        }
    }
}

/* Functional interface for callbacks */
interface BiCellListener {
    void cellClicked(int r, int c);
}

class StatusPanel {
    private final JPanel panel;
    private final JLabel missLabel;
    private final JLabel strikeLabel;
    private final JLabel totalMissLabel;
    private final JLabel totalHitLabel;

    public StatusPanel() {
        panel = new JPanel();
        panel.setLayout(new GridLayout(8,1,5,5));
        panel.setBorder(BorderFactory.createTitledBorder("Status"));

        missLabel = new JLabel("MISS (consecutive): 0");
        strikeLabel = new JLabel("STRIKE: 0");
        totalMissLabel = new JLabel("TOTAL MISS: 0");
        totalHitLabel = new JLabel("TOTAL HIT: 0");

        panel.add(new JLabel("Counters:"));
        panel.add(missLabel);
        panel.add(strikeLabel);
        panel.add(new JSeparator());
        panel.add(totalMissLabel);
        panel.add(totalHitLabel);
    }

    public JPanel getPanel() { return panel; }

    public void update(int miss, int strike, int tMiss, int tHit) {
        missLabel.setText("MISS (consecutive): " + miss);
        strikeLabel.setText("STRIKE: " + strike);
        totalMissLabel.setText("TOTAL MISS: " + tMiss);
        totalHitLabel.setText("TOTAL HIT: " + tHit);
    }

    public void reset() {
        update(0,0,0,0);
    }
}

/* GameController connects model and UI */
class GameController {
    private BattleshipGame game;
    private final MainFrame frame; // for dialogs
    private final BoardPanel boardPanel;
    private final StatusPanel statusPanel;

    public GameController(MainFrame frame, BoardPanel bp, StatusPanel sp) {
        this.frame = frame;
        this.boardPanel = bp;
        this.statusPanel = sp;
        game = new BattleshipGame();
    }

    public void startGame() {
        game.resetGame();
        boardPanel.resetAll();
        updateStatus();
    }

    public void handleCellClick(int row, int col) {
        ShotResult result = game.processShot(row, col);

        switch (result) {
            case ALREADY:
                // Should not happen as we disable buttons after click, but safe
                JOptionPane.showMessageDialog(frame, "This cell was already fired at.", "Info", JOptionPane.INFORMATION_MESSAGE);
                break;
            case HIT:
                boardPanel.updateCellToHit(row, col);
                updateStatus();
                break;
            case SUNK:
                boardPanel.updateCellToHit(row, col);
                updateStatus();
                JOptionPane.showMessageDialog(frame, "You sunk a ship!", "Sunk", JOptionPane.INFORMATION_MESSAGE);
                break;
            case WIN:
                boardPanel.updateCellToHit(row, col);
                updateStatus();
                int winChoice = JOptionPane.showConfirmDialog(frame, "You sank all ships! You win! Play again?", "Victory", JOptionPane.YES_NO_OPTION);
                if (winChoice == JOptionPane.YES_OPTION) {
                    startGame();
                } else {
                    // exit or leave? We'll reset board to initial empty state and close.
                    System.exit(0);
                }
                break;
            case MISS:
                boardPanel.updateCellToMiss(row, col);
                // If strike was just incremented to 3, processShot would have returned LOSE. So MISS here is normal.
                updateStatus();
                break;
            case LOSE:
                boardPanel.updateCellToMiss(row, col);
                updateStatus();
                int loseChoice = JOptionPane.showConfirmDialog(frame, "Three strikes! You lose. Play again?", "Defeat", JOptionPane.YES_NO_OPTION);
                if (loseChoice == JOptionPane.YES_OPTION) {
                    startGame();
                } else {
                    System.exit(0);
                }
                break;
        }
    }

    public void playAgain() {
        int ans = JOptionPane.showConfirmDialog(frame, "Are you sure you want to start a new game?", "Play Again", JOptionPane.YES_NO_OPTION);
        if (ans == JOptionPane.YES_OPTION) {
            startGame();
        }
    }

    public void quit() {
        int ans = JOptionPane.showConfirmDialog(frame, "Are you sure you want to quit?", "Quit", JOptionPane.YES_NO_CANCEL_OPTION);
        if (ans == JOptionPane.YES_OPTION) {
            System.exit(0);
        } else if (ans == JOptionPane.NO_OPTION) {
            // start a new game if user chooses "No" (meaning 'No, don't quit' -> they wanted replay per prompt)
            startGame();
        } // cancel = do nothing
    }

    private void updateStatus() {
        statusPanel.update(game.getMissCounter(), game.getStrikeCounter(), game.getTotalMiss(), game.getTotalHit());
    }
}
