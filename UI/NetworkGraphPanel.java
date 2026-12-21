package UI;

import abstracts.User;
import enums.InteractionType;
import enums.PostStatus;
import enums.ReactionType;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.function.BiConsumer;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import models.Post;
import models.engagement.ReactionRecord;
import models.user.KOLUser;
import models.user.NormalUser;
import services.SocialNetwork;
import strategies.HybridVerificationStrategy;

/**
 * Panel vẽ trực quan đồ thị mạng xã hội theo từng lớp BFS và trạng thái phản ứng của các tài khoản.
 * Toàn bộ đồ họa được vẽ bằng {@link Graphics2D}, không phụ thuộc vào {@code JFrame} để hỗ trợ render headless.
 */
public class NetworkGraphPanel extends JPanel {
    private static final int HEADER_H = 92;
    private static final int LEGEND_H = 40;
    private static final int NODE_RADIUS = 24;

    private static final Color COLOR_AUTHOR = new Color(0x7E, 0x57, 0xC2);
    private static final Color COLOR_UNREACHED = new Color(0xBD, 0xBD, 0xBD);
    private static final Color COLOR_SHARED = new Color(0xE5, 0x39, 0x35);
    private static final Color COLOR_BOOSTED = new Color(0xB7, 0x1C, 0x1C);
    private static final Color COLOR_IGNORED = new Color(0x43, 0xA0, 0x47);
    private static final Color COLOR_DEBUNKED = new Color(0xFD, 0xD8, 0x35);
    private static final Color COLOR_VERIFIED_TRUE = new Color(0x00, 0x89, 0x7B);

    private static final Color EDGE_IDLE = new Color(0xCF, 0xD8, 0xDC);
    private static final Color EDGE_ACTIVE = new Color(0xE5, 0x73, 0x73);
    private static final Color RING_ACTIVE_USER = new Color(0x1E, 0x88, 0xE5);
    private static final Color RING_SELECTED_USER = new Color(0x5E, 0x35, 0xB1);

    private SocialNetwork network;
    private String postId;
    private String author;
    private final Map<String, ReactionType> reactions = new LinkedHashMap<>();
    private EnumMap<InteractionType, Long> interactionCounts = new EnumMap<>(InteractionType.class);
    private int shares;
    private int reports;
    private int virality;
    private PostStatus status = PostStatus.UNVERIFIED;
    private double suspicion;
    private String lastActiveUser;

    private final Map<String, Point> lastNodePositions = new HashMap<>();
    private String selectedUser;
    private BiConsumer<String, Boolean> userSelectionListener;

    public NetworkGraphPanel() {
        setPreferredSize(new Dimension(820, 620));
        setBackground(Color.WHITE);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                String hit = findNodeAt(e.getX(), e.getY());
                if (hit != null) {
                    selectedUser = hit;
                    repaint();
                    if (userSelectionListener != null) {
                        boolean openPostTab = e.getClickCount() >= 2 || SwingUtilities.isRightMouseButton(e);
                        userSelectionListener.accept(hit, openPostTab);
                    }
                }
            }
        });
    }

    private String findNodeAt(int x, int y) {
        for (Map.Entry<String, Point> entry : lastNodePositions.entrySet()) {
            Point p = entry.getValue();
            if (Math.hypot(x - p.x, y - p.y) <= NODE_RADIUS + 4.0) {
                return entry.getKey();
            }
        }
        return null;
    }

    public void setUserSelectionListener(BiConsumer<String, Boolean> listener) {
        this.userSelectionListener = listener;
    }

    public void setSelectedUser(String username) {
        this.selectedUser = username;
        repaint();
    }

    public String getSelectedUser() {
        return selectedUser;
    }

    public void setNetwork(SocialNetwork network) {
        this.network = network;
        this.selectedUser = null;
        this.lastNodePositions.clear();
        clearState();
    }

    public void clearState() {
        this.postId = null;
        this.author = null;
        this.reactions.clear();
        this.interactionCounts = new EnumMap<>(InteractionType.class);
        this.shares = 0;
        this.reports = 0;
        this.virality = 0;
        this.status = PostStatus.UNVERIFIED;
        this.suspicion = 0.0;
        this.lastActiveUser = null;
        repaint();
    }

    public void applyEvent(SimulationEvent event) {
        if (event == null) {
            return;
        }
        switch (event.type()) {
            case PUBLISHED -> {
                clearState();
                this.postId = event.postId();
                this.author = event.username();
                this.status = event.status();
                this.virality = event.effectiveVirality();
                this.suspicion = event.suspicionScore();
                this.reports = event.reportCount();
            }
            case REACTED -> {
                if (event.reaction() != null) {
                    this.reactions.put(event.username(), event.reaction());
                    if (event.reaction().shouldPropagate()) {
                        this.shares++;
                    }
                }
                if (event.interaction() != null) {
                    this.interactionCounts.merge(event.interaction(), 1L, Long::sum);
                }
                this.virality = event.effectiveVirality();
                this.status = event.status();
                this.suspicion = event.suspicionScore();
                this.reports = event.reportCount();
                this.lastActiveUser = event.username();
            }
            case DISPUTED, VERIFIED -> {
                this.status = event.status();
                this.virality = event.effectiveVirality();
                this.suspicion = event.suspicionScore();
            }
        }
        repaint();
    }

    /**
     * Đồng bộ chính xác trạng thái cuối cùng từ đối tượng {@link Post} và lịch sử {@link ReactionRecord}.
     */
    public void showPostResult(Post post, List<ReactionRecord> history) {
        if (post == null) {
            clearState();
            return;
        }
        this.postId = post.getPostId();
        this.author = post.getAuthorUsername();
        this.reactions.clear();
        if (history != null) {
            for (ReactionRecord record : history) {
                if (post.getPostId().equals(record.postId())) {
                    this.reactions.put(record.username(), record.action());
                }
            }
        }
        this.interactionCounts = new EnumMap<>(InteractionType.class);
        this.interactionCounts.putAll(post.getInteractionStats());
        this.shares = post.getShareCount();
        this.reports = post.getReportCount();
        this.status = post.getStatus();
        this.virality = post.getEffectiveVirality();
        this.suspicion = post.getLastSuspicionScore();
        this.lastActiveUser = null;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();

            drawHeader(g2, width);

            if (network == null || network.getUsers().isEmpty()) {
                drawCenteredMessage(g2, "Chưa có dữ liệu mạng", width, HEADER_H, height - LEGEND_H);
            } else {
                drawGraph(g2, width, height);
            }

            drawLegend(g2, width, height);
        } finally {
            g2.dispose();
        }
    }

    private void drawHeader(Graphics2D g2, int width) {
        g2.setColor(new Color(0xF8, 0xFA, 0xFC));
        g2.fillRect(0, 0, width, HEADER_H);
        g2.setColor(new Color(0xE1, 0xE4, 0xE8));
        g2.drawLine(0, HEADER_H - 1, width, HEADER_H - 1);

        if (postId == null) {
            g2.setFont(new Font("SansSerif", Font.BOLD, 14));
            g2.setColor(selectedUser != null ? RING_SELECTED_USER : new Color(0x57, 0x60, 0x6A));
            String prompt = (selectedUser != null)
                    ? "Đang chọn User: " + selectedUser + " – chuyển sang tab 'User tạo Post' (hoặc double-click node) để đăng bài"
                    : "Chưa có bài viết – chạy Test, tạo User mới hoặc click vào một User trên đồ thị để đăng bài";
            g2.drawString(prompt, 18, 50);
            return;
        }

        // Dòng 1: postId | Tác giả + Status badge
        g2.setFont(new Font("SansSerif", Font.BOLD, 14));
        g2.setColor(new Color(0x24, 0x29, 0x2F));
        String title = postId + " | Tác giả: " + author;
        g2.drawString(title, 16, 24);
        int titleW = g2.getFontMetrics().stringWidth(title);

        String badgeText = status.name();
        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        FontMetrics badgeFm = g2.getFontMetrics();
        int badgeW = badgeFm.stringWidth(badgeText) + 16;
        int badgeH = 20;
        int badgeX = 16 + titleW + 14;
        int badgeY = 9;
        g2.setColor(colorForStatus(status));
        g2.fillRoundRect(badgeX, badgeY, badgeW, badgeH, 10, 10);
        g2.setColor(Color.WHITE);
        g2.drawString(badgeText, badgeX + 8, badgeY + 14);

        // Dòng 2: Độ nóng hiệu dụng, Shares, Reports
        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g2.setColor(new Color(0x3B, 0x43, 0x4B));
        String metrics = "Độ nóng hiệu dụng: " + virality
                + "   |   Shares: " + shares
                + "   |   Reports: " + reports;
        g2.drawString(metrics, 16, 46);

        // Dòng 3: Thanh suspicion + vạch ngưỡng + đếm Interaction
        int barX = 16;
        int barY = 60;
        int barW = 220;
        int barH = 14;
        g2.setColor(new Color(0xE0, 0xE0, 0xE0));
        g2.fillRoundRect(barX, barY, barW, barH, 6, 6);

        double clamped = Math.max(0.0, Math.min(100.0, suspicion));
        int fillW = (int) Math.round((clamped / 100.0) * barW);
        Color barColor;
        if (clamped >= 80.0) {
            barColor = new Color(0xD3, 0x2F, 0x2F);
        } else if (clamped >= HybridVerificationStrategy.DISPUTED_THRESHOLD) {
            barColor = new Color(0xFB, 0x8C, 0x00);
        } else {
            barColor = new Color(0x42, 0xA5, 0xF5);
        }
        if (fillW > 0) {
            g2.setColor(barColor);
            g2.fillRoundRect(barX, barY, fillW, barH, 6, 6);
        }
        g2.setColor(new Color(0x9E, 0x9E, 0x9E));
        g2.drawRoundRect(barX, barY, barW, barH, 6, 6);

        // Vạch ngưỡng DISPUTED_THRESHOLD (60)
        int thresholdX = barX + (int) Math.round((HybridVerificationStrategy.DISPUTED_THRESHOLD / 100.0) * barW);
        g2.setColor(new Color(0x21, 0x21, 0x21));
        g2.drawLine(thresholdX, barY - 2, thresholdX, barY + barH + 2);

        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        String suspText = String.format(Locale.US, "Nghi vấn: %.1f / 100", suspicion);
        int suspX = barX + barW + 10;
        g2.setColor(new Color(0x24, 0x29, 0x2F));
        g2.drawString(suspText, suspX, 71);
        int suspW = g2.getFontMetrics().stringWidth(suspText);

        // Bộ đếm cảm xúc
        StringBuilder sb = new StringBuilder();
        for (InteractionType t : InteractionType.values()) {
            long c = interactionCounts.getOrDefault(t, 0L);
            if (!sb.isEmpty()) {
                sb.append("  ");
            }
            sb.append(t.name()).append(':').append(c);
        }
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g2.setColor(new Color(0x45, 0x5A, 0x64));
        g2.drawString(sb.toString(), suspX + suspW + 16, 71);
    }

    private void drawGraph(Graphics2D g2, int width, int height) {
        List<User> orderedUsers = new ArrayList<>(network.getUsers());
        Map<String, Integer> inDegree = new HashMap<>();
        for (User u : orderedUsers) {
            inDegree.putIfAbsent(u.getUsername(), 0);
            for (User f : u.getFollowers()) {
                inDegree.merge(f.getUsername(), 1, Integer::sum);
            }
        }

        Map<String, Integer> depthMap = new HashMap<>();
        Queue<User> bfs = new ArrayDeque<>();
        for (User u : orderedUsers) {
            if (inDegree.getOrDefault(u.getUsername(), 0) == 0) {
                depthMap.put(u.getUsername(), 0);
                bfs.offer(u);
            }
        }
        if (bfs.isEmpty() && !orderedUsers.isEmpty()) {
            User first = orderedUsers.get(0);
            depthMap.put(first.getUsername(), 0);
            bfs.offer(first);
        }

        int maxDepth = 0;
        while (!bfs.isEmpty()) {
            User curr = bfs.poll();
            int d = depthMap.get(curr.getUsername());
            for (User f : curr.getFollowers()) {
                if (!depthMap.containsKey(f.getUsername())) {
                    depthMap.put(f.getUsername(), d + 1);
                    if (d + 1 > maxDepth) {
                        maxDepth = d + 1;
                    }
                    bfs.offer(f);
                }
            }
        }

        for (User u : orderedUsers) {
            if (!depthMap.containsKey(u.getUsername())) {
                depthMap.put(u.getUsername(), maxDepth + 1);
            }
        }

        int totalDepths = 0;
        for (int d : depthMap.values()) {
            if (d > totalDepths) {
                totalDepths = d;
            }
        }
        int rowCount = totalDepths + 1;

        Map<Integer, List<User>> rows = new LinkedHashMap<>();
        for (int r = 0; r < rowCount; r++) {
            rows.put(r, new ArrayList<>());
        }
        for (User u : orderedUsers) {
            rows.get(depthMap.get(u.getUsername())).add(u);
        }

        int areaH = Math.max(120, height - HEADER_H - LEGEND_H);
        Map<String, Point> positions = new HashMap<>();
        for (Map.Entry<Integer, List<User>> entry : rows.entrySet()) {
            int depth = entry.getKey();
            List<User> rowUsers = entry.getValue();
            int y = HEADER_H + (depth + 1) * areaH / (rowCount + 1);
            int n = rowUsers.size();
            for (int i = 0; i < n; i++) {
                int x = (i + 1) * width / (n + 1);
                positions.put(rowUsers.get(i).getUsername(), new Point(x, y));
            }
        }
        lastNodePositions.clear();
        lastNodePositions.putAll(positions);

        // Vẽ các cạnh follow trước
        Stroke originalStroke = g2.getStroke();
        Stroke idleStroke = new BasicStroke(1.2f);
        Stroke activeStroke = new BasicStroke(2.6f);

        for (User u : orderedUsers) {
            Point p1 = positions.get(u.getUsername());
            if (p1 == null) {
                continue;
            }
            for (User f : u.getFollowers()) {
                Point p2 = positions.get(f.getUsername());
                if (p2 == null) {
                    continue;
                }
                boolean active = isEdgeActive(u.getUsername(), f.getUsername());
                g2.setColor(active ? EDGE_ACTIVE : EDGE_IDLE);
                g2.setStroke(active ? activeStroke : idleStroke);
                drawArrow(g2, p1.x, p1.y, p2.x, p2.y);
            }
        }
        g2.setStroke(originalStroke);

        // Vẽ các node User
        for (User u : orderedUsers) {
            Point p = positions.get(u.getUsername());
            if (p == null) {
                continue;
            }
            drawNode(g2, u, p.x, p.y);
        }
    }

    private boolean isEdgeActive(String fromUsername, String toUsername) {
        if (postId == null) {
            return false;
        }
        boolean fromPropagated = fromUsername.equals(author)
                || (reactions.containsKey(fromUsername) && reactions.get(fromUsername).shouldPropagate());
        return fromPropagated && reactions.containsKey(toUsername);
    }

    private void drawArrow(Graphics2D g2, int x1, int y1, int x2, int y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double dist = Math.hypot(dx, dy);
        if (dist <= NODE_RADIUS * 2.0 + 4.0) {
            return;
        }
        double ux = dx / dist;
        double uy = dy / dist;

        int sx = (int) Math.round(x1 + ux * NODE_RADIUS);
        int sy = (int) Math.round(y1 + uy * NODE_RADIUS);
        int ex = (int) Math.round(x2 - ux * (NODE_RADIUS + 2));
        int ey = (int) Math.round(y2 - uy * (NODE_RADIUS + 2));

        g2.drawLine(sx, sy, ex, ey);

        int arrowLen = 9;
        double angle = Math.atan2(dy, dx);
        double spread = Math.toRadians(26);
        int ax1 = (int) Math.round(ex - arrowLen * Math.cos(angle - spread));
        int ay1 = (int) Math.round(ey - arrowLen * Math.sin(angle - spread));
        int ax2 = (int) Math.round(ex - arrowLen * Math.cos(angle + spread));
        int ay2 = (int) Math.round(ey - arrowLen * Math.sin(angle + spread));
        g2.fillPolygon(new int[]{ex, ax1, ax2}, new int[]{ey, ay1, ay2}, 3);
    }

    private void drawNode(Graphics2D g2, User u, int cx, int cy) {
        String uname = u.getUsername();
        Color fillColor = colorForUserNode(uname);

        if (uname.equals(lastActiveUser)) {
            Stroke prev = g2.getStroke();
            g2.setColor(RING_ACTIVE_USER);
            g2.setStroke(new BasicStroke(3.0f));
            g2.drawOval(cx - NODE_RADIUS - 4, cy - NODE_RADIUS - 4,
                    (NODE_RADIUS + 4) * 2, (NODE_RADIUS + 4) * 2);
            g2.setStroke(prev);
        } else if (uname.equals(selectedUser)) {
            Stroke prev = g2.getStroke();
            g2.setColor(RING_SELECTED_USER);
            g2.setStroke(new BasicStroke(
                    2.6f,
                    BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND,
                    1.0f,
                    new float[]{5.0f, 4.0f},
                    0.0f));
            g2.drawOval(cx - NODE_RADIUS - 5, cy - NODE_RADIUS - 5,
                    (NODE_RADIUS + 5) * 2, (NODE_RADIUS + 5) * 2);
            g2.setStroke(prev);
        }

        g2.setColor(fillColor);
        g2.fillOval(cx - NODE_RADIUS, cy - NODE_RADIUS, NODE_RADIUS * 2, NODE_RADIUS * 2);

        g2.setColor(new Color(0x37, 0x47, 0x4F));
        g2.drawOval(cx - NODE_RADIUS, cy - NODE_RADIUS, NODE_RADIUS * 2, NODE_RADIUS * 2);

        // Viết tắt vai trò trong hình tròn
        String abbr = roleAbbreviation(u.getRoleName());
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        FontMetrics fm = g2.getFontMetrics();
        Color textColor = COLOR_DEBUNKED.equals(fillColor) ? Color.BLACK : Color.WHITE;
        g2.setColor(textColor);
        int textX = cx - fm.stringWidth(abbr) / 2;
        int textY = cy + (fm.getAscent() - fm.getDescent()) / 2;
        g2.drawString(abbr, textX, textY);

        // Tên username bên dưới hình tròn
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        FontMetrics nameFm = g2.getFontMetrics();
        g2.setColor(new Color(0x24, 0x29, 0x2F));
        int nameX = cx - nameFm.stringWidth(uname) / 2;
        int nameY = cy + NODE_RADIUS + 15;
        g2.drawString(uname, nameX, nameY);

        // Nếu có alertness (NormalUser hoặc KOLUser), hiển thị thêm dòng phụ
        Integer alertness = extractAlertness(u);
        if (alertness != null) {
            String alertText = "a=" + alertness;
            g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
            FontMetrics aFm = g2.getFontMetrics();
            g2.setColor(new Color(0x57, 0x60, 0x6A));
            g2.drawString(alertText, cx - aFm.stringWidth(alertText) / 2, nameY + 12);
        }
    }

    private Color colorForUserNode(String username) {
        if (postId != null && username.equals(author)) {
            return COLOR_AUTHOR;
        }
        ReactionType r = reactions.get(username);
        if (r == null) {
            return COLOR_UNREACHED;
        }
        return switch (r) {
            case SHARED -> COLOR_SHARED;
            case BOOSTED_BY_KOL -> COLOR_BOOSTED;
            case IGNORED -> COLOR_IGNORED;
            case DEBUNKED_FAKE -> COLOR_DEBUNKED;
            case VERIFIED_TRUE -> COLOR_VERIFIED_TRUE;
        };
    }

    private static Color colorForStatus(PostStatus status) {
        return switch (status) {
            case UNVERIFIED -> new Color(0x60, 0x7D, 0x8B);
            case DISPUTED -> new Color(0xFB, 0x8C, 0x00);
            case FAKE_WARNING -> new Color(0xD3, 0x2F, 0x2F);
            case VERIFIED_TRUE -> new Color(0x2E, 0x7D, 0x32);
        };
    }

    private static String roleAbbreviation(String roleName) {
        return switch (roleName) {
            case "BOT_USER" -> "BOT";
            case "KOL_USER" -> "KOL";
            case "FACT_CHECKER" -> "FC";
            case "NORMAL_USER" -> "USR";
            default -> "USR";
        };
    }

    private static Integer extractAlertness(User user) {
        if (user instanceof NormalUser normal) {
            return normal.getAlertness();
        }
        if (user instanceof KOLUser kol) {
            return kol.getAlertness();
        }
        return null;
    }

    private void drawLegend(Graphics2D g2, int width, int height) {
        int yTop = height - LEGEND_H;
        g2.setColor(new Color(0xF8, 0xFA, 0xFC));
        g2.fillRect(0, yTop, width, LEGEND_H);
        g2.setColor(new Color(0xE1, 0xE4, 0xE8));
        g2.drawLine(0, yTop, width, yTop);

        String[] labels = {
            "Tác giả", "Chưa nhận", "SHARED", "BOOSTED_BY_KOL",
            "IGNORED", "DEBUNKED_FAKE", "VERIFIED_TRUE"
        };
        Color[] colors = {
            COLOR_AUTHOR, COLOR_UNREACHED, COLOR_SHARED, COLOR_BOOSTED,
            COLOR_IGNORED, COLOR_DEBUNKED, COLOR_VERIFIED_TRUE
        };

        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        FontMetrics fm = g2.getFontMetrics();
        int x = 14;
        int dotY = yTop + 14;
        int textY = yTop + 24;
        for (int i = 0; i < labels.length; i++) {
            g2.setColor(colors[i]);
            g2.fillOval(x, dotY, 12, 12);
            g2.setColor(new Color(0x55, 0x55, 0x55));
            g2.drawOval(x, dotY, 12, 12);
            g2.setColor(new Color(0x24, 0x29, 0x2F));
            g2.drawString(labels[i], x + 16, textY);
            x += 16 + fm.stringWidth(labels[i]) + 16;
        }
    }

    private static void drawCenteredMessage(Graphics2D g2, String msg, int width, int yStart, int yEnd) {
        g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g2.setColor(new Color(0x75, 0x75, 0x75));
        FontMetrics fm = g2.getFontMetrics();
        int x = (width - fm.stringWidth(msg)) / 2;
        int y = yStart + (yEnd - yStart) / 2;
        g2.drawString(msg, x, y);
    }
}
