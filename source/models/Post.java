package models;

import abstracts.User;
import enums.InteractionType;
import enums.PostStatus;
import enums.Topic;
import exceptions.InvalidPostScoreException;
import exceptions.UnauthorizedFactCheckException;
import interfaces.ContentAmplifier;
import interfaces.CsvExportable;
import interfaces.FactVerifier;
import interfaces.Interactable;
import interfaces.Reportable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import models.engagement.Comment;
import models.engagement.CommunityNote;
import models.engagement.Interaction;
import models.engagement.ReportRecord;
import models.engagement.VerificationResult;

/**
 * Lớp biểu diễn một bài viết trên mạng xã hội TruthPulse.
 * Đóng gói chặt trạng thái kiểm chứng, công thức độ giật gân hiệu dụng và dữ liệu tương tác.
 */
public class Post implements CsvExportable, Interactable, Reportable {
    private final String postId;
    private final String content;
    private final String authorUsername;
    private final Topic topic;
    private int viralityScore;
    private final boolean isActuallyFake;
    private PostStatus status;
    private int shareCount;
    private String verifiedBy;
    private double lastSuspicionScore;

    private final List<Interaction> interactions;
    private final List<Comment> comments;
    private final List<CommunityNote> communityNotes;
    private final List<ReportRecord> reports;

    /**
     * Khởi tạo bài viết với chủ đề mặc định {@link Topic#GENERAL}.
     */
    public Post(
            String postId,
            String content,
            String authorUsername,
            int viralityScore,
            boolean isActuallyFake
    ) throws InvalidPostScoreException {
        this(postId, content, authorUsername, Topic.GENERAL, viralityScore, isActuallyFake);
    }

    /**
     * Khởi tạo bài viết đầy đủ thông tin kèm chủ đề.
     */
    public Post(
            String postId,
            String content,
            String authorUsername,
            Topic topic,
            int viralityScore,
            boolean isActuallyFake
    ) throws InvalidPostScoreException {
        if (postId == null || postId.isBlank()) {
            throw new IllegalArgumentException("PostId khong duoc rong");
        }
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Noi dung bai viet khong duoc rong");
        }
        if (authorUsername == null || authorUsername.isBlank()) {
            throw new IllegalArgumentException("AuthorUsername khong duoc rong");
        }
        if (viralityScore < 1 || viralityScore > 100) {
            throw new InvalidPostScoreException(
                    "Diem viralityScore phai nam trong khoang [1, 100], nhan duoc: " + viralityScore);
        }

        this.postId = postId.trim();
        this.content = content;
        this.authorUsername = authorUsername.trim();
        this.topic = (topic != null) ? topic : Topic.GENERAL;
        this.viralityScore = viralityScore;
        this.isActuallyFake = isActuallyFake;
        this.status = PostStatus.UNVERIFIED;
        this.shareCount = 0;
        this.verifiedBy = null;
        this.lastSuspicionScore = 0.0;

        this.interactions = new ArrayList<>();
        this.comments = new ArrayList<>();
        this.communityNotes = new ArrayList<>();
        this.reports = new ArrayList<>();
    }

    /**
     * Độ giật gân hiệu dụng sau khi nhân với hệ số giảm trừ theo trạng thái kiểm chứng hiện tại.
     */
    public int getEffectiveVirality() {
        return (int) Math.floor(this.viralityScore * this.status.getViralityMultiplier());
    }

    /**
     * Khuếch đại độ nóng bài viết thông qua tác nhân có năng lực {@link ContentAmplifier}.
     */
    public void boostVirality(ContentAmplifier amplifier) throws InvalidPostScoreException {
        Objects.requireNonNull(amplifier, "ContentAmplifier khong duoc null");
        int bonus = amplifier.getInfluenceBonus();
        if (bonus <= 0) {
            throw new InvalidPostScoreException("Bonus khuech dai phai lon hon 0, nhan duoc: " + bonus);
        }
        if (!amplifier.canAmplify(this)) {
            return;
        }
        this.viralityScore = Math.min(100, this.viralityScore + bonus);
    }

    /**
     * Cập nhật trạng thái nghi vấn Tầng 1 từ kết quả phân tích tín hiệu đám đông.
     * Không ghi đè nếu bài viết đã được chuyên gia chốt trạng thái cuối.
     */
    public void markAsDisputed(VerificationResult result) {
        Objects.requireNonNull(result, "VerificationResult khong duoc null");
        this.lastSuspicionScore = result.suspicionScore();
        if (!this.status.isFinalized() && result.suggestedStatus() == PostStatus.DISPUTED) {
            this.status = PostStatus.DISPUTED;
        }
    }

    /**
     * Gắn nhãn cảnh báo tin giả (Tầng 2), chỉ cho phép tài khoản thực thi {@link FactVerifier}.
     */
    public void markAsFakeWarning(User actor) throws UnauthorizedFactCheckException {
        FactVerifier verifier = validateVerifier(actor);
        if (!this.status.isFinalized()) {
            this.status = PostStatus.FAKE_WARNING;
            this.verifiedBy = verifier.getVerifierId();
        }
    }

    /**
     * Xác nhận tin thật (Tầng 2), chỉ cho phép tài khoản thực thi {@link FactVerifier}.
     */
    public void markAsVerifiedTrue(User actor) throws UnauthorizedFactCheckException {
        FactVerifier verifier = validateVerifier(actor);
        if (!this.status.isFinalized()) {
            this.status = PostStatus.VERIFIED_TRUE;
            this.verifiedBy = verifier.getVerifierId();
        }
    }

    private FactVerifier validateVerifier(User actor) throws UnauthorizedFactCheckException {
        if (!(actor instanceof FactVerifier verifier)) {
            String actorName = (actor == null) ? "null" : actor.getUsername();
            throw new UnauthorizedFactCheckException(
                    "Tai khoan '" + actorName + "' khong co quyen FactVerifier de kiem chung bai viet");
        }
        String org = verifier.getOrganization();
        if (org == null || org.isBlank()) {
            throw new UnauthorizedFactCheckException(
                    "Chuyen gia '" + verifier.getVerifierId() + "' thieu thong tin to chuc kiem chung");
        }
        return verifier;
    }

    public void incrementShareCount() {
        this.shareCount++;
    }

    @Override
    public void addInteraction(Interaction interaction) {
        Objects.requireNonNull(interaction, "Interaction khong duoc null");
        interactions.add(interaction);
    }

    @Override
    public void addComment(Comment comment) {
        Objects.requireNonNull(comment, "Comment khong duoc null");
        comments.add(comment);
    }

    @Override
    public List<Interaction> getInteractions() {
        return Collections.unmodifiableList(interactions);
    }

    @Override
    public List<Comment> getComments() {
        return Collections.unmodifiableList(comments);
    }

    @Override
    public Map<InteractionType, Long> getInteractionStats() {
        EnumMap<InteractionType, Long> stats = interactions.stream()
                .collect(Collectors.groupingBy(
                        Interaction::type,
                        () -> new EnumMap<>(InteractionType.class),
                        Collectors.counting()));
        return Collections.unmodifiableMap(stats);
    }

    @Override
    public void addReport(ReportRecord report) {
        Objects.requireNonNull(report, "ReportRecord khong duoc null");
        reports.add(report);
    }

    @Override
    public List<ReportRecord> getReports() {
        return Collections.unmodifiableList(reports);
    }

    @Override
    public int getReportCount() {
        return reports.size();
    }

    public void addCommunityNote(CommunityNote note) {
        Objects.requireNonNull(note, "CommunityNote khong duoc null");
        communityNotes.add(note);
    }

    public List<CommunityNote> getCommunityNotes() {
        return Collections.unmodifiableList(communityNotes);
    }

    public String getPostId() {
        return postId;
    }

    public String getContent() {
        return content;
    }

    public String getAuthorUsername() {
        return authorUsername;
    }

    public Topic getTopic() {
        return topic;
    }

    public int getViralityScore() {
        return viralityScore;
    }

    public boolean isActuallyFake() {
        return isActuallyFake;
    }

    public PostStatus getStatus() {
        return status;
    }

    public int getShareCount() {
        return shareCount;
    }

    public String getVerifiedBy() {
        return verifiedBy;
    }

    public double getLastSuspicionScore() {
        return lastSuspicionScore;
    }

    @Override
    public String getCsvHeader() {
        return "postId,authorUsername,topic,baseVirality,effectiveVirality,"
                + "isActuallyFake,status,shareCount,interactionCount,commentCount,reportCount,verifiedBy";
    }

    @Override
    public String toCsvRow() {
        return String.join(",",
                CsvExportable.escapeCsv(postId),
                CsvExportable.escapeCsv(authorUsername),
                topic.name(),
                String.valueOf(viralityScore),
                String.valueOf(getEffectiveVirality()),
                String.valueOf(isActuallyFake),
                status.name(),
                String.valueOf(shareCount),
                String.valueOf(interactions.size()),
                String.valueOf(comments.size()),
                String.valueOf(reports.size()),
                CsvExportable.escapeCsv(verifiedBy));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Post other)) {
            return false;
        }
        return postId.equals(other.postId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(postId);
    }

    @Override
    public String toString() {
        return "Post[" + postId + ", author=" + authorUsername
                + ", status=" + status + ", effectiveVirality=" + getEffectiveVirality()
                + ", shares=" + shareCount + "]";
    }
}
