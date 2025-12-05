import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import javax.swing.*;

public class Game2048Enhanced extends JPanel {
    private static final int TILE_SIZE = 100;
    private static final int TILE_MARGIN = 15;
    private static final int GRID_SIZE = 4;
    
    private int[][] tiles;
    private int score;
    private int bestScore;
    private int moveCount;
    private boolean win;
    private boolean lose;
    private Random random;
    
    // Timer Logic
    private boolean timerMode = false;
    private long gameStartTime;
    private long gameDuration = 600000; // 2 minutes (120,000 ms) ---> 10 min
    private Timer gameTimer;
    
    // Power-Ups
    private int shufflePowerUps = 1;
    private int duplicatePowerUps = 1;
    private int deletePowerUps = 1;
    private int swapPowerUps = 1;
    private int movesUntilRecharge = 10;
    
    // Interaction State
    private boolean selectingForSwap = false;
    private Point firstSwapTile = null;
    
    // Visuals
    private static final Color BG_COLOR = new Color(0xbbada0);
    private static final Color[] TILE_COLORS = {
        new Color(0xcdc1b4), new Color(0xeee4da), new Color(0xede0c8),
        new Color(0xf2b179), new Color(0xf59563), new Color(0xf67c5f),
        new Color(0xf65e3b), new Color(0xedcf72), new Color(0xedcc61),
        new Color(0xedc850), new Color(0xedc53f), new Color(0xedc22e),
        new Color(0x3c3a32)
    };
    
    public Game2048Enhanced() {
        setPreferredSize(new Dimension(700, 750));
        setBackground(new Color(0xfaf8ef));
        setFocusable(true);
        
        random = new Random();
        tiles = new int[GRID_SIZE][GRID_SIZE];
        
        // Timer for real-time updates (Timer Mode)
        // This fires every 100ms to update the UI and check for time-out
        gameTimer = new Timer(100, e -> {
            if (timerMode && !lose && !win) {
                long elapsed = System.currentTimeMillis() - gameStartTime;
                if (elapsed >= gameDuration) {
                    lose = true; // Time is up!
                    gameTimer.stop();
                }
                repaint();
            }
        });

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (lose || win) {
                    if (e.getKeyCode() == KeyEvent.VK_R) resetGame();
                    return;
                }
                
                boolean moved = false;
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_LEFT:  case KeyEvent.VK_A: moved = moveLeft(); break;
                    case KeyEvent.VK_RIGHT: case KeyEvent.VK_D: moved = moveRight(); break;
                    case KeyEvent.VK_UP:    case KeyEvent.VK_W: moved = moveUp(); break;
                    case KeyEvent.VK_DOWN:  case KeyEvent.VK_S: moved = moveDown(); break;
                    
                    case KeyEvent.VK_R: resetGame(); return;
                    case KeyEvent.VK_T: toggleTimerMode(); return;
                    
                    // Power-Ups
                    case KeyEvent.VK_1: usePowerUp("shuffle"); return;
                    case KeyEvent.VK_2: usePowerUp("duplicate"); return;
                    case KeyEvent.VK_3: usePowerUp("delete"); return;
                    case KeyEvent.VK_4: usePowerUp("swap"); return;
                }
                
                if (moved) {
                    moveCount++;
                    addRandomTile();
                    checkPowerUpRecharge(); // Check if we should add power-ups
                    checkGameState();
                    repaint();
                } else {
                    checkGameState();
                    repaint();
                }
            }
        });
        
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (selectingForSwap) {
                    handleSwapClick(e.getX(), e.getY());
                }
            }
        });
        
        resetGame();
    }
    
    private void toggleTimerMode() {
        timerMode = !timerMode;    
        resetGame(); // Restart game when switching modes to be fair
    }
    
    private void resetGame() {
        score = 0;
        moveCount = 0;
        win = false;
        lose = false;
        selectingForSwap = false;
        firstSwapTile = null;
        tiles = new int[GRID_SIZE][GRID_SIZE];
        
        // Reset Power-ups to initial state
        shufflePowerUps = 1;
        duplicatePowerUps = 1;
        deletePowerUps = 1;
        swapPowerUps = 1;
        movesUntilRecharge = 10;
        
        gameTimer.stop();
        if (timerMode) {
            gameStartTime = System.currentTimeMillis();
            gameTimer.start();
        }
        
        addRandomTile();
        addRandomTile();
        repaint();
    }
    
    private void addRandomTile() {
        List<Point> emptyTiles = getEmptyTiles();
        if (!emptyTiles.isEmpty()) {
            Point position = emptyTiles.get(random.nextInt(emptyTiles.size()));
            tiles[position.x][position.y] = random.nextInt(10) < 9 ? 2 : 4;
        }
    }
    
    private List<Point> getEmptyTiles() {
        List<Point> empty = new ArrayList<>();
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                if (tiles[i][j] == 0) empty.add(new Point(i, j));
            }
        }
        return empty;
    }
    
    private void usePowerUp(String type) {
        if (lose || win) return;
        
        switch (type) {
            case "shuffle":
                if (shufflePowerUps > 0) {
                    shufflePowerUps--;
                    shuffleBoard();
                }
                break;
            case "duplicate":
                if (duplicatePowerUps > 0 && !getEmptyTiles().isEmpty()) {
                    duplicatePowerUps--;
                    duplicateRandomTile();
                }
                break;
            case "delete":
                if (deletePowerUps > 0) {
                    deletePowerUps--;
                    deleteRandomTile();
                }
                break;
            case "swap":
                if (swapPowerUps > 0 && !selectingForSwap) {
                    selectingForSwap = true;
                    firstSwapTile = null;
                    repaint();
                }
                break;
        }
    }
    
    // --- UPDATED LOGIC: Power-up Cap set to 1 ---
    private void checkPowerUpRecharge() {
        movesUntilRecharge--;
        if (movesUntilRecharge <= 0) {
            // Math.min(..., 1) ensures the count never exceeds 1
            shufflePowerUps = Math.min(shufflePowerUps + 1, 1);
            duplicatePowerUps = Math.min(duplicatePowerUps + 1, 1);
            deletePowerUps = Math.min(deletePowerUps + 1, 1);
            swapPowerUps = Math.min(swapPowerUps + 1, 1);
            movesUntilRecharge = 10; // Reset counter
        }
    }
    
    private Rectangle getBoardBounds() {
        int boardSize = GRID_SIZE * TILE_SIZE + (GRID_SIZE + 1) * TILE_MARGIN;
        int xOffset = (getWidth() - boardSize) / 2;
        int yOffset = 200; 
        return new Rectangle(xOffset, yOffset, boardSize, boardSize);
    }

    private void handleSwapClick(int mouseX, int mouseY) {
        Rectangle bounds = getBoardBounds();
        
        if (!bounds.contains(mouseX, mouseY)) {
            selectingForSwap = false;
            firstSwapTile = null;
            repaint();
            return;
        }
        
        int relX = mouseX - bounds.x - TILE_MARGIN;
        int relY = mouseY - bounds.y - TILE_MARGIN;
        
        int col = relX / (TILE_SIZE + TILE_MARGIN);
        int row = relY / (TILE_SIZE + TILE_MARGIN);
        
        int tileInnerX = relX % (TILE_SIZE + TILE_MARGIN);
        int tileInnerY = relY % (TILE_SIZE + TILE_MARGIN);
        
        if (row >= 0 && row < GRID_SIZE && col >= 0 && col < GRID_SIZE &&
            tileInnerX < TILE_SIZE && tileInnerY < TILE_SIZE) {
            
            if (firstSwapTile == null) {
                firstSwapTile = new Point(row, col);
                repaint();
            } else {
                if (firstSwapTile.x == row && firstSwapTile.y == col) {
                    selectingForSwap = false;
                    firstSwapTile = null;
                } else {
                    int temp = tiles[firstSwapTile.x][firstSwapTile.y];
                    tiles[firstSwapTile.x][firstSwapTile.y] = tiles[row][col];
                    tiles[row][col] = temp;
                    
                    swapPowerUps--;
                    selectingForSwap = false;
                    firstSwapTile = null;
                }
                repaint();
            }
        }
    }
    
    private void shuffleBoard() {
        List<Integer> values = new ArrayList<>();
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                if (tiles[i][j] != 0) values.add(tiles[i][j]);
            }
        }
        Collections.shuffle(values);
        tiles = new int[GRID_SIZE][GRID_SIZE];
        int index = 0;
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                if (index < values.size()) {
                    tiles[i][j] = values.get(index++);
                }
            }
        }
        repaint();
    }
    
    private void duplicateRandomTile() {
        List<Point> occupiedTiles = new ArrayList<>();
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                if (tiles[i][j] != 0) occupiedTiles.add(new Point(i, j));
            }
        }
        List<Point> emptyTiles = getEmptyTiles();
        
        if (!occupiedTiles.isEmpty() && !emptyTiles.isEmpty()) {
            Point source = occupiedTiles.get(random.nextInt(occupiedTiles.size()));
            Point destination = emptyTiles.get(random.nextInt(emptyTiles.size()));
            tiles[destination.x][destination.y] = tiles[source.x][source.y];
            repaint();
        }
    }
    
    private void deleteRandomTile() {
        List<Point> occupiedTiles = new ArrayList<>();
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                if (tiles[i][j] != 0) occupiedTiles.add(new Point(i, j));
            }
        }
        if (!occupiedTiles.isEmpty()) {
            Point tileToDelete = occupiedTiles.get(random.nextInt(occupiedTiles.size()));
            tiles[tileToDelete.x][tileToDelete.y] = 0;
            repaint();
        }
    }
    
    // --- Movement Logic ---
    private boolean moveLeft() {
        boolean moved = false;
        for (int i = 0; i < GRID_SIZE; i++) {
            int[] line = getLine(i, true);
            int[] merged = mergeLine(line);
            if (!Arrays.equals(line, merged)) {
                moved = true;
                setLine(i, merged, true);
            }
        }
        return moved;
    }
    
    private boolean moveRight() {
        boolean moved = false;
        for (int i = 0; i < GRID_SIZE; i++) {
            int[] line = getLine(i, true);
            int[] reversed = reverseLine(line);
            int[] merged = mergeLine(reversed);
            int[] result = reverseLine(merged);
            if (!Arrays.equals(line, result)) {
                moved = true;
                setLine(i, result, true);
            }
        }
        return moved;
    }
    
    private boolean moveUp() {
        boolean moved = false;
        for (int j = 0; j < GRID_SIZE; j++) {
            int[] line = getLine(j, false);
            int[] merged = mergeLine(line);
            if (!Arrays.equals(line, merged)) {
                moved = true;
                setLine(j, merged, false);
            }
        }
        return moved;
    }
    
    private boolean moveDown() {
        boolean moved = false;
        for (int j = 0; j < GRID_SIZE; j++) {
            int[] line = getLine(j, false);
            int[] reversed = reverseLine(line);
            int[] merged = mergeLine(reversed);
            int[] result = reverseLine(merged);
            if (!Arrays.equals(line, result)) {
                moved = true;
                setLine(j, result, false);
            }
        }
        return moved;
    }
    
    private int[] getLine(int index, boolean isRow) {
        int[] line = new int[GRID_SIZE];
        for (int i = 0; i < GRID_SIZE; i++) {
            line[i] = isRow ? tiles[index][i] : tiles[i][index];
        }
        return line;
    }
    
    private void setLine(int index, int[] line, boolean isRow) {
        for (int i = 0; i < GRID_SIZE; i++) {
            if (isRow) tiles[index][i] = line[i];
            else tiles[i][index] = line[i];
        }
    }
    
    private int[] reverseLine(int[] line) {
        int[] reversed = new int[GRID_SIZE];
        for (int i = 0; i < GRID_SIZE; i++) {
            reversed[i] = line[GRID_SIZE - 1 - i];
        }
        return reversed;
    }
    
    private int[] mergeLine(int[] line) {
        int[] result = new int[GRID_SIZE];
        int position = 0;
        
        for (int i = 0; i < GRID_SIZE; i++) {
            if (line[i] != 0) {
                result[position++] = line[i];
            }
        }
        
        for (int i = 0; i < position - 1; i++) {
            if (result[i] == result[i + 1] && result[i] != 0) {
                result[i] *= 2;
                score += result[i];
                if (score > bestScore) bestScore = score;
                if (result[i] == 2048) win = true;
                
                result[i + 1] = 0;
                i++;
            }
        }
        
        int[] finalResult = new int[GRID_SIZE];
        position = 0;
        for (int val : result) {
            if (val != 0) finalResult[position++] = val;
        }
        
        return finalResult;
    }
    
    private void checkGameState() {
        boolean full = true;
        for(int i=0; i<GRID_SIZE; i++) {
            for(int j=0; j<GRID_SIZE; j++) {
                if(tiles[i][j] == 0) {
                    full = false;
                    break;
                }
            }
        }
        
        if (full) {
            if (!canMove()) {
                lose = true;
            }
        }
    }
    
    private boolean canMove() {
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                int val = tiles[i][j];
                if (i < GRID_SIZE - 1 && (tiles[i+1][j] == val || tiles[i+1][j] == 0)) return true;
                if (j < GRID_SIZE - 1 && (tiles[i][j+1] == val || tiles[i][j+1] == 0)) return true;
            }
        }
        return false;
    }
    
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        Rectangle boardBounds = getBoardBounds();
        
        // --- Header Drawing ---
        g2d.setColor(new Color(0x776e65));
        g2d.setFont(new Font("Arial", Font.BOLD, 40));
        g2d.drawString("2048", 20, 50);
        
        g2d.setFont(new Font("Arial", Font.PLAIN, 14));
        g2d.drawString(timerMode ? "Timer Mode (T)" : "Normal Mode (T)", 20, 75);
        
        // Score Boxes
        g2d.setFont(new Font("Arial", Font.BOLD, 12));
        g2d.setColor(new Color(0xbbada0));
        g2d.fillRoundRect(480, 15, 90, 40, 5, 5);
        g2d.fillRoundRect(580, 15, 90, 40, 5, 5);
        
        g2d.setColor(new Color(0xeee4da));
        g2d.drawString("SCORE", 505, 28);
        g2d.drawString("BEST", 608, 28);
        
        g2d.setFont(new Font("Arial", Font.BOLD, 18));
        g2d.setColor(Color.WHITE);
        String scoreStr = String.valueOf(score);
        String bestStr = String.valueOf(bestScore);
        g2d.drawString(scoreStr, 525 - g2d.getFontMetrics().stringWidth(scoreStr) / 2, 48);
        g2d.drawString(bestStr, 625 - g2d.getFontMetrics().stringWidth(bestStr) / 2, 48);
        
        // Stats
        g2d.setFont(new Font("Arial", Font.BOLD, 14));
        g2d.setColor(new Color(0x776e65));
        g2d.drawString("Moves: " + moveCount, 480, 75);
        
        if (timerMode) {
            long elapsed = System.currentTimeMillis() - gameStartTime;
            long remaining = Math.max(0, gameDuration - elapsed);
            int seconds = (int) (remaining / 1000);
            g2d.drawString(String.format("Time: %d:%02d", seconds / 60, seconds % 60), 580, 75);
        }
        
        // Power-ups
        g2d.setFont(new Font("Arial", Font.BOLD, 12));
        g2d.setColor(new Color(0x776e65));
        g2d.drawString("Power-ups (recharge in " + movesUntilRecharge + " moves):", 20, 110);
        
        int powerUpY = 130;
        g2d.setFont(new Font("Arial", Font.PLAIN, 12));
        g2d.drawString("1: Shuffle (" + shufflePowerUps + ")", 20, powerUpY);
        g2d.drawString("2: Duplicate (" + duplicatePowerUps + ")", 150, powerUpY);
        g2d.drawString("3: Delete (" + deletePowerUps + ")", 290, powerUpY);
        g2d.drawString("4: Swap (" + swapPowerUps + ")", 420, powerUpY);
        
        if (selectingForSwap) {
            g2d.setColor(Color.RED);
            g2d.drawString(firstSwapTile == null ? 
                "Click first tile to swap" : "Click second tile to swap", 20, powerUpY + 25);
        }
        
        // --- Board Drawing ---
        g2d.setColor(BG_COLOR);
        g2d.fillRoundRect(boardBounds.x, boardBounds.y, boardBounds.width, boardBounds.height, 10, 10);
        
        for (int i = 0; i < GRID_SIZE; i++) {
            for (int j = 0; j < GRID_SIZE; j++) {
                int value = tiles[i][j];
                int x = boardBounds.x + j * (TILE_SIZE + TILE_MARGIN) + TILE_MARGIN;
                int y = boardBounds.y + i * (TILE_SIZE + TILE_MARGIN) + TILE_MARGIN;
                
                boolean highlight = selectingForSwap && firstSwapTile != null && 
                                    firstSwapTile.x == i && firstSwapTile.y == j;
                drawTile(g2d, x, y, value, highlight);
            }
        }
        
        if (win || lose) {
            g2d.setColor(new Color(255, 255, 255, 200));
            g2d.fillRoundRect(boardBounds.x, boardBounds.y, boardBounds.width, boardBounds.height, 10, 10);
            
            g2d.setColor(new Color(0x776e65));
            g2d.setFont(new Font("Arial", Font.BOLD, 40));
            String msg = win ? "You Win!" : "Game Over!";
            int msgWidth = g2d.getFontMetrics().stringWidth(msg);
            g2d.drawString(msg, boardBounds.x + (boardBounds.width - msgWidth) / 2, boardBounds.y + boardBounds.height / 2 - 20);
            
            g2d.setFont(new Font("Arial", Font.PLAIN, 18));
            String retry = "Press R to restart";
            int retryWidth = g2d.getFontMetrics().stringWidth(retry);
            g2d.drawString(retry, boardBounds.x + (boardBounds.width - retryWidth) / 2, boardBounds.y + boardBounds.height / 2 + 20);
        }
    }
    
    private void drawTile(Graphics2D g, int x, int y, int value, boolean highlight) {
        if (value == 0) {
            g.setColor(new Color(0xcdc1b4));
            g.fillRoundRect(x, y, TILE_SIZE, TILE_SIZE, 8, 8);
            return;
        }

        int colorIndex = (int) (Math.log(value) / Math.log(2));
        if (colorIndex >= TILE_COLORS.length) colorIndex = TILE_COLORS.length - 1;
        g.setColor(TILE_COLORS[colorIndex]);
        
        g.fillRoundRect(x, y, TILE_SIZE, TILE_SIZE, 8, 8);
        
        if (highlight) {
            g.setColor(Color.RED);
            g.setStroke(new BasicStroke(4));
            g.drawRoundRect(x, y, TILE_SIZE, TILE_SIZE, 8, 8);
            g.setStroke(new BasicStroke(1));
        }
        
        String displayText = String.valueOf(value);
        g.setColor(value <= 4 ? new Color(0x776e65) : Color.WHITE);
        int fontSize = value < 100 ? 40 : value < 1000 ? 35 : 30;
        g.setFont(new Font("Arial", Font.BOLD, fontSize));
        
        FontMetrics fm = g.getFontMetrics();
        int textX = x + (TILE_SIZE - fm.stringWidth(displayText)) / 2;
        int textY = y + (TILE_SIZE - fm.getHeight()) / 2 + fm.getAscent();
        
        g.drawString(displayText, textX, textY);
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Enhanced 2048 Game");
            Game2048Enhanced game = new Game2048Enhanced();
            
            frame.add(game);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setResizable(true);
            frame.setVisible(true);
            
            game.requestFocusInWindow();
        });
    }
}