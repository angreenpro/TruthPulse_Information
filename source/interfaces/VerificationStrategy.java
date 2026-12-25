package interfaces;

import models.Post;
import models.engagement.VerificationResult;

/**
 * Giao diện Strategy Pattern cho các thuật toán đánh giá tín hiệu kiểm chứng từ cộng đồng (Tầng 1).
 */
public interface VerificationStrategy {

    /**
     * Đánh giá bài viết dựa trên tương tác, bình luận, báo cáo và trả về kết quả nghi vấn.
     */
    VerificationResult evaluate(Post post);

    /**
     * Tên định danh chiến lược kiểm chứng đang áp dụng.
     */
    default String getStrategyName() {
        return getClass().getSimpleName();
    }
}
