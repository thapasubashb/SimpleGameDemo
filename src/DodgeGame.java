import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class DodgeGame extends JPanel implements ActionListener {
    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;
    private static final int PLAYER_WIDTH = 80;
    private static final int PLAYER_HEIGHT = 16;
    private static final int PLAYER_Y = HEIGHT - 80;
    private static final int OBSTACLE_SIZE = 28;
    private static final int INITIAL_SPEED = 4;
    private static final int TIMER_DELAY = 20;

    private enum GameState {
        START,
        PLAYING,
        PAUSED,
        GAME_OVER
    }

    private static final int SIDE_PANEL_WIDTH = 280;
    private static final Color BACKGROUND_TOP = new Color(4, 10, 24);
    private static final Color BACKGROUND_BOTTOM = new Color(12, 35, 80);
    private static final Color HUD_PANEL_COLOR = new Color(6, 12, 36, 220);
    private static final Color HUD_TEXT_COLOR = new Color(241, 247, 255);
    private static final Color HUD_HINT_COLOR = new Color(188, 210, 255);
    private static final Color ACCENT_BLUE = new Color(91, 208, 255);
    private static final Color ACCENT_PINK = new Color(255, 96, 172);
    private static final Color PANEL_BORDER = new Color(96, 168, 255, 140);

    private static final Font HUD_TITLE_FONT = new Font("Segoe UI", Font.BOLD, 22);
    private static final Font HUD_TEXT_FONT = new Font("Segoe UI", Font.PLAIN, 18);
    private static final Font HUD_HINT_FONT = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font OVERLAY_TITLE_FONT = new Font("Segoe UI", Font.BOLD, 52);
    private static final Font OVERLAY_TEXT_FONT = new Font("Segoe UI", Font.PLAIN, 20);

    private final List<Rectangle> obstacles = new ArrayList<>();
    private final Random random = new Random();
    private final Timer timer;

    private int playerX;
    private boolean movingLeft;
    private boolean movingRight;
    private int score;
    private int highScore;
    private int obstacleSpeed;
    private int spawnCounter;
    private int featureIndex;
    private final String[] features = {
            "Move left/right to dodge falling blocks.",
            "Avoid obstacles and stay inside the screen.",
            "Press SPACE to start and P to pause.",
            "Use the Next Tip button to see the next step."
    };
    private GameState gameState = GameState.START;

    private GameListener statusListener;

    public DodgeGame() {
        initializePanel();
        timer = new Timer(TIMER_DELAY, this);
        resetGame(false);
    }

    private void initializePanel() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(BACKGROUND_TOP);
        setFocusable(true);
        addKeyListener(new GameInputAdapter());
    }

    public void setGameListener(GameListener listener) {
        statusListener = listener;
        notifyStatus();
    }

    public void startGame() {
        if (gameState == GameState.START || gameState == GameState.GAME_OVER) {
            resetGame(true);
        }
    }

    public void togglePause() {
        if (gameState == GameState.PLAYING) {
            pauseGame();
        } else if (gameState == GameState.PAUSED) {
            resumeGame();
        }
    }

    public void restartGame() {
        resetGame(true);
    }

    public GameState getGameState() {
        return gameState;
    }

    public int getScore() {
        return score;
    }

    public int getHighScore() {
        return highScore;
    }

    public int getSpeed() {
        return obstacleSpeed;
    }

    private void pauseGame() {
        gameState = GameState.PAUSED;
        timer.stop();
        notifyStatus();
        repaint();
    }

    private void resumeGame() {
        gameState = GameState.PLAYING;
        timer.start();
        notifyStatus();
        repaint();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (gameState == GameState.PLAYING) {
            updateGame();
        }
        notifyStatus();
        repaint();
    }

    private void updateGame() {
        updatePlayer();
        updateObstacles();
        checkCollisions();
        score++;
        obstacleSpeed = INITIAL_SPEED + score / 700;
        spawnObstacleIfNeeded();
    }

    private void updatePlayer() {
        if (movingLeft) {
            playerX = Math.max(20, playerX - 8);
        }
        if (movingRight) {
            playerX = Math.min(WIDTH - PLAYER_WIDTH - 20, playerX + 8);
        }
    }

    private void spawnObstacleIfNeeded() {
        spawnCounter += TIMER_DELAY;
        int delay = Math.max(360, 1000 - score / 2);
        if (spawnCounter >= delay) {
            spawnCounter = 0;
            int x = random.nextInt(WIDTH - OBSTACLE_SIZE - 40) + 20;
            obstacles.add(new Rectangle(x, -OBSTACLE_SIZE, OBSTACLE_SIZE, OBSTACLE_SIZE));
        }
    }

    private void updateObstacles() {
        for (Iterator<Rectangle> iterator = obstacles.iterator(); iterator.hasNext();) {
            Rectangle obstacle = iterator.next();
            obstacle.y += obstacleSpeed;
            if (obstacle.y > HEIGHT) {
                iterator.remove();
            }
        }
    }

    private void checkCollisions() {
        Rectangle player = new Rectangle(playerX, PLAYER_Y, PLAYER_WIDTH, PLAYER_HEIGHT);
        for (Rectangle obstacle : obstacles) {
            if (player.intersects(obstacle)) {
                endGame();
                break;
            }
        }
    }

    private void endGame() {
        gameState = GameState.GAME_OVER;
        timer.stop();
        highScore = Math.max(highScore, score);
    }

    private void resetGame(boolean startPlaying) {
        obstacles.clear();
        playerX = WIDTH / 2 - PLAYER_WIDTH / 2;
        score = 0;
        obstacleSpeed = INITIAL_SPEED;
        spawnCounter = 0;
        movingLeft = false;
        movingRight = false;

        gameState = startPlaying ? GameState.PLAYING : GameState.START;
        if (startPlaying && !timer.isRunning()) {
            timer.start();
        }
        notifyStatus();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        GradientPaint background = new GradientPaint(0, 0, new Color(20, 30, 50), 0, HEIGHT, new Color(15, 20, 35));
        g2.setPaint(background);
        g2.fillRect(0, 0, WIDTH, HEIGHT);
        drawGrid(g2);
        drawStars(g2);

        drawPlayer(g2);
        drawObstacles(g2);
        drawHud(g2);

        if (gameState == GameState.START) {
            drawStartScreen(g2);
        } else if (gameState == GameState.PAUSED) {
            drawPauseScreen(g2);
        } else if (gameState == GameState.GAME_OVER) {
            drawGameOverScreen(g2);
        }

        g2.dispose();
    }

    private void drawStars(Graphics2D g2) {
        g2.setColor(new Color(255, 255, 255, 40));
        for (int i = 0; i < 45; i++) {
            int x = (i * 37) % WIDTH;
            int y = (i * 17 + 13) % HEIGHT;
            int size = 2 + (i % 3);
            g2.fillOval(x, y, size, size);
        }
    }

    private void drawGrid(Graphics2D g2) {
        g2.setColor(new Color(255, 255, 255, 18));
        for (int x = 0; x < WIDTH; x += 48) {
            g2.drawLine(x, 0, x, HEIGHT);
        }
        for (int y = 0; y < HEIGHT; y += 48) {
            g2.drawLine(0, y, WIDTH, y);
        }
    }

    private void drawHud(Graphics2D g2) {
        int panelX = 16;
        int panelY = 16;
        int panelW = 272;
        int panelH = 112;

        g2.setColor(new Color(0, 0, 0, 160));
        g2.fillRoundRect(panelX, panelY, panelW, panelH, 16, 16);
        g2.setColor(PANEL_BORDER);
        g2.drawRoundRect(panelX, panelY, panelW, panelH, 16, 16);

        g2.setColor(ACCENT_BLUE);
        g2.fillRoundRect(panelX + 16, panelY + 18, 4, 70, 4, 4);

        g2.setColor(HUD_TEXT_COLOR);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 17));
        g2.drawString("SCORE", panelX + 32, panelY + 30);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 22));
        g2.drawString(String.valueOf(score), panelX + 32, panelY + 58);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
        g2.setColor(HUD_HINT_COLOR);
        g2.drawString("BEST", panelX + 142, panelY + 30);
        g2.setColor(HUD_TEXT_COLOR);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 16));
        g2.drawString(String.valueOf(highScore), panelX + 142, panelY + 50);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
        g2.setColor(HUD_HINT_COLOR);
        g2.drawString("SPEED", panelX + 142, panelY + 74);
        g2.setColor(ACCENT_PINK);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 16));
        g2.drawString(String.valueOf(obstacleSpeed), panelX + 142, panelY + 94);

        g2.setFont(HUD_HINT_FONT);
        g2.setColor(HUD_HINT_COLOR);
        g2.drawString("SPACE start  |  P pause  |  N tip", panelX + 32, panelY + 108);
    }

    private void drawPlayer(Graphics2D g2) {
        g2.setColor(new Color(91, 208, 255, 38));
        g2.fillRoundRect(playerX - 8, PLAYER_Y - 8, PLAYER_WIDTH + 16, PLAYER_HEIGHT + 16, 28, 28);

        GradientPaint playerPaint = new GradientPaint(playerX, PLAYER_Y, new Color(120, 220, 190),
                playerX + PLAYER_WIDTH, PLAYER_Y + PLAYER_HEIGHT, new Color(60, 110, 190));
        g2.setPaint(playerPaint);
        g2.fillRoundRect(playerX, PLAYER_Y, PLAYER_WIDTH, PLAYER_HEIGHT, 22, 22);
        g2.setColor(new Color(255, 255, 255, 160));
        g2.fillRoundRect(playerX + 14, PLAYER_Y + 4, 24, 8, 12, 12);
        g2.setColor(new Color(91, 208, 255, 180));
        g2.drawRoundRect(playerX, PLAYER_Y, PLAYER_WIDTH, PLAYER_HEIGHT, 22, 22);
    }

    private void drawObstacles(Graphics2D g2) {
        for (Rectangle obstacle : obstacles) {
            g2.setColor(new Color(255, 96, 172, 30));
            g2.fillOval(obstacle.x - 5, obstacle.y - 5, obstacle.width + 10, obstacle.height + 10);

            GradientPaint obstaclePaint = new GradientPaint(obstacle.x, obstacle.y, new Color(255, 170, 70),
                    obstacle.x + OBSTACLE_SIZE, obstacle.y + OBSTACLE_SIZE, new Color(220, 60, 40));
            g2.setPaint(obstaclePaint);
            g2.fillOval(obstacle.x, obstacle.y, obstacle.width, obstacle.height);
            g2.setColor(new Color(255, 255, 255, 140));
            g2.fillOval(obstacle.x + 6, obstacle.y + 6, 10, 10);
        }
    }

    private void drawStartScreen(Graphics2D g2) {
        g2.setColor(new Color(2, 10, 28, 200));
        g2.fillRect(0, 0, WIDTH, HEIGHT);

        int cardX = 120;
        int cardY = 128;
        int cardW = 560;
        int cardH = 344;
        g2.setColor(new Color(7, 19, 44, 235));
        g2.fillRoundRect(cardX, cardY, cardW, cardH, 32, 32);
        g2.setColor(PANEL_BORDER);
        g2.drawRoundRect(cardX + 1, cardY + 1, cardW - 2, cardH - 2, 32, 32);

        g2.setColor(ACCENT_BLUE);
        g2.fillRoundRect(cardX + 238, cardY + 30, 84, 6, 6, 6);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
        String label = "NEON ARCADE";
        FontMetrics labelMetrics = g2.getFontMetrics();
        int labelWidth = labelMetrics.stringWidth(label);
        int labelX = cardX + (cardW - labelWidth) / 2;
        int labelY = cardY + 66;
        g2.setColor(new Color(91, 208, 255, 35));
        g2.fillRoundRect(labelX - 14, labelY - 20, labelWidth + 28, 28, 14, 14);
        g2.setColor(ACCENT_BLUE);
        g2.drawString(label, labelX, labelY);

        g2.setColor(HUD_TEXT_COLOR);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 54));
        String title = "Dodge the Fall";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(title, (WIDTH - fm.stringWidth(title)) / 2, cardY + 132);

        g2.setFont(new Font("Segoe UI", Font.PLAIN, 20));
        g2.setColor(HUD_HINT_COLOR);
        String message = "Move quickly, avoid the neon hazards, and beat your best score.";
        g2.drawString(message, (WIDTH - g2.getFontMetrics().stringWidth(message)) / 2, cardY + 174);

        g2.setColor(new Color(255, 255, 255, 18));
        g2.fillRoundRect(cardX + 64, cardY + 206, cardW - 128, 58, 18, 18);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 15));
        g2.setColor(HUD_TEXT_COLOR);
        String controls = "MOVE";
        int controlsWidth = g2.getFontMetrics().stringWidth(controls);
        g2.drawString(controls, cardX + 94, cardY + 241);

        drawKeyCap(g2, cardX + 154, cardY + 220, "LEFT");
        drawKeyCap(g2, cardX + 224, cardY + 220, "RIGHT");

        g2.setFont(new Font("Segoe UI", Font.BOLD, 15));
        g2.setColor(HUD_TEXT_COLOR);
        g2.drawString("AVOID", cardX + 340, cardY + 241);
        g2.setColor(ACCENT_PINK);
        g2.fillOval(cardX + 412, cardY + 221, 22, 22);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g2.setColor(ACCENT_PINK);
        String prompt = "Press SPACE or use Start to begin";
        g2.drawString(prompt, (WIDTH - g2.getFontMetrics().stringWidth(prompt)) / 2, cardY + 307);
    }

    private void drawKeyCap(Graphics2D g2, int x, int y, String text) {
        g2.setColor(new Color(18, 43, 82));
        g2.fillRoundRect(x, y, 58, 36, 10, 10);
        g2.setColor(new Color(123, 190, 255, 180));
        g2.drawRoundRect(x, y, 58, 36, 10, 10);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g2.setColor(HUD_TEXT_COLOR);
        FontMetrics metrics = g2.getFontMetrics();
        g2.drawString(text, x + (58 - metrics.stringWidth(text)) / 2, y + 23);
    }

    private void drawPauseScreen(Graphics2D g2) {
        g2.setColor(new Color(2, 10, 28, 220));
        g2.fillRect(0, 0, WIDTH, HEIGHT);

        int cardX = 200;
        int cardY = 188;
        int cardW = 400;
        int cardH = 224;
        g2.setColor(new Color(7, 19, 44, 235));
        g2.fillRoundRect(cardX, cardY, cardW, cardH, 30, 30);
        g2.setColor(PANEL_BORDER);
        g2.drawRoundRect(cardX + 1, cardY + 1, cardW - 2, cardH - 2, 30, 30);

        g2.setColor(new Color(91, 208, 255, 35));
        g2.fillRoundRect(cardX + 166, cardY + 24, 68, 68, 34, 34);
        g2.setColor(ACCENT_BLUE);
        g2.fillRoundRect(cardX + 182, cardY + 42, 12, 32, 6, 6);
        g2.fillRoundRect(cardX + 206, cardY + 42, 12, 32, 6, 6);

        g2.setColor(ACCENT_BLUE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 48));
        String text = "Paused";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, (WIDTH - fm.stringWidth(text)) / 2, cardY + 132);

        g2.setFont(new Font("Segoe UI", Font.PLAIN, 20));
        g2.setColor(HUD_HINT_COLOR);
        String prompt = "Press P to resume your run";
        g2.drawString(prompt, (WIDTH - g2.getFontMetrics().stringWidth(prompt)) / 2, cardY + 176);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g2.setColor(ACCENT_PINK);
        String shortcut = "P  RESUME";
        int shortcutWidth = g2.getFontMetrics().stringWidth(shortcut);
        g2.drawString(shortcut, cardX + (cardW - shortcutWidth) / 2, cardY + 204);
    }

    private void drawGameOverScreen(Graphics2D g2) {
        g2.setColor(new Color(2, 10, 28, 220));
        g2.fillRect(0, 0, WIDTH, HEIGHT);

        int cardX = 140;
        int cardY = 140;
        int cardW = 520;
        int cardH = 300;
        g2.setColor(new Color(7, 19, 44, 235));
        g2.fillRoundRect(cardX, cardY, cardW, cardH, 32, 32);
        g2.setColor(PANEL_BORDER);
        g2.drawRoundRect(cardX + 1, cardY + 1, cardW - 2, cardH - 2, 32, 32);

        g2.setColor(ACCENT_PINK);
        g2.fillRoundRect(cardX + 224, cardY + 28, 72, 5, 5, 5);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
        g2.setColor(ACCENT_PINK);
        String status = "RUN COMPLETE";
        FontMetrics statusMetrics = g2.getFontMetrics();
        g2.drawString(status, cardX + (cardW - statusMetrics.stringWidth(status)) / 2, cardY + 64);

        g2.setColor(ACCENT_PINK);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 50));
        String text = "Run Complete";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, (WIDTH - fm.stringWidth(text)) / 2, cardY + 116);

        int statsY = cardY + 142;
        int statsWidth = 196;
        drawOverlayStat(g2, cardX + 48, statsY, statsWidth, "FINAL SCORE", score, HUD_TEXT_COLOR);
        drawOverlayStat(g2, cardX + 276, statsY, statsWidth, "BEST SCORE", highScore, ACCENT_BLUE);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 18));
        g2.setColor(ACCENT_BLUE);
        String prompt = "Press SPACE or use Restart to try again";
        g2.drawString(prompt, (WIDTH - g2.getFontMetrics().stringWidth(prompt)) / 2, cardY + 278);
    }

    private void drawOverlayStat(Graphics2D g2, int x, int y, int width, String label, int value, Color accent) {
        g2.setColor(new Color(255, 255, 255, 16));
        g2.fillRoundRect(x, y, width, 80, 16, 16);
        g2.setColor(accent);
        g2.fillRoundRect(x, y, 5, 80, 5, 5);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
        g2.setColor(HUD_HINT_COLOR);
        FontMetrics labelMetrics = g2.getFontMetrics();
        g2.drawString(label, x + (width - labelMetrics.stringWidth(label)) / 2, y + 28);

        g2.setFont(new Font("Segoe UI", Font.BOLD, 28));
        g2.setColor(accent);
        String valueText = String.valueOf(value);
        FontMetrics valueMetrics = g2.getFontMetrics();
        g2.drawString(valueText, x + (width - valueMetrics.stringWidth(valueText)) / 2, y + 62);
    }

    private void notifyStatus() {
        if (statusListener != null) {
            statusListener.onStatusUpdate(score, highScore, obstacleSpeed, gameState);
        }
    }

    public String getCurrentFeature() {
        return features[featureIndex];
    }

    public void nextFeature() {
        featureIndex = (featureIndex + 1) % features.length;
        notifyFeatureUpdate();
        repaint();
    }

    private void notifyFeatureUpdate() {
        if (statusListener != null) {
            statusListener.onFeatureUpdate(getCurrentFeature());
        }
    }

    private class GameInputAdapter extends KeyAdapter {
        @Override
        public void keyPressed(KeyEvent e) {
            switch (e.getKeyCode()) {
                case KeyEvent.VK_LEFT:
                    if (gameState == GameState.PLAYING) {
                        movingLeft = true;
                    }
                    break;
                case KeyEvent.VK_RIGHT:
                    if (gameState == GameState.PLAYING) {
                        movingRight = true;
                    }
                    break;
                case KeyEvent.VK_SPACE:
                    if (gameState == GameState.START || gameState == GameState.GAME_OVER) {
                        startGame();
                    }
                    break;
                case KeyEvent.VK_P:
                    if (gameState == GameState.PLAYING || gameState == GameState.PAUSED) {
                        togglePause();
                    }
                    break;
                case KeyEvent.VK_N:
                    nextFeature();
                    break;
            }
        }

        @Override
        public void keyReleased(KeyEvent e) {
            if (gameState != GameState.PLAYING) {
                return;
            }
            switch (e.getKeyCode()) {
                case KeyEvent.VK_LEFT:
                    movingLeft = false;
                    break;
                case KeyEvent.VK_RIGHT:
                    movingRight = false;
                    break;
            }
        }
    }

    public interface GameListener {
        void onStatusUpdate(int score, int highScore, int speed, GameState state);

        void onFeatureUpdate(String feature);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(DodgeGame::createAndShowGui);
    }

    private static void createAndShowGui() {
        JFrame frame = new JFrame("Dodge Game");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(false);

        DodgeGame gamePanel = new DodgeGame();
        JPanel sidePanel = buildSidePanel(gamePanel);

        JPanel container = new JPanel(new BorderLayout());
        container.add(gamePanel, BorderLayout.CENTER);
        container.add(sidePanel, BorderLayout.EAST);

        frame.setContentPane(container);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        gamePanel.requestFocusInWindow();
    }

    private static JPanel buildSidePanel(DodgeGame gamePanel) {
        JPanel sidePanel = new JPanel();
        sidePanel.setBackground(new Color(7, 14, 34));
        sidePanel.setPreferredSize(new Dimension(SIDE_PANEL_WIDTH, HEIGHT));
        sidePanel.setLayout(new BorderLayout());
        sidePanel.setBorder(BorderFactory.createEmptyBorder(24, 20, 24, 20));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel titleLabel = createInfoLabel("NEON DODGE", new Font("Segoe UI", Font.BOLD, 28),
                new Color(240, 248, 255));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitleLabel = createInfoLabel("A modern arcade run", new Font("Segoe UI", Font.PLAIN, 15),
                new Color(180, 205, 255));
        subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel topCard = new JPanel();
        topCard.setLayout(new BoxLayout(topCard, BoxLayout.Y_AXIS));
        topCard.setOpaque(false);
        topCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(96, 168, 255, 120)),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)));
        topCard.add(titleLabel);
        topCard.add(Box.createVerticalStrut(6));
        topCard.add(subtitleLabel);

        JLabel scoreLabel = createInfoLabel("Score: 0", HUD_TEXT_FONT, Color.WHITE);
        JLabel highScoreLabel = createInfoLabel("Best: 0", HUD_TEXT_FONT, Color.WHITE);
        JLabel speedLabel = createInfoLabel("Speed: 0", HUD_TEXT_FONT, Color.WHITE);
        JLabel stateLabel = createInfoLabel("State: START", new Font("Segoe UI", Font.PLAIN, 15),
                new Color(180, 220, 255));
        JLabel featureTitleLabel = createInfoLabel("Current Tip", new Font("Segoe UI", Font.BOLD, 16),
                new Color(210, 230, 255));
        JLabel featureLabel = createInfoLabel(gamePanel.getCurrentFeature(),
                new Font("Segoe UI", Font.PLAIN, 15), new Color(220, 220, 220));
        featureLabel.setMaximumSize(new Dimension(216, 80));

        scoreLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        highScoreLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        speedLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        stateLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        featureTitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        featureLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel statsCard = new JPanel();
        statsCard.setLayout(new BoxLayout(statsCard, BoxLayout.Y_AXIS));
        statsCard.setOpaque(true);
        statsCard.setBackground(new Color(12, 26, 58));
        statsCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(96, 168, 255, 90)),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        statsCard.add(createStatRow("SCORE", scoreLabel, ACCENT_BLUE));
        statsCard.add(Box.createVerticalStrut(8));
        statsCard.add(createStatRow("BEST", highScoreLabel, ACCENT_PINK));
        statsCard.add(Box.createVerticalStrut(8));
        statsCard.add(createStatRow("SPEED", speedLabel, new Color(132, 236, 188)));
        statsCard.add(Box.createVerticalStrut(14));
        statsCard.add(featureTitleLabel);
        statsCard.add(Box.createVerticalStrut(6));
        statsCard.add(featureLabel);
        statsCard.add(Box.createVerticalStrut(10));
        statsCard.add(stateLabel);

        JButton startButton = createControlButton("Start", () -> {
            gamePanel.startGame();
            gamePanel.requestFocusInWindow();
        });
        JButton pauseButton = createControlButton("Pause", () -> {
            gamePanel.togglePause();
            gamePanel.requestFocusInWindow();
        });
        JButton restartButton = createControlButton("Restart", () -> {
            gamePanel.restartGame();
            gamePanel.requestFocusInWindow();
        });
        JButton nextFeatureButton = createControlButton("Next Tip", () -> {
            gamePanel.nextFeature();
            featureLabel.setText(gamePanel.getCurrentFeature());
            gamePanel.requestFocusInWindow();
        });

        JPanel buttonsPanel = new JPanel();
        buttonsPanel.setOpaque(false);
        buttonsPanel.setLayout(new BoxLayout(buttonsPanel, BoxLayout.Y_AXIS));
        buttonsPanel.setMaximumSize(new Dimension(240, 210));
        buttonsPanel.add(startButton);
        buttonsPanel.add(Box.createVerticalStrut(10));
        buttonsPanel.add(pauseButton);
        buttonsPanel.add(Box.createVerticalStrut(10));
        buttonsPanel.add(restartButton);
        buttonsPanel.add(Box.createVerticalStrut(10));
        buttonsPanel.add(nextFeatureButton);

        JLabel footerLabel = createInfoLabel("Simplified controls for a faster run.",
                new Font("Segoe UI", Font.PLAIN, 13),
                new Color(170, 193, 225));
        footerLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        content.add(topCard);
        content.add(Box.createVerticalStrut(18));
        content.add(statsCard);
        content.add(Box.createVerticalStrut(20));
        content.add(buttonsPanel);
        content.add(Box.createVerticalStrut(18));
        content.add(footerLabel);
        sidePanel.add(content, BorderLayout.NORTH);

        gamePanel.setGameListener(new GameListener() {
            @Override
            public void onStatusUpdate(int currentScore, int bestScore, int speed, GameState state) {
                scoreLabel.setText(String.valueOf(currentScore));
                highScoreLabel.setText(String.valueOf(bestScore));
                speedLabel.setText(String.valueOf(speed));
                stateLabel.setText("STATE  " + state.name().replace('_', ' '));
                pauseButton.setText(state == GameState.PLAYING ? "Pause"
                        : state == GameState.PAUSED ? "Resume" : "Pause");
                pauseButton.setEnabled(state == GameState.PLAYING || state == GameState.PAUSED);
            }

            @Override
            public void onFeatureUpdate(String feature) {
                featureLabel.setText(feature);
            }
        });

        return sidePanel;
    }

    private static JLabel createInfoLabel(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        label.setFont(font);
        return label;
    }

    private static JPanel createStatRow(String title, JLabel valueLabel, Color accent) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(216, 38));

        JLabel titleLabel = createInfoLabel(title,
                new Font("Segoe UI", Font.BOLD, 12), accent);
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));

        row.add(titleLabel, BorderLayout.WEST);
        row.add(valueLabel, BorderLayout.EAST);
        return row;
    }

    private static JButton createControlButton(String text, Runnable action) {
        JButton button = new JButton(text);
        button.setFocusPainted(false);
        button.setFont(new Font("Segoe UI", Font.BOLD, 16));
        button.setForeground(Color.WHITE);
        button.setBackground(new Color(37, 109, 255));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(122, 185, 255, 120)),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(240, 44));
        button.setPreferredSize(new Dimension(240, 44));
        button.addActionListener(e -> action.run());
        return button;
    }
}
