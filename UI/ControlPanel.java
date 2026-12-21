package UI;

import interfaces.VerificationStrategy;
import java.awt.Color;
import java.awt.FlowLayout;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import strategies.CommentVerificationStrategy;
import strategies.HybridVerificationStrategy;
import strategies.InteractionVerificationStrategy;

/**
 * Thanh công cụ điều khiển phía trên cửa sổ: nạp file, chọn chiến lược kiểm chứng,
 * chạy 4 kịch bản đối chứng, xuất CSV và reset mô phỏng.
 */
public class ControlPanel extends JPanel {
    private final JButton loadCsvButton;
    private final JComboBox<String> strategyCombo;
    private final JButton test1Button;
    private final JButton test2Button;
    private final JButton test3Button;
    private final JButton test4Button;
    private final JButton combinedButton;
    private final JButton createUserQuickButton;
    private final JButton createPostQuickButton;
    private final JCheckBox stepModeCheck;
    private final JButton exportCsvButton;
    private final JButton resetButton;

    public ControlPanel(TruthPulseFrame frame) {
        super(new FlowLayout(FlowLayout.LEFT, 6, 6));
        Objects.requireNonNull(frame, "TruthPulseFrame khong duoc null");

        setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xD0, 0xD7, 0xDE)));
        setBackground(new Color(0xF6, 0xF8, 0xFA));

        loadCsvButton = new JButton("Nạp CSV…");
        loadCsvButton.addActionListener(e -> frame.loadScenarioFromFile());

        strategyCombo = new JComboBox<>(new String[]{
            "Hybrid (mặc định)",
            "Interaction",
            "Comment"
        });
        strategyCombo.addActionListener(e -> frame.applyStrategy(getSelectedStrategy()));

        test1Button = new JButton("Test 1");
        test1Button.setToolTipText("Không có Fact-Checker – KOL khuếch đại");
        test1Button.addActionListener(e -> frame.runTest(1));

        test2Button = new JButton("Test 2");
        test2Button.setToolTipText("Fact-Checker sớm ở Layer 1");
        test2Button.addActionListener(e -> frame.runTest(2));

        test3Button = new JButton("Test 3");
        test3Button.setToolTipText("Bắt 6 Custom Exceptions");
        test3Button.addActionListener(e -> frame.runTest(3));

        test4Button = new JButton("Test 4");
        test4Button.setToolTipText("Trí tuệ đám đông → DISPUTED");
        test4Button.addActionListener(e -> frame.runTest(4));

        combinedButton = new JButton("Chạy gộp 1+2+4");
        combinedButton.addActionListener(e -> frame.runCombinedTests());

        createUserQuickButton = new JButton("+ User");
        createUserQuickButton.setToolTipText("Mở tab Tạo User & Follow");
        createUserQuickButton.addActionListener(e -> frame.openCreateUserTab());

        createPostQuickButton = new JButton("+ Post");
        createPostQuickButton.setToolTipText("Mở tab User tạo Post");
        createPostQuickButton.addActionListener(e -> frame.openCreatePostTab());

        stepModeCheck = new JCheckBox("Chạy từng bước", true);
        stepModeCheck.setOpaque(false);

        exportCsvButton = new JButton("Xuất CSV");
        exportCsvButton.addActionListener(e -> frame.exportReports());

        resetButton = new JButton("Reset");
        resetButton.addActionListener(e -> frame.resetSimulation());

        add(loadCsvButton);
        add(new JLabel("Chiến lược:"));
        add(strategyCombo);
        add(test1Button);
        add(test2Button);
        add(test3Button);
        add(test4Button);
        add(combinedButton);
        add(createUserQuickButton);
        add(createPostQuickButton);
        add(stepModeCheck);
        add(exportCsvButton);
        add(resetButton);
    }

    public boolean isStepMode() {
        return stepModeCheck.isSelected();
    }

    public VerificationStrategy getSelectedStrategy() {
        int idx = strategyCombo.getSelectedIndex();
        return switch (idx) {
            case 1 -> new InteractionVerificationStrategy();
            case 2 -> new CommentVerificationStrategy();
            default -> new HybridVerificationStrategy();
        };
    }

    public void setRunning(boolean running) {
        boolean enabled = !running;
        loadCsvButton.setEnabled(enabled);
        strategyCombo.setEnabled(enabled);
        test1Button.setEnabled(enabled);
        test2Button.setEnabled(enabled);
        test3Button.setEnabled(enabled);
        test4Button.setEnabled(enabled);
        combinedButton.setEnabled(enabled);
        createUserQuickButton.setEnabled(enabled);
        createPostQuickButton.setEnabled(enabled);
        exportCsvButton.setEnabled(enabled);
        resetButton.setEnabled(enabled);
    }
}
