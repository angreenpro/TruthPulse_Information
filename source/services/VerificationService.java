package services;

import abstracts.User;
import enums.PostStatus;
import exceptions.UnauthorizedFactCheckException;
import interfaces.FactVerifier;
import interfaces.VerificationStrategy;
import java.util.Objects;
import models.Post;
import models.engagement.VerificationResult;
import strategies.HybridVerificationStrategy;

/**
 * Dịch vụ điều phối cơ chế kiểm chứng 2 tầng:
 * Tầng 1 đánh giá tín hiệu cộng đồng qua {@link VerificationStrategy},
 * Tầng 2 thẩm định và chốt cuối thông qua {@link FactVerifier}.
 */
public class VerificationService {
    private VerificationStrategy strategy;

    public VerificationService() {
        this(new HybridVerificationStrategy());
    }

    public VerificationService(VerificationStrategy strategy) {
        this.strategy = Objects.requireNonNull(strategy, "VerificationStrategy khong duoc null");
    }

    public VerificationStrategy getStrategy() {
        return strategy;
    }

    public void setStrategy(VerificationStrategy strategy) {
        this.strategy = Objects.requireNonNull(strategy, "VerificationStrategy khong duoc null");
    }

    /**
     * Đánh giá tín hiệu đám đông (Tầng 1). Không ghi đè nếu bài viết đã được chuyên gia chốt cuối.
     */
    public VerificationResult evaluateCrowdSignals(Post post) {
        Objects.requireNonNull(post, "Post khong duoc null");
        if (post.getStatus().isFinalized()) {
            return new VerificationResult(
                    post.getStatus(),
                    post.getLastSuspicionScore(),
                    "Bai viet da duoc chuyen gia chot trang thai " + post.getStatus());
        }

        VerificationResult result = strategy.evaluate(post);
        post.markAsDisputed(result);
        return result;
    }

    /**
     * Thẩm định và chốt nhãn kiểm chứng (Tầng 2) bởi một tác nhân có quyền {@link FactVerifier}.
     */
    public PostStatus verifyByExpert(User actor, Post post) throws UnauthorizedFactCheckException {
        Objects.requireNonNull(post, "Post khong duoc null");
        if (!(actor instanceof FactVerifier verifier)) {
            String actorName = (actor == null) ? "null" : actor.getUsername();
            throw new UnauthorizedFactCheckException(
                    "Tai khoan '" + actorName + "' khong co quyen FactVerifier de tham dinh bai viet");
        }

        PostStatus verdict = verifier.verify(post);
        if (verdict == PostStatus.FAKE_WARNING) {
            post.markAsFakeWarning(actor);
        } else {
            post.markAsVerifiedTrue(actor);
        }
        return post.getStatus();
    }
}
