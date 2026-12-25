package services;

import abstracts.User;
import enums.Topic;
import exceptions.InvalidPostScoreException;
import exceptions.TruthPulseException;
import exceptions.UnauthorizedFactCheckException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import models.Post;

/**
 * Bộ điều phối kịch bản mẫu dùng chung cho cả giao diện Console ({@code main.java})
 * và giao diện Swing ({@code UI/}) để tránh trùng lặp logic kiểm thử đối chứng.
 */
public class ScenarioRunner {
    public static final String DEFAULT_SCENARIO_CSV = "data/social_media.csv";
    public static final String DEFAULT_REACTIONS_CSV = "data/simulation_reactions.csv";
    public static final String DEFAULT_POSTS_CSV = "data/simulation_posts.csv";
    public static final String DEFAULT_USERS_CSV = "data/simulation_users.csv";
    public static final long DEFAULT_RANDOM_SEED = 42L;

    private final SocialNetwork network;
    private final DataPersistenceService persistenceService;
    private List<String> lastLoadErrors;

    public ScenarioRunner(SocialNetwork network, DataPersistenceService persistenceService) {
        this.network = Objects.requireNonNull(network, "SocialNetwork khong duoc null");
        this.persistenceService = Objects.requireNonNull(
                persistenceService, "DataPersistenceService khong duoc null");
        this.lastLoadErrors = Collections.emptyList();
    }

    public static ScenarioRunner createDefault() {
        SocialNetwork network = new SocialNetwork();
        DataPersistenceService persistence = new DataPersistenceService(new UserFactory(DEFAULT_RANDOM_SEED));
        return new ScenarioRunner(network, persistence);
    }

    /**
     * Tự động định vị đường dẫn file dữ liệu dù chương trình được chạy từ
     * thư mục gốc dự án ({@code Truth_False_Information/}) hay từ thư mục cha.
     */
    public static Path resolveDataPath(String relativePath) {
        Objects.requireNonNull(relativePath, "relativePath khong duoc null");
        Path direct = Path.of(relativePath);
        if (Files.exists(direct) || Files.exists(Path.of("data"))) {
            return direct;
        }
        Path nestedRoot = Path.of("Truth_False_Information");
        if (Files.isDirectory(nestedRoot)) {
            return nestedRoot.resolve(relativePath);
        }
        return direct;
    }

    /**
     * Nạp mạng lưới mặc định từ {@code data/social_media.csv} nếu mạng đang trống.
     */
    public List<String> ensureDefaultNetworkLoaded() throws IOException {
        if (network.getUsers().isEmpty()) {
            this.lastLoadErrors = persistenceService.loadScenario(
                    resolveDataPath(DEFAULT_SCENARIO_CSV), network);
        }
        return lastLoadErrors;
    }

    /**
     * Nạp kịch bản từ một file tùy chọn vào mạng hiện tại (mạng phải đang trống).
     */
    public List<String> loadScenarioFile(Path filePath) throws IOException {
        Objects.requireNonNull(filePath, "Path khong duoc null");
        if (!network.getUsers().isEmpty()) {
            throw new IllegalStateException("Mang da co du lieu, hay tao ScenarioRunner moi truoc khi nap file khac");
        }
        this.lastLoadErrors = persistenceService.loadScenario(filePath, network);
        return lastLoadErrors;
    }

    /**
     * Đặt lại lịch sử mô phỏng và nạp lại kịch bản mặc định nếu mạng chưa có dữ liệu.
     */
    public List<String> reloadDefaultNetwork() throws IOException {
        network.resetSimulationHistory();
        if (network.getUsers().isEmpty()) {
            this.lastLoadErrors = persistenceService.loadScenario(
                    resolveDataPath(DEFAULT_SCENARIO_CSV), network);
        }
        return lastLoadErrors;
    }

    /**
     * Test 1: Bot_01 đăng tin giả (không có Fact-Checker ở Layer 1), KOL_Celeb khuếch đại lên 85.
     */
    public Post runTest1NoFactChecker(boolean resetBeforeRun) throws IOException, TruthPulseException {
        ensureDefaultNetworkLoaded();
        if (resetBeforeRun) {
            network.resetSimulationHistory();
        }
        Post post1 = new Post(
                "POST_01",
                "Tin soc: Ngan hang sap dong cua hang loat vao ngay mai!",
                "Bot_01",
                Topic.FINANCE,
                70,
                true);
        network.broadcastPost(post1);
        return post1;
    }

    /**
     * Test 2: Bot_02 đăng tin giả, ChuyenGia_KiemChung đứng đầu Layer 1 gắn FAKE_WARNING (-50%).
     */
    public Post runTest2EarlyFactChecker(boolean resetBeforeRun) throws IOException, TruthPulseException {
        ensureDefaultNetworkLoaded();
        if (resetBeforeRun) {
            network.resetSimulationHistory();
        }
        Post post2 = new Post(
                "POST_02",
                "Tin gia: Uong nuoc chanh nong chua khoi ung thu trong 3 ngay!",
                "Bot_02",
                Topic.HEALTH,
                70,
                true);
        network.broadcastPost(post2);
        return post2;
    }

    /**
     * Test 3: Tổng hợp các ngoại lệ từ file CSV và bổ sung kiểm thử ngoại lệ lúc chạy
     * ({@link InvalidPostScoreException}, {@link UnauthorizedFactCheckException}).
     */
    public List<String> runTest3Exceptions() throws IOException {
        ensureDefaultNetworkLoaded();
        List<String> caughtExceptions = new ArrayList<>(lastLoadErrors);

        try {
            new Post("POST_ERR_SCORE", "Noi dung test diem khong hop le", "Bot_01", Topic.GENERAL, 150, true);
        } catch (InvalidPostScoreException e) {
            caughtExceptions.add("[Runtime] " + e.getFormattedMessage());
        }

        try {
            Post samplePost = new Post(
                    "POST_ERR_AUTH",
                    "Bai viet kiem thu phan quyen FactVerifier",
                    "Bot_01",
                    Topic.GENERAL,
                    60,
                    true);
            User normalUser = network.getUser("User_An");
            network.getVerificationService().verifyByExpert(normalUser, samplePost);
        } catch (UnauthorizedFactCheckException e) {
            caughtExceptions.add("[Runtime] " + e.getFormattedMessage());
        } catch (TruthPulseException e) {
            caughtExceptions.add("[Runtime] " + e.getFormattedMessage());
        }

        return Collections.unmodifiableList(caughtExceptions);
    }

    /**
     * Test 4: Bot_03 đăng tin giả, 3 NormalUser cảnh giác cao tương tác/comment đẩy bài sang DISPUTED (-25%)
     * và chặn đứng đà khuếch đại của KOL_Celeb.
     */
    public Post runTest4CrowdSignals(boolean resetBeforeRun) throws IOException, TruthPulseException {
        ensureDefaultNetworkLoaded();
        if (resetBeforeRun) {
            network.resetSimulationHistory();
        }
        Post post4 = new Post(
                "POST_04",
                "Tin don: Lo hong bao mat nghiem trong khien toan bo may chu ngung hoat dong!",
                "Bot_03",
                Topic.TECHNOLOGY,
                70,
                true);
        network.broadcastPost(post4);
        return post4;
    }

    /**
     * Xuất toàn bộ lịch sử phản ứng, bài viết và thống kê người dùng ra 3 file CSV trong {@code data/}.
     */
    public List<Path> exportAllReports() throws IOException {
        Path reactionsPath = resolveDataPath(DEFAULT_REACTIONS_CSV);
        Path postsPath = resolveDataPath(DEFAULT_POSTS_CSV);
        Path usersPath = resolveDataPath(DEFAULT_USERS_CSV);

        persistenceService.exportCsv(reactionsPath, new ArrayList<>(network.getReactionHistory()));
        persistenceService.exportCsv(postsPath, new ArrayList<>(network.getPosts()));
        persistenceService.exportCsv(usersPath, new ArrayList<>(network.getUsers()));

        return List.of(reactionsPath, postsPath, usersPath);
    }

    public SocialNetwork getNetwork() {
        return network;
    }

    public DataPersistenceService getPersistenceService() {
        return persistenceService;
    }

    public List<String> getLastLoadErrors() {
        return lastLoadErrors;
    }
}
