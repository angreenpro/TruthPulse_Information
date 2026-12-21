package UI;

import abstracts.User;
import enums.PostStatus;
import enums.Topic;
import exceptions.InvalidUserDataException;
import exceptions.TruthPulseException;
import interfaces.FactVerifier;
import interfaces.FeedObserver;
import interfaces.VerificationStrategy;
import java.awt.BorderLayout;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;
import models.Post;
import models.engagement.Comment;
import models.engagement.Interaction;
import models.engagement.ReactionRecord;
import models.engagement.VerificationResult;
import services.ScenarioRunner;
import services.SocialNetwork;
import services.UserFactory;

/**
 * Cửa sổ chính của giao diện Java Swing TruthPulse.
 * Thực thi {@link FeedObserver} để tiếp nhận sự kiện từ tầng lõi và phát lại trực quan từng bước bằng {@link Timer}.
 */
public class TruthPulseFrame extends JFrame implements FeedObserver {
    private static final int STEP_DELAY_MS = 450;

    private ScenarioRunner runner;
    private final UserFactory uiUserFactory = new UserFactory(ScenarioRunner.DEFAULT_RANDOM_SEED + 100);
    private final ControlPanel controlPanel;
    private final NetworkGraphPanel graphPanel;
    private final ActionAndLogPanel actionPanel;
    private final StatsBarPanel statsBar;

    private final Deque<SimulationEvent> pendingEvents = new ArrayDeque<>();
    private Timer replayTimer;
    private Post currentPost;

    @FunctionalInterface
    private interface SimulationAction {
        void run() throws Exception;
    }

    public TruthPulseFrame(ScenarioRunner runner) {
        super("TruthPulse – Mô phỏng lan truyền tin giả & kiểm chứng");
        this.runner = Objects.requireNonNull(runner, "ScenarioRunner khong duoc null");

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        controlPanel = new ControlPanel(this);
        graphPanel = new NetworkGraphPanel();
        actionPanel = new ActionAndLogPanel(this);
        statsBar = new StatsBarPanel();

        add(controlPanel, BorderLayout.NORTH);
        add(graphPanel, BorderLayout.CENTER);
        add(actionPanel, BorderLayout.EAST);
        add(statsBar, BorderLayout.SOUTH);

        setSize(1360, 820);
        setLocationRelativeTo(null);

        graphPanel.setUserSelectionListener((username, openPostTab) -> {
            if (openPostTab) {
                actionPanel.showPublishTabForUser(username);
            } else {
                actionPanel.selectAuthor(username);
            }
            statsBar.showMessage("Đã chọn tài khoản: " + username);
        });

        this.runner.getNetwork().addObserver(this);
        try {
            this.runner.ensureDefaultNetworkLoaded();
        } catch (IOException e) {
            statsBar.showError("Lỗi nạp file kịch bản: " + e.getMessage());
        }

        SocialNetwork network = this.runner.getNetwork();
        graphPanel.setNetwork(network);
        actionPanel.refreshAuthors(network.getUsers());
        for (String err : this.runner.getLastLoadErrors()) {
            actionPanel.appendLog("[LOAD] " + err);
        }
        refreshAll();
        statsBar.showMessage("Đã nạp " + network.getUsers().size()
                + " tài khoản. Chọn Test hoặc đăng bài mới.");
    }

    public static void launch(ScenarioRunner runner) {
        SwingUtilities.invokeLater(() -> {
            try {
                for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(info.getName())) {
                        UIManager.setLookAndFeel(info.getClassName());
                        break;
                    }
                }
            } catch (Exception ignored) {
                // Giữ Look & Feel mặc định nếu không nạp được Nimbus
            }
            new TruthPulseFrame(runner).setVisible(true);
        });
    }

    public static void main(String[] args) {
        launch(ScenarioRunner.createDefault());
    }

    @Override
    public void onPostPublished(Post post, User author) {
        this.currentPost = post;
        String msg = String.format("[PUBLISH] %s đăng %s (độ nóng %d, %s)",
                author.getUsername(),
                post.getPostId(),
                post.getEffectiveVirality(),
                post.isActuallyFake() ? "tin giả" : "tin thật");
        pendingEvents.addLast(new SimulationEvent(
                SimulationEvent.Type.PUBLISHED,
                post.getPostId(),
                author.getUsername(),
                author.getRoleName(),
                null,
                null,
                null,
                post.getEffectiveVirality(),
                post.getStatus(),
                post.getLastSuspicionScore(),
                post.getReportCount(),
                msg));
    }

    @Override
    public void onUserReacted(ReactionRecord record, Interaction interaction, Comment comment) {
        PostStatus st = (currentPost != null) ? currentPost.getStatus() : PostStatus.UNVERIFIED;
        double susp = (currentPost != null) ? currentPost.getLastSuspicionScore() : 0.0;
        int rep = (currentPost != null) ? currentPost.getReportCount() : 0;

        pendingEvents.addLast(new SimulationEvent(
                SimulationEvent.Type.REACTED,
                record.postId(),
                record.username(),
                record.userRole(),
                record.action(),
                interaction == null ? null : interaction.type(),
                comment == null ? null : comment.stance(),
                record.postViralityAtThatTime(),
                st,
                susp,
                rep,
                ""));
    }

    @Override
    public void onPostDisputed(Post post, VerificationResult result) {
        String msg = String.format(Locale.US, "[DISPUTED] %s → DISPUTED (nghi vấn %.1f) %s",
                post.getPostId(),
                result.suspicionScore(),
                result.summaryReason());
        pendingEvents.addLast(new SimulationEvent(
                SimulationEvent.Type.DISPUTED,
                post.getPostId(),
                post.getAuthorUsername(),
                "",
                null,
                null,
                null,
                post.getEffectiveVirality(),
                post.getStatus(),
                result.suspicionScore(),
                post.getReportCount(),
                msg));
    }

    @Override
    public void onPostVerified(Post post, FactVerifier verifier) {
        String msg = String.format("[VERIFIED] %s → %s bởi %s",
                post.getPostId(),
                post.getStatus(),
                verifier.getVerifierId());
        pendingEvents.addLast(new SimulationEvent(
                SimulationEvent.Type.VERIFIED,
                post.getPostId(),
                post.getAuthorUsername(),
                "",
                null,
                null,
                null,
                post.getEffectiveVirality(),
                post.getStatus(),
                post.getLastSuspicionScore(),
                post.getReportCount(),
                msg));
    }

    private void execute(boolean clearLog, SimulationAction action) {
        stopReplayTimer();
        pendingEvents.clear();
        if (clearLog) {
            actionPanel.clearReactionLog();
        }
        try {
            action.run();
        } catch (TruthPulseException e) {
            statsBar.showError(e.getFormattedMessage());
            actionPanel.appendLog("[ERROR] " + e.getFormattedMessage());
            JOptionPane.showMessageDialog(this, e.getFormattedMessage(),
                    "TruthPulse Exception", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException | IllegalStateException e) {
            statsBar.showError(e.getMessage());
            actionPanel.appendLog("[ERROR] " + e.getMessage());
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
        } catch (Exception e) {
            statsBar.showError("Lỗi hệ thống: " + e.getMessage());
            actionPanel.appendLog("[ERROR] " + e.getMessage());
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Lỗi hệ thống", JOptionPane.ERROR_MESSAGE);
        } finally {
            startReplay();
        }
    }

    private void startReplay() {
        if (pendingEvents.isEmpty()) {
            finishReplay();
            return;
        }
        if (controlPanel.isStepMode()) {
            setRunning(true);
            replayTimer = new Timer(STEP_DELAY_MS, ev -> {
                SimulationEvent next = pendingEvents.pollFirst();
                if (next == null) {
                    stopReplayTimer();
                    finishReplay();
                } else {
                    applyEvent(next);
                }
            });
            replayTimer.start();
        } else {
            while (!pendingEvents.isEmpty()) {
                applyEvent(pendingEvents.pollFirst());
            }
            finishReplay();
        }
    }

    private void applyEvent(SimulationEvent event) {
        graphPanel.applyEvent(event);
        if (event.type() == SimulationEvent.Type.REACTED) {
            actionPanel.addReactionRow(event);
        } else {
            actionPanel.appendLog(event.message());
        }
    }

    private void finishReplay() {
        setRunning(false);
        SocialNetwork network = runner.getNetwork();
        if (currentPost != null) {
            graphPanel.showPostResult(currentPost, network.getReactionHistory());
        }
        refreshAll();
    }

    private void stopReplayTimer() {
        if (replayTimer != null && replayTimer.isRunning()) {
            replayTimer.stop();
        }
    }

    private void setRunning(boolean running) {
        controlPanel.setRunning(running);
        actionPanel.setRunning(running);
    }

    private void refreshAll() {
        SocialNetwork network = runner.getNetwork();
        String strategyName = network.getVerificationService().getStrategy().getStrategyName();
        statsBar.refresh(network, strategyName, runner.getLastLoadErrors().size());
        actionPanel.refreshStatistics(network);
    }

    public SocialNetwork getNetwork() {
        return runner.getNetwork();
    }

    public void runTest(int testNumber) {
        switch (testNumber) {
            case 1 -> execute(true, () -> {
                Post p = runner.runTest1NoFactChecker(true);
                statsBar.showMessage("Test 1: " + p.getStatus()
                        + ", độ nóng " + p.getEffectiveVirality() + ", shares " + p.getShareCount());
            });
            case 2 -> execute(true, () -> {
                Post p = runner.runTest2EarlyFactChecker(true);
                statsBar.showMessage("Test 2: " + p.getStatus()
                        + ", độ nóng " + p.getEffectiveVirality() + ", shares " + p.getShareCount());
            });
            case 3 -> execute(true, () -> {
                List<String> logs = runner.runTest3Exceptions();
                logs.forEach(l -> actionPanel.appendLog("[CAUGHT] " + l));
                statsBar.showMessage("Test 3: bắt được " + logs.size()
                        + " ngoại lệ, ứng dụng không bị dừng");
                JOptionPane.showMessageDialog(this, String.join("\n", logs),
                        "Test 3 – Custom Exceptions", JOptionPane.INFORMATION_MESSAGE);
            });
            case 4 -> execute(true, () -> {
                Post p = runner.runTest4CrowdSignals(true);
                statsBar.showMessage("Test 4: " + p.getStatus()
                        + ", độ nóng " + p.getEffectiveVirality() + ", shares " + p.getShareCount());
            });
            default -> statsBar.showError("Kịch bản không hợp lệ: " + testNumber);
        }
    }

    public void runCombinedTests() {
        execute(true, () -> {
            runner.getNetwork().resetSimulationHistory();
            runner.runTest1NoFactChecker(false);
            runner.runTest2EarlyFactChecker(false);
            runner.runTest4CrowdSignals(false);
            statsBar.showMessage("Đã chạy gộp POST_01, POST_02, POST_04 – có thể Xuất CSV");
        });
    }

    public void openCreateUserTab() {
        actionPanel.showCreateUserTab();
    }

    public void openCreatePostTab() {
        actionPanel.showPublishTabForUser(graphPanel.getSelectedUser());
    }

    public void onAuthorComboSelected(String username) {
        if (username != null) {
            graphPanel.setSelectedUser(username);
            statsBar.showMessage("Đã chọn tài khoản: " + username);
        }
    }

    public void createCustomUser(
            String roleType,
            String username,
            String param1,
            String param2,
            String followSource,
            String initialFollower
    ) {
        try {
            validateNoDelimiter(username, "Username");
            validateNoDelimiter(param1, "Tham số");
            if (param2 != null) {
                validateNoDelimiter(param2, "Tham số phụ");
            }

            StringBuilder specLine = new StringBuilder("USER|")
                    .append(roleType).append('|')
                    .append(username == null ? "" : username.trim()).append('|')
                    .append(param1 == null ? "" : param1.trim());
            if (param2 != null && !param2.isBlank()) {
                specLine.append('|').append(param2.trim());
            }

            User newUser = uiUserFactory.create(specLine.toString());
            SocialNetwork network = runner.getNetwork();
            network.addUser(newUser);

            if (followSource != null && !followSource.isBlank()) {
                network.addFollow(followSource, newUser.getUsername());
            }
            if (initialFollower != null && !initialFollower.isBlank()) {
                network.addFollow(newUser.getUsername(), initialFollower);
            }

            actionPanel.refreshUsers(network.getUsers());
            actionPanel.selectAuthor(newUser.getUsername());
            actionPanel.onUserCreatedSucceeded();
            graphPanel.setSelectedUser(newUser.getUsername());
            graphPanel.repaint();
            refreshAll();
            actionPanel.appendLog("[USER] Đã tạo " + newUser.getRoleName() + ": " + newUser.getUsername());
            statsBar.showMessage("Đã tạo User: " + newUser.getUsername() + " (" + newUser.getRoleName() + ")");
        } catch (TruthPulseException e) {
            statsBar.showError(e.getFormattedMessage());
            actionPanel.appendLog("[ERROR] " + e.getFormattedMessage());
            JOptionPane.showMessageDialog(this, e.getFormattedMessage(),
                    "TruthPulse Exception", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException e) {
            statsBar.showError(e.getMessage());
            actionPanel.appendLog("[ERROR] " + e.getMessage());
            JOptionPane.showMessageDialog(this, e.getMessage(),
                    "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
        }
    }

    public void addFollowRelation(String authorUsername, String followerUsername) {
        try {
            SocialNetwork network = runner.getNetwork();
            network.addFollow(authorUsername, followerUsername);
            actionPanel.refreshUsers(network.getUsers());
            graphPanel.repaint();
            refreshAll();
            actionPanel.appendLog("[FOLLOW] " + authorUsername + " -> " + followerUsername);
            statsBar.showMessage("Đã kết nối follow: " + followerUsername + " theo dõi " + authorUsername);
        } catch (TruthPulseException e) {
            statsBar.showError(e.getFormattedMessage());
            actionPanel.appendLog("[ERROR] " + e.getFormattedMessage());
            JOptionPane.showMessageDialog(this, e.getFormattedMessage(),
                    "TruthPulse Exception", JOptionPane.WARNING_MESSAGE);
        }
    }

    private static void validateNoDelimiter(String value, String fieldName) throws InvalidUserDataException {
        if (value != null && (value.contains("|") || value.contains(","))) {
            throw new InvalidUserDataException(fieldName + " khong duoc chua ky tu '|' hoac ','");
        }
    }

    public void publishCustomPost(
            String author,
            String postId,
            String content,
            Topic topic,
            int score,
            boolean fake,
            boolean resetBeforePublish
    ) {
        execute(resetBeforePublish, () -> {
            if (resetBeforePublish) {
                runner.getNetwork().resetSimulationHistory();
            }
            Post post = new Post(postId, content, author, topic, score, fake);
            runner.getNetwork().broadcastPost(author, post);
            graphPanel.setSelectedUser(author);
            actionPanel.onPublishSucceeded();
            statsBar.showMessage("Đã phát tán " + postId + " từ " + author);
        });
    }

    public void applyStrategy(VerificationStrategy strategy) {
        Objects.requireNonNull(strategy, "VerificationStrategy khong duoc null");
        runner.getNetwork().getVerificationService().setStrategy(strategy);
        refreshAll();
        statsBar.showMessage("Đã chuyển chiến lược: " + strategy.getStrategyName());
    }

    public void exportReports() {
        try {
            List<Path> paths = runner.exportAllReports();
            StringBuilder sb = new StringBuilder("Đã xuất báo cáo CSV:\n");
            for (Path p : paths) {
                sb.append("• ").append(p).append('\n');
            }
            statsBar.showMessage("Đã xuất " + paths.size() + " file báo cáo CSV.");
            JOptionPane.showMessageDialog(this, sb.toString(),
                    "Xuất CSV thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            statsBar.showError("Lỗi xuất CSV: " + e.getMessage());
            JOptionPane.showMessageDialog(this, "Lỗi xuất CSV: " + e.getMessage(),
                    "Lỗi I/O", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void resetSimulation() {
        stopReplayTimer();
        pendingEvents.clear();
        runner.getNetwork().resetSimulationHistory();
        currentPost = null;
        graphPanel.clearState();
        actionPanel.clearReactionLog();
        setRunning(false);
        refreshAll();
        statsBar.showMessage("Đã reset lịch sử mô phỏng");
    }

    public void loadScenarioFromFile() {
        JFileChooser chooser = new JFileChooser(ScenarioRunner.resolveDataPath("data").toFile());
        chooser.setFileFilter(new FileNameExtensionFilter("CSV / TXT", "csv", "txt"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        try {
            ScenarioRunner fresh = ScenarioRunner.createDefault();
            List<String> errs = fresh.loadScenarioFile(file.toPath());

            stopReplayTimer();
            pendingEvents.clear();
            runner.getNetwork().removeObserver(this);

            runner = fresh;
            runner.getNetwork().addObserver(this);
            runner.getNetwork().getVerificationService().setStrategy(controlPanel.getSelectedStrategy());
            currentPost = null;

            SocialNetwork network = runner.getNetwork();
            graphPanel.setNetwork(network);
            actionPanel.refreshAuthors(network.getUsers());
            actionPanel.clearReactionLog();
            errs.forEach(err -> actionPanel.appendLog("[LOAD] " + err));
            setRunning(false);
            refreshAll();
            statsBar.showMessage("Đã nạp " + network.getUsers().size()
                    + " tài khoản từ " + file.getName() + " (" + errs.size() + " dòng lỗi)");
        } catch (IOException e) {
            statsBar.showError("Lỗi nạp file: " + e.getMessage());
            JOptionPane.showMessageDialog(this, "Lỗi nạp file: " + e.getMessage(),
                    "Lỗi I/O", JOptionPane.ERROR_MESSAGE);
        }
    }
}
