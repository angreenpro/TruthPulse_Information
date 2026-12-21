package strategies;

import enums.PostStatus;
import interfaces.VerificationStrategy;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import models.Post;
import models.engagement.Interaction;
import models.engagement.VerificationResult;

/**
 * Chiến lược kiểm chứng Tầng 1 dựa trên tổng điểm cảm xúc nghi vấn (đơn giản hóa):
 * score = clamp(10 * tổng suspicionDelta, 0, 100).
 */
public class InteractionVerificationStrategy implements VerificationStrategy {
    public static final int MIN_INTERACTIONS = 3;
    public static final double POINTS_PER_DELTA = 10.0;
    public static final double DISPUTED_THRESHOLD = 60.0;

    @Override
    public VerificationResult evaluate(Post post) {
        Objects.requireNonNull(post, "Post khong duoc null");
        List<Interaction> interactions = post.getInteractions();

        if (interactions.size() < MIN_INTERACTIONS) {
            return new VerificationResult(
                    PostStatus.UNVERIFIED,
                    0.0,
                    "Chua du luot tuong tac de danh gia (" + interactions.size() + "/" + MIN_INTERACTIONS + ")");
        }

        int totalDelta = interactions.stream()
                .mapToInt(interaction -> interaction.type().getSuspicionDelta())
                .sum();

        double score = Math.max(0.0, Math.min(100.0, totalDelta * POINTS_PER_DELTA));
        PostStatus suggested = (score >= DISPUTED_THRESHOLD) ? PostStatus.DISPUTED : PostStatus.UNVERIFIED;
        String reason = String.format(
                Locale.US,
                "Interaction score=%.1f (%d tuong tac, delta=%d)",
                score,
                interactions.size(),
                totalDelta);
        return new VerificationResult(suggested, score, reason);
    }
}
