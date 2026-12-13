import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

/**
 * 推箱子（Sokoban）— 纯 Java Swing 实现，无任何外部依赖。
 *
 * 关卡字符约定：
 *   '#' 墙   ' ' 空地   '@' 玩家   '+' 玩家（在目标点上）
 *   '$' 箱子 '*' 箱子（在目标点上）  '.' 目标点
 *
 * 操作：
 *   方向键 / WASD 移动，Z 撤销，R 重开本关。
 */
public class Sokoban extends JPanel {

    private static final int TILE = 48;

    // ---------------- 内置关卡 ----------------
    private static final String[][] LEVELS = {
        {   // 第 1 关：推一个箱子
            "#######",
            "#     #",
            "# @$. #",
            "#     #",
            "#######"
        },
        {   // 第 2 关：两个箱子分别推上去
            "#######",
            "# . . #",
            "#     #",
            "# $@$ #",
            "#     #",
            "#######"
        },
        {   // 第 3 关：拐弯
            "########",
            "#      #",
            "# @$   #",
            "#    . #",
            "#      #",
            "########"
        },
        {   // 第 4 关：上下两个目标
            "########",
            "#  .   #",
            "#      #",
            "# $@$  #",
            "#  .   #",
            "########"
        },
        {   // 第 5 关：十字隔墙，交叉换位
            "#########",
            "#   #   #",
            "# $ # . #",
            "#   @   #",
            "# . # $ #",
            "#   #   #",
            "#########"
        },
        {   // 第 6 关：四箱对称
            "##########",
            "#   ..   #",
            "#  $  $  #",
            "#   @    #",
            "#  $  $  #",
            "#   ..   #",
            "##########"
        }
    };

    // ---------------- 游戏状态 ----------------
    private int levelIndex;
    private int rows, cols;
    private boolean[][] wall;
    private boolean[][] goal;
    private final List<int[]> boxes = new ArrayList<>();
    private int px, py;
    private int moves, pushes;
    private boolean won;
    // 朝向：0=下 1=左 2=右 3=上（用于画眼睛）
    private int facing = 0;
    private final Deque<Snapshot> history = new ArrayDeque<>();

    private JLabel statusLabel;
    private JComboBox<String> levelBox;
    private boolean loading;

    private record Snapshot(int px, int py, int[][] boxes, int pushes) {}

    public Sokoban() {
        setPreferredSize(new Dimension(40 * TILE, 12 * TILE));
        setBackground(new Color(32, 32, 38));
        setFocusable(true);
        bindKeys();
    }

    // ---------------- 关卡加载 ----------------
    private void loadLevel(int index) {
        levelIndex = Math.floorMod(index, LEVELS.length);
        String[] map = LEVELS[levelIndex];
        rows = map.length;
        cols = 0;
        for (String row : map) cols = Math.max(cols, row.length());

        wall = new boolean[rows][cols];
        goal = new boolean[rows][cols];
        boxes.clear();

        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < cols; x++) {
                char ch = x < map[y].length() ? map[y].charAt(x) : ' ';
                switch (ch) {
                    case '#' -> wall[y][x] = true;
                    case '.', '*', '+' -> goal[y][x] = true;
                    default -> { }
                }
                if (ch == '$' || ch == '*') boxes.add(new int[]{x, y});
                if (ch == '@' || ch == '+') { px = x; py = y; }
            }
        }

        moves = 0;
        pushes = 0;
        won = false;
        facing = 0;
        history.clear();

        setPreferredSize(new Dimension(cols * TILE, rows * TILE));
        revalidate();
        if (levelBox != null) {
            loading = true;
            levelBox.setSelectedIndex(levelIndex);
            loading = false;
        }
        updateStatus();
        repaint();
    }

    // ---------------- 移动逻辑 ----------------
    private void step(int dx, int dy) {
        if (won) return;
        facing = dx == 1 ? 2 : dx == -1 ? 1 : dy == 1 ? 0 : 3;

        int nx = px + dx, ny = py + dy;
        if (!inBounds(nx, ny) || wall[ny][nx]) { repaint(); return; }

        int bi = boxIndexAt(nx, ny);
        if (bi >= 0) {
            int tx = nx + dx, ty = ny + dy;
            // 箱子只能被推到空地上（不能推墙、不能连推两个箱子）
            if (!inBounds(tx, ty) || wall[ty][tx] || boxIndexAt(tx, ty) >= 0) {
                repaint();
                return;
            }
            history.push(snapshot());
            boxes.get(bi)[0] = tx;
            boxes.get(bi)[1] = ty;
            pushes++;
        } else {
            history.push(snapshot());
        }

        px = nx;
        py = ny;
        moves++;

        if (allBoxesOnGoals()) {
            won = true;
            updateStatus();
            repaint();
            SwingUtilities.invokeLater(this::onWin);
            return;
        }
        updateStatus();
        repaint();
    }

    private void undo() {
        if (history.isEmpty()) return;
        Snapshot s = history.pop();
        px = s.px();
        py = s.py();
        boxes.clear();
        for (int[] b : s.boxes()) boxes.add(b.clone());
        won = false;
        moves = Math.max(0, moves - 1);
        pushes = s.pushes();
        updateStatus();
        repaint();
    }

    private Snapshot snapshot() {
        int[][] copy = new int[boxes.size()][];
        for (int i = 0; i < copy.length; i++) copy[i] = boxes.get(i).clone();
        return new Snapshot(px, py, copy, pushes);
    }

    private boolean inBounds(int x, int y) {
        return x >= 0 && y >= 0 && x < cols && y < rows;
    }

    private int boxIndexAt(int x, int y) {
        for (int i = 0; i < boxes.size(); i++) {
            int[] b = boxes.get(i);
            if (b[0] == x && b[1] == y) return i;
        }
        return -1;
    }

    private boolean allBoxesOnGoals() {
        for (int[] b : boxes) if (!goal[b[1]][b[0]]) return false;
        return true;
    }

    private void onWin() {
        if (levelIndex < LEVELS.length - 1) {
            String[] options = {"下一关", "重玩本关", "撤销一步"};
            int choice = JOptionPane.showOptionDialog(
                    SwingUtilities.getWindowAncestor(this),
                    "恭喜过关！用时 " + moves + " 步，推动 " + pushes + " 次。",
                    "过关",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.PLAIN_MESSAGE,
                    null, options, options[0]);
            if (choice == 0) loadLevel(levelIndex + 1);
            else if (choice == 1) loadLevel(levelIndex);
            else undo();
        } else {
            String[] options = {"再玩一次", "就到这里"};
            int choice = JOptionPane.showOptionDialog(
                    SwingUtilities.getWindowAncestor(this),
                    "全部 " + LEVELS.length + " 关通关！你太厉害了～",
                    "通关",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.PLAIN_MESSAGE,
                    null, options, options[0]);
            loadLevel(choice == 0 ? 0 : levelIndex);
        }
    }

    private void updateStatus() {
        if (statusLabel != null) {
            statusLabel.setText("  第 " + (levelIndex + 1) + " / " + LEVELS.length
                    + " 关     步数：" + moves + "     推动：" + pushes
                    + (won ? "     ✔ 已完成" : ""));
        }
    }

    // ---------------- 键盘绑定 ----------------
    private void bindKeys() {
        var im = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        var am = getActionMap();

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0), "up");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0), "down");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "left");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "right");
        im.put(KeyStroke.getKeyStroke('W'), "up");
        im.put(KeyStroke.getKeyStroke('S'), "down");
        im.put(KeyStroke.getKeyStroke('A'), "left");
        im.put(KeyStroke.getKeyStroke('D'), "right");
        im.put(KeyStroke.getKeyStroke('Z'), "undo");
        im.put(KeyStroke.getKeyStroke('R'), "restart");

        am.put("up", new AbstractAction() { public void actionPerformed(ActionEvent e) { step(0, -1); } });
        am.put("down", new AbstractAction() { public void actionPerformed(ActionEvent e) { step(0, 1); } });
        am.put("left", new AbstractAction() { public void actionPerformed(ActionEvent e) { step(-1, 0); } });
        am.put("right", new AbstractAction() { public void actionPerformed(ActionEvent e) { step(1, 0); } });
        am.put("undo", new AbstractAction() { public void actionPerformed(ActionEvent e) { undo(); } });
        am.put("restart", new AbstractAction() { public void actionPerformed(ActionEvent e) { loadLevel(levelIndex); } });
    }

    // ---------------- 绘制 ----------------
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (wall == null) return;
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int offX = (getWidth() - cols * TILE) / 2;
        int offY = (getHeight() - rows * TILE) / 2;
        if (offX < 0) offX = 0;
        if (offY < 0) offY = 0;
        g2.translate(offX, offY);

        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < cols; x++) {
                int cx = x * TILE, cy = y * TILE;
                if (wall[y][x]) drawWall(g2, cx, cy);
                else drawFloor(g2, cx, cy);
                if (goal[y][x]) drawGoal(g2, cx, cy);
            }
        }
        for (int[] b : boxes) drawBox(g2, b[0] * TILE, b[1] * TILE, goal[b[1]][b[0]]);
        drawPlayer(g2, px * TILE, py * TILE);
    }

    private void drawFloor(Graphics2D g, int x, int y) {
        g.setColor(new Color(238, 222, 190));
        g.fillRect(x, y, TILE, TILE);
        g.setColor(new Color(222, 204, 170));
        g.drawRect(x, y, TILE, TILE);
    }

    private void drawWall(Graphics2D g, int x, int y) {
        g.setColor(new Color(96, 74, 56));
        g.fillRect(x, y, TILE, TILE);
        g.setColor(new Color(128, 100, 76));
        g.fillRoundRect(x + 2, y + 2, TILE - 4, TILE - 4, 8, 8);
        g.setColor(new Color(80, 60, 46));
        g.drawRoundRect(x + 2, y + 2, TILE - 4, TILE - 4, 8, 8);
    }

    private void drawGoal(Graphics2D g, int x, int y) {
        int cx = x + TILE / 2, cy = y + TILE / 2;
        g.setColor(new Color(210, 60, 60));
        g.fillOval(cx - 7, cy - 7, 14, 14);
        g.setColor(new Color(255, 230, 230));
        g.fillOval(cx - 3, cy - 3, 6, 6);
    }

    private void drawBox(Graphics2D g, int x, int y, boolean onGoal) {
        int m = 5;
        Color base = onGoal ? new Color(106, 186, 92) : new Color(206, 138, 64);
        Color dark = onGoal ? new Color(70, 140, 60) : new Color(150, 92, 36);
        g.setColor(dark);
        g.fillRoundRect(x + m, y + m, TILE - 2 * m, TILE - 2 * m, 8, 8);
        g.setColor(base);
        g.fillRoundRect(x + m + 2, y + m + 2, TILE - 2 * m - 4, TILE - 2 * m - 4, 6, 6);
        // 箱子上的叉形纹路
        g.setColor(dark);
        g.drawLine(x + m + 6, y + m + 6, x + TILE - m - 6, y + TILE - m - 6);
        g.drawLine(x + TILE - m - 6, y + m + 6, x + m + 6, y + TILE - m - 6);
    }

    private void drawPlayer(Graphics2D g, int x, int y) {
        int cx = x + TILE / 2, cy = y + TILE / 2;
        g.setColor(new Color(52, 108, 200));
        g.fillOval(cx - 16, cy - 16, 32, 32);
        g.setColor(new Color(30, 70, 150));
        g.drawOval(cx - 16, cy - 16, 32, 32);

        // 根据朝向画眼睛
        g.setColor(Color.WHITE);
        int ex = facing == 2 ? 4 : facing == 1 ? -4 : 0;
        int ey = facing == 0 ? 4 : facing == 3 ? -4 : 0;
        int eyeOffsetX = 7, eyeOffsetY = 5;
        g.fillOval(cx - eyeOffsetX - 5 + ex, cy - eyeOffsetY - 5 + ey, 10, 10);
        g.fillOval(cx + eyeOffsetX - 5 + ex, cy - eyeOffsetY - 5 + ey, 10, 10);
        g.setColor(Color.BLACK);
        g.fillOval(cx - eyeOffsetX - 2 + ex, cy - eyeOffsetY - 2 + ey, 4, 4);
        g.fillOval(cx + eyeOffsetX - 2 + ex, cy - eyeOffsetY - 2 + ey, 4, 4);
    }

    // ---------------- 主窗口 ----------------
    private static void createAndShow() {
        JFrame frame = new JFrame("推箱子 Sokoban");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        Sokoban game = new Sokoban();

        // 顶部控制栏
        JToolBar bar = new JToolBar();
        bar.setFloatable(false);
        bar.setLayout(new FlowLayout(FlowLayout.LEFT, 6, 4));

        JLabel levelLabel = new JLabel("选关：");
        String[] names = new String[LEVELS.length];
        for (int i = 0; i < names.length; i++) names[i] = "第 " + (i + 1) + " 关";
        JComboBox<String> combo = new JComboBox<>(names);
        combo.addActionListener(e -> {
            if (!game.loading) game.loadLevel(combo.getSelectedIndex());
        });
        game.levelBox = combo;

        JButton prevBtn = new JButton("上一关");
        JButton restartBtn = new JButton("重开 (R)");
        JButton undoBtn = new JButton("撤销 (Z)");
        JButton nextBtn = new JButton("下一关");
        prevBtn.addActionListener(e -> game.loadLevel(game.levelIndex - 1));
        nextBtn.addActionListener(e -> game.loadLevel(game.levelIndex + 1));
        restartBtn.addActionListener(e -> game.loadLevel(game.levelIndex));
        undoBtn.addActionListener(e -> game.undo());

        bar.add(levelLabel);
        bar.add(combo);
        bar.addSeparator();
        bar.add(prevBtn);
        bar.add(restartBtn);
        bar.add(undoBtn);
        bar.add(nextBtn);

        // 底部状态栏
        JLabel status = new JLabel(" ");
        status.setFont(status.getFont().deriveFont(Font.PLAIN, 14f));
        status.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        game.statusLabel = status;

        JLabel help = new JLabel("    方向键 / WASD 移动     Z 撤销     R 重开     "
                + "把所有箱子推到红色目标点上即可过关");
        help.setFont(help.getFont().deriveFont(Font.PLAIN, 13f));
        help.setBorder(BorderFactory.createEmptyBorder(2, 6, 6, 6));

        JPanel south = new JPanel(new BorderLayout());
        south.add(status, BorderLayout.NORTH);
        south.add(help, BorderLayout.SOUTH);

        frame.setLayout(new BorderLayout());
        frame.add(bar, BorderLayout.NORTH);
        frame.add(game, BorderLayout.CENTER);
        frame.add(south, BorderLayout.SOUTH);

        game.loadLevel(0);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setMinimumSize(frame.getSize());
        frame.setVisible(true);
        game.requestFocusInWindow();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Sokoban::createAndShow);
    }
}
