package strategies;

import enums.PostStatus;
import interfaces.VerificationStrategy;
import java.util.Locale;
import java.util.Objects;
import models.Post;
import models.engagement.VerificationResult;

/**
 * Chiến lược kiểm chứng Tầng 1 kết hợp (Composite Strategy, đơn giản hóa):
 * score = clamp((Interaction + Comment) / 2 + 5 * reportCount, 0, 100).
 */
public class HybridVerificationStrategy implements VerificationStrategy {
    public static final double REPORT_POINTS_EACH = 5.0;
    public static final double DISPUTED_THRESHOLD = 60.0;

    private final InteractionVerificationStrategy interactionStrategy;
    private final CommentVerificationStrategy commentStrategy;

    public HybridVerificationStrategy() {
        this(new InteractionVerificationStrategy(), new CommentVerificationStrategy());
    }

    public HybridVerificationStrategy(
            InteractionVerificationStrategy interactionStrategy,
            CommentVerificationStrategy commentStrategy
    ) {
        this.interactionStrategy = Objects.requireNonNull(
                interactionStrategy, "InteractionVerificationStrategy khong duoc null");
        this.commentStrategy = Objects.requireNonNull(
                commentStrategy, "CommentVerificationStrategy khong duoc null");
    }

    @Override
    public VerificationResult evaluate(Post post) {
        Objects.requireNonNull(post, "Post khong duoc null");

        VerificationResult interResult = interactionStrategy.evaluate(post);
        VerificationResult commentResult = commentStrategy.evaluate(post);
        double reportBonus = post.getReportCount() * REPORT_POINTS_EACH;

        double combined = (interResult.suspicionScore() + commentResult.suspicionScore()) / 2.0 + reportBonus;
        double hybridScore = Math.max(0.0, Math.min(100.0, combined));

        PostStatus suggested = (hybridScore >= DISPUTED_THRESHOLD) ? PostStatus.DISPUTED : PostStatus.UNVERIFIED;
        String reason = String.format(
                Locale.US,
                "Hybrid score=%.1f (Interaction=%.1f, Comment=%.1f, Reports=+%.0f)",
                hybridScore,
                interResult.suspicionScore(),
                commentResult.suspicionScore(),
                reportBonus);
        return new VerificationResult(suggested, hybridScore, reason);
    }
}
