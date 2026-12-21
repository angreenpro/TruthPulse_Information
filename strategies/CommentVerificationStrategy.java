package strategies;

import enums.PostStatus;
import interfaces.VerificationStrategy;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import models.Post;
import models.engagement.Comment;
import models.engagement.VerificationResult;

/**
 * Chiến lược kiểm chứng Tầng 1 dựa trên tổng điểm lập trường bình luận nhân uy tín tác giả (đơn giản hóa):
 * score = clamp(10 * tổng (suspicionWeight * credibilityWeight), 0, 100).
 */
public class CommentVerificationStrategy implements VerificationStrategy {
    public static final int MIN_COMMENTS = 2;
    public static final double POINTS_PER_UNIT = 10.0;
    public static final double DISPUTED_THRESHOLD = 60.0;

    @Override
    public VerificationResult evaluate(Post post) {
        Objects.requireNonNull(post, "Post khong duoc null");
        List<Comment> comments = post.getComments();

        if (comments.size() < MIN_COMMENTS) {
            return new VerificationResult(
                    PostStatus.UNVERIFIED,
                    0.0,
                    "Chua du binh luan de danh gia (" + comments.size() + "/" + MIN_COMMENTS + ")");
        }

        double weightedSum = comments.stream()
                .mapToDouble(comment -> comment.stance().getSuspicionWeight() * comment.credibilityWeight())
                .sum();

        double score = Math.max(0.0, Math.min(100.0, weightedSum * POINTS_PER_UNIT));
        PostStatus suggested = (score >= DISPUTED_THRESHOLD) ? PostStatus.DISPUTED : PostStatus.UNVERIFIED;
        String reason = String.format(
                Locale.US,
                "Comment score=%.1f (%d binh luan, sum=%.1f)",
                score,
                comments.size(),
                weightedSum);
        return new VerificationResult(suggested, score, reason);
    }
}
