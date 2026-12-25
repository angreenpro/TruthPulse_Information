package models.engagement;

import enums.PostStatus;
import java.util.Objects;

/**
 * Kết quả đánh giá tín hiệu kiểm chứng đám đông từ VerificationStrategy.
 */
public record VerificationResult(
        PostStatus suggestedStatus,
        double suspicionScore,
        String summaryReason
) {

    public VerificationResult {
        Objects.requireNonNull(suggestedStatus, "SuggestedStatus khong duoc null");
        suspicionScore = Math.max(0.0, Math.min(100.0, suspicionScore));
        summaryReason = (summaryReason == null || summaryReason.isBlank())
                ? "Khong co ly do chi tiet"
                : summaryReason;
    }
}
