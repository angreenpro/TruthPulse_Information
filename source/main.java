import UI.TruthPulseFrame;
import abstracts.User;
import enums.CommentStance;
import enums.InteractionType;
import enums.PostStatus;
import enums.Topic;
import exceptions.TruthPulseException;
import interfaces.FactVerifier;
import interfaces.FeedObserver;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;
import models.Post;
import models.engagement.Comment;
import models.engagement.Interaction;
import models.engagement.ReactionRecord;
import models.engagement.VerificationResult;
import services.ScenarioRunner;
import services.SocialNetwork;
import strategies.CommentVerificationStrategy;
import strategies.HybridVerificationStrategy;
import strategies.InteractionVerificationStrategy;

/**
 * Điểm khởi chạy ứng dụng TruthPulse (hỗ trợ chế độ tự động {@code --auto} và Menu Console).
 */
public class main {

    private static class ConsoleFeedObserver implements FeedObserver {
        private boolean enabled = true;

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        @Override
        public void onPostPublished(Post post, User author) {
            if (!enabled) {
                return;
            }
            System.out.printf("[PUBLISH] %s (%s) dang bai %s [%s] | virality=%d | fake=%s%n",
                    author.getUsername(),
                    author.getRoleName(),
                    post.getPostId(),
                    post.getTopic(),
                    post.getEffectiveVirality(),
                    post.isActuallyFake());
        }

        @Override
        public void onUserReacted(ReactionRecord record, Interaction interaction, Comment comment) {
            if (!enabled) {
                return;
            }
            String interText = (interaction != null) ? interaction.type().name() : "NONE";
            String cmtText = (comment != null) ? comment.stance().name() : "NONE";
            System.out.printf("  -> [REACT] %-20s %-13s | %-15s | interact=%-6s | comment=%-9s | effVirality=%d%n",
                    record.username(),
                    "(" + record.userRole() + ")",
                    record.action(),
                    interText,
                    cmtText,
                    record.postViralityAtThatTime());
        }

        @Override
        public void onPostDisputed(Post post, VerificationResult result) {
            if (!enabled) {
                return;
            }
            System.out.printf("  !! [CROWD-DISPUTED] %s -> %s (suspicion=%.1f, effVirality=%d) | %s%n",
                    post.getPostId(),
                    post.getStatus(),
                    result.suspicionScore(),
                    post.getEffectiveVirality(),
                    result.summaryReason());
        }

        @Override
        public void onPostVerified(Post post, FactVerifier verifier) {
            if (!enabled) {
                return;
            }
            System.out.printf("  ** [EXPERT-VERIFIED] %s -> %s boi %s (effVirality=%d)%n",
                    post.getPostId(),
                    post.getStatus(),
                    verifier.getVerifierId(),
                    post.getEffectiveVirality());
        }
    }

    public static void main(String[] args) {
        ScenarioRunner runner = ScenarioRunner.createDefault();
        ConsoleFeedObserver observer = new ConsoleFeedObserver();
        runner.getNetwork().addObserver(observer);

        System.out.println("========================================================================");
        System.out.println("  TRUTHPULSE - HE THONG MO PHONG LAN TRUYEN TIN GIA & KIEM CHUNG OOP");
        System.out.println("========================================================================");

        try {
            List<String> loadErrors = runner.ensureDefaultNetworkLoaded();
            System.out.printf("Da nap %d tai khoan hop le tu '%s'.%n",
                    runner.getNetwork().getUsers().size(),
                    ScenarioRunner.DEFAULT_SCENARIO_CSV);
            if (!loadErrors.isEmpty()) {
                System.out.printf("Bo qua an toan %d dong du lieu loi khi nap file:%n", loadErrors.size());
                for (String err : loadErrors) {
                    System.out.println("  " + err);
                }
            }
        } catch (IOException e) {
            System.err.println("Loi doc file kich ban mac dinh: " + e.getMessage());
            return;
        }

        boolean uiMode = Arrays.stream(args).anyMatch(arg -> "--ui".equalsIgnoreCase(arg));
        if (uiMode) {
            runner.getNetwork().removeObserver(observer);
            System.out.println("Dang mo giao dien Swing...");
            TruthPulseFrame.launch(runner);
            return;
        }

        boolean autoMode = Arrays.stream(args).anyMatch(arg -> "--auto".equalsIgnoreCase(arg));
        if (autoMode) {
            runFullBenchmarkAndExport(runner, observer);
            return;
        }

        runInteractiveMenu(runner, observer);
    }

    private static void runInteractiveMenu(ScenarioRunner runner, ConsoleFeedObserver observer) {
        try (Scanner scanner = new Scanner(System.in)) {
            boolean running = true;
            while (running) {
                printMenu(runner.getNetwork());
                System.out.print("Chon chuc nang: ");
                if (!scanner.hasNextLine()) {
                    break;
                }
                String choice = scanner.nextLine().trim();
                switch (choice) {
                    case "1" -> runFullBenchmarkAndExport(runner, observer);
                    case "2" -> runSingleScenarioMenu(scanner, runner);
                    case "3" -> publishCustomPost(scanner, runner.getNetwork());
                    case "4" -> switchVerificationStrategy(scanner, runner.getNetwork());
                    case "5" -> searchAndShowAnalytics(scanner, runner.getNetwork());
                    case "6" -> exportReports(runner);
                    case "7" -> {
                        runner.getNetwork().removeObserver(observer);
                        TruthPulseFrame.launch(runner);
                        System.out.println("Da mo giao dien Swing. Dong cua so de thoat chuong trinh.");
                        running = false;
                    }
                    case "0" -> {
                        running = false;
                        System.out.println("Tam biet!");
                    }
                    default -> System.out.println("Lua chon khong hop le, vui long chon lai.");
                }
            }
        }
    }

    private static void printMenu(SocialNetwork network) {
        System.out.println();
        System.out.println("----------------------------- MENU TRUTHFALSE -----------------------------");
        System.out.println("Strategy Tang 1 hien tai: "
                + network.getVerificationService().getStrategy().getStrategyName());
        System.out.println("1. Chay tron bo 4 kich ban doi chung (Test 1..4), in bang & xuat CSV");
        System.out.println("2. Chay rieng tung kich ban (1, 2, 3 hoac 4)");
        System.out.println("3. Dang bai viet moi & mo phong BFS truc tiep");
        System.out.println("4. Doi chien luoc kiem chung Tang 1 (Hybrid / Interaction / Comment)");
        System.out.println("5. Tim kiem bai viet (findPosts) & Xem thong ke Stream API");
        System.out.println("6. Xuat bao cao mo phong ra bo file CSV (data/*.csv)");
        System.out.println("7. Mo giao dien do hoa (Swing UI)");
        System.out.println("0. Thoat");
    }

    private static void runFullBenchmarkAndExport(ScenarioRunner runner, ConsoleFeedObserver observer) {
        SocialNetwork network = runner.getNetwork();
        try {
            System.out.println("\n--- TEST 1: KHONG CO FACT-CHECKER (KOL KHUECH DAI) ---");
            Post p1 = runner.runTest1NoFactChecker(true);
            double immunity1 = network.calculateNetworkImmunityRate();

            System.out.println("\n--- TEST 2: CO FACT-CHECKER SOM O LAYER 1 ---");
            Post p2 = runner.runTest2EarlyFactChecker(true);
            double immunity2 = network.calculateNetworkImmunityRate();

            System.out.println("\n--- TEST 3: KIEM THU CUSTOM EXCEPTIONS (6 MA LOI) ---");
            List<String> exceptions = runner.runTest3Exceptions();
            for (String msg : exceptions) {
                System.out.println("  [CAUGHT] " + msg);
            }

            System.out.println("\n--- TEST 4: TRI TUE DAM DONG TU COMMENT & INTERACTION (TANG 1) ---");
            Post p4 = runner.runTest4CrowdSignals(true);
            double immunity4 = network.calculateNetworkImmunityRate();

            printBenchmarkComparison(p1, immunity1, p2, immunity2, p4, immunity4);

            // Chạy gộp một lượt không reset để file CSV và mục Thống kê lưu đủ cả 3 bài viết đối chứng
            observer.setEnabled(false);
            network.resetSimulationHistory();
            runner.runTest1NoFactChecker(false);
            runner.runTest2EarlyFactChecker(false);
            runner.runTest4CrowdSignals(false);
            observer.setEnabled(true);

            exportReports(runner);
        } catch (IOException | TruthPulseException e) {
            observer.setEnabled(true);
            System.err.println("Loi khi chay bo kich ban: " + e.getMessage());
        }
    }

    private static void printBenchmarkComparison(
            Post p1,
            double immunity1,
            Post p2,
            double immunity2,
            Post p4,
            double immunity4
    ) {
        System.out.println("\n==================== BANG DOI CHUNG KET QUA ====================");
        System.out.printf("%-8s | %-14s | %-11s | %-6s | %-9s | %-10s%n",
                "Test", "Status", "EffVirality", "Shares", "Suspicion", "Immunity");
        System.out.println("------------------------------------------------------------------");
        printSummaryRow("Test 1", p1, immunity1);
        printSummaryRow("Test 2", p2, immunity2);
        printSummaryRow("Test 4", p4, immunity4);
        System.out.println("==================================================================");
    }

    private static void printSummaryRow(String label, Post post, double immunity) {
        System.out.printf(Locale.US, "%-8s | %-14s | %-11d | %-6d | %-9.1f | %6.1f%%%n",
                label,
                post.getStatus(),
                post.getEffectiveVirality(),
                post.getShareCount(),
                post.getLastSuspicionScore(),
                immunity);
    }

    private static void runSingleScenarioMenu(Scanner scanner, ScenarioRunner runner) {
        System.out.print("Nhap so kich ban muon chay (1-4): ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String testId = scanner.nextLine().trim();
        try {
            switch (testId) {
                case "1" -> {
                    Post p = runner.runTest1NoFactChecker(true);
                    printPostSummary(p, runner.getNetwork());
                }
                case "2" -> {
                    Post p = runner.runTest2EarlyFactChecker(true);
                    printPostSummary(p, runner.getNetwork());
                }
                case "3" -> {
                    List<String> logs = runner.runTest3Exceptions();
                    System.out.println("Da bat duoc " + logs.size() + " ngoai le:");
                    logs.forEach(log -> System.out.println("  " + log));
                }
                case "4" -> {
                    Post p = runner.runTest4CrowdSignals(true);
                    printPostSummary(p, runner.getNetwork());
                }
                default -> System.out.println("Chi ho tro kich ban 1, 2, 3 hoac 4.");
            }
        } catch (IOException | TruthPulseException e) {
            System.out.println("Loi thuc thi kich ban: " + e.getMessage());
        }
    }

    private static void publishCustomPost(Scanner scanner, SocialNetwork network) {
        System.out.print("Tai khoan dang bai (vd Bot_01, User_An): ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String author = scanner.nextLine().trim();

        System.out.print("Ma bai viet (vd POST_CUSTOM_01): ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String postId = scanner.nextLine().trim();

        System.out.print("Noi dung bai viet: ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String content = scanner.nextLine().trim();

        System.out.print("Chu de (HEALTH/FINANCE/POLITICS/TECHNOLOGY/ENTERTAINMENT/GENERAL): ");
        if (!scanner.hasNextLine()) {
            return;
        }
        Topic topic = parseTopicOrDefault(scanner.nextLine().trim());

        System.out.print("Do nong ban dau (1-100): ");
        if (!scanner.hasNextLine()) {
            return;
        }
        int score;
        try {
            score = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println("Do nong phai la so nguyen.");
            return;
        }

        System.out.print("Co phai tin gia khong? (y/n): ");
        if (!scanner.hasNextLine()) {
            return;
        }
        boolean isFake = scanner.nextLine().trim().equalsIgnoreCase("y");

        try {
            Post post = new Post(postId, content, author, topic, score, isFake);
            network.broadcastPost(author, post);
            printPostSummary(post, network);
        } catch (TruthPulseException e) {
            System.out.println("[CAUGHT] " + e.getFormattedMessage());
        } catch (IllegalArgumentException e) {
            System.out.println("[INVALID INPUT] " + e.getMessage());
        }
    }

    private static Topic parseTopicOrDefault(String raw) {
        if (raw.isEmpty()) {
            return Topic.GENERAL;
        }
        try {
            return Topic.valueOf(raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            System.out.println("Chu de khong khop, dung mac dinh GENERAL.");
            return Topic.GENERAL;
        }
    }

    private static void switchVerificationStrategy(Scanner scanner, SocialNetwork network) {
        System.out.println("Chon chien luoc kiem chung Tang 1:");
        System.out.println("  1. HybridVerificationStrategy (Mac dinh: 40% Interaction + 60% Comment + Report)");
        System.out.println("  2. InteractionVerificationStrategy");
        System.out.println("  3. CommentVerificationStrategy");
        System.out.print("Lua chon: ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String opt = scanner.nextLine().trim();
        switch (opt) {
            case "1" -> network.getVerificationService().setStrategy(new HybridVerificationStrategy());
            case "2" -> network.getVerificationService().setStrategy(new InteractionVerificationStrategy());
            case "3" -> network.getVerificationService().setStrategy(new CommentVerificationStrategy());
            default -> {
                System.out.println("Lua chon khong hop le.");
                return;
            }
        }
        System.out.println("Da chuyen sang: "
                + network.getVerificationService().getStrategy().getStrategyName());
    }

    private static void searchAndShowAnalytics(Scanner scanner, SocialNetwork network) {
        System.out.printf(Locale.US, "%nTy le mien dich toan mang: %.1f%%%n",
                network.calculateNetworkImmunityRate());

        List<User> topGullible = network.getTopGullibleUsers(5);
        System.out.println("Top tai khoan chia se tin gia nhieu nhat:");
        if (topGullible.isEmpty()) {
            System.out.println("  (Chua co tai khoan nao chia se tin gia)");
        } else {
            topGullible.forEach(u -> System.out.printf("  - %s (%s): %d lan%n",
                    u.getUsername(), u.getRoleName(), u.getSharedFakeNewsCount()));
        }

        System.out.println("Tat ca bai viet da phat tan (" + network.getPosts().size() + "):");
        for (Post p : network.getPosts()) {
            printPostSummary(p, network);
        }

        System.out.print("Loc bai viet theo trang thai (UNVERIFIED/DISPUTED/FAKE_WARNING/VERIFIED_TRUE, bo trong de bo qua): ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String statusInput = scanner.nextLine().trim();
        if (!statusInput.isEmpty()) {
            try {
                PostStatus status = PostStatus.valueOf(statusInput.toUpperCase(Locale.ROOT));
                List<Post> matched = network.findPosts(status);
                System.out.println("Tim thay " + matched.size() + " bai viet co trang thai " + status + ":");
                matched.forEach(p -> System.out.println("  - " + p));
            } catch (IllegalArgumentException e) {
                System.out.println("Trang thai khong hop le.");
            }
        }
    }

    private static void printPostSummary(Post post, SocialNetwork network) {
        Map<InteractionType, Long> interStats = post.getInteractionStats();
        Map<CommentStance, Long> cmtStats = network.getCommentStanceStats(post);
        System.out.printf(Locale.US,
                "  [%s] status=%s | base=%d -> eff=%d | shares=%d | reports=%d | suspicion=%.1f%n"
                        + "       Interactions=%s | Comments=%s%n",
                post.getPostId(),
                post.getStatus(),
                post.getViralityScore(),
                post.getEffectiveVirality(),
                post.getShareCount(),
                post.getReportCount(),
                post.getLastSuspicionScore(),
                interStats,
                cmtStats);
    }

    private static void exportReports(ScenarioRunner runner) {
        try {
            List<Path> files = runner.exportAllReports();
            System.out.println("Da xuat bao cao CSV thanh cong:");
            for (Path path : files) {
                System.out.println("  - " + path);
            }
        } catch (IOException e) {
            System.err.println("Loi xuat file CSV: " + e.getMessage());
        }
    }
}
