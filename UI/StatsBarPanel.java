package UI;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.Locale;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import models.Post;
import services.SocialNetwork;

/**
 * Thanh trạng thái phía dưới cửa sổ hiển thị số liệu tổng hợp và thông báo lỗi {@code TruthPulseException}.
 */
public class StatsBarPanel extends JPanel {
    private static final Color COLOR_NORMAL_MSG = new Color(0x42, 0x42, 0x42);
    private static final Color COLOR_ERROR_MSG = new Color(0xC6, 0x28, 0x28);

    private final JLabel usersLabel;
    private final JLabel postsLabel;
    private final JLabel sharesLabel;
    private final JLabel immunityLabel;
    private final JLabel strategyLabel;
    private final JLabel loadErrorsLabel;
    private final JLabel messageLabel;

    public StatsBarPanel() {
        super(new BorderLayout(8, 0));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xD0, 0xD7, 0xDE)),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        setBackground(new Color(0xF6, 0xF8, 0xFA));

        JPanel metricsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 2));
        metricsPanel.setOpaque(false);

        Font metricFont = new Font("SansSerif", Font.BOLD, 12);
        usersLabel = createMetricLabel("Users: 0", metricFont);
        postsLabel = createMetricLabel("Posts: 0", metricFont);
        sharesLabel = createMetricLabel("Shares: 0", metricFont);
        immunityLabel = createMetricLabel("Miễn dịch: 100.0%", metricFont);
        strategyLabel = createMetricLabel("Strategy: Hybrid", metricFont);
        loadErrorsLabel = createMetricLabel("Lỗi nạp file: 0", metricFont);

        metricsPanel.add(usersLabel);
        metricsPanel.add(postsLabel);
        metricsPanel.add(sharesLabel);
        metricsPanel.add(immunityLabel);
        metricsPanel.add(strategyLabel);
        metricsPanel.add(loadErrorsLabel);

        messageLabel = new JLabel("Sẵn sàng.");
        messageLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        messageLabel.setForeground(COLOR_NORMAL_MSG);
        messageLabel.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));

        add(metricsPanel, BorderLayout.WEST);
        add(messageLabel, BorderLayout.CENTER);
    }

    private static JLabel createMetricLabel(String initialText, Font font) {
        JLabel label = new JLabel(initialText);
        label.setFont(font);
        label.setForeground(new Color(0x24, 0x29, 0x2F));
        return label;
    }

    /**
     * Cập nhật các chỉ số tổng hợp từ {@link SocialNetwork}. Không ghi đè thông báo hiện tại.
     */
    public void refresh(SocialNetwork network, String strategyName, int loadErrorCount) {
        Objects.requireNonNull(network, "SocialNetwork khong duoc null");
        int userCount = network.getUsers().size();
        int postCount = network.getPosts().size();
        int totalShares = network.getPosts().stream().mapToInt(Post::getShareCount).sum();
        double immunity = network.calculateNetworkImmunityRate();

        usersLabel.setText("Users: " + userCount);
        postsLabel.setText("Posts: " + postCount);
        sharesLabel.setText("Shares: " + totalShares);
        immunityLabel.setText(String.format(Locale.US, "Miễn dịch: %.1f%%", immunity));
        strategyLabel.setText("Strategy: " + (strategyName == null ? "-" : strategyName));
        loadErrorsLabel.setText("Lỗi nạp file: " + loadErrorCount);
    }

    public void showMessage(String text) {
        messageLabel.setForeground(COLOR_NORMAL_MSG);
        messageLabel.setText(text == null ? "" : text);
    }

    public void showError(String text) {
        messageLabel.setForeground(COLOR_ERROR_MSG);
        messageLabel.setText(text == null ? "Lỗi không xác định" : text);
    }
}
