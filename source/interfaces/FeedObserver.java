package interfaces;

import abstracts.User;
import models.Post;
import models.engagement.Comment;
import models.engagement.Interaction;
import models.engagement.ReactionRecord;
import models.engagement.VerificationResult;

/**
 * Giao diện Observer Pattern lắng nghe các sự kiện phát tán và kiểm chứng bài viết
 * (phục vụ log Console hoặc cập nhật giao diện UI mỏng mà không phụ thuộc vào tầng lõi).
 */
public interface FeedObserver {

    default void onPostPublished(Post post, User author) {
    }

    default void onUserReacted(ReactionRecord record, Interaction interaction, Comment comment) {
    }

    default void onPostDisputed(Post post, VerificationResult result) {
    }

    default void onPostVerified(Post post, FactVerifier verifier) {
    }
}
