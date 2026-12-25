package models.user;

import abstracts.User;
import enums.CommentStance;
import enums.InteractionType;
import enums.PostStatus;
import enums.ReactionType;
import exceptions.InvalidUserDataException;
import exceptions.TruthPulseException;
import interfaces.FactVerifier;
import java.time.LocalDateTime;
import java.util.Objects;
import models.Post;
import models.engagement.Comment;
import models.engagement.Interaction;

/**
 * Chuyên gia kiểm chứng thông tin, thực thi {@link FactVerifier} để thẩm định
 * và gắn nhãn {@code FAKE_WARNING} hoặc {@code VERIFIED_TRUE} cho bài viết.
 */
public class FactCheckerUser extends User implements FactVerifier {
    public static final double CREDIBILITY_WEIGHT = 3.0;

    private final String organization;

    public FactCheckerUser(String username, String organization) throws InvalidUserDataException {
        super(username);
        if (organization == null || organization.isBlank()) {
            throw new InvalidUserDataException("To chuc (organization) cua FactCheckerUser khong duoc de trong");
        }
        this.organization = organization.trim();
    }

    @Override
    public String getVerifierId() {
        return username + " (" + organization + ")";
    }

    @Override
    public String getOrganization() {
        return organization;
    }

    @Override
    public PostStatus verify(Post post) {
        Objects.requireNonNull(post, "Post khong duoc null");
        return post.isActuallyFake() ? PostStatus.FAKE_WARNING : PostStatus.VERIFIED_TRUE;
    }

    @Override
    protected ReactionType evaluatePost(Post post) throws TruthPulseException {
        LocalDateTime now = LocalDateTime.now();

        if (verify(post) == PostStatus.FAKE_WARNING) {
            post.addInteraction(new Interaction(username, InteractionType.ANGRY, now));
            post.addComment(new Comment(
                    nextCommentId(post),
                    username,
                    getRoleName(),
                    "[" + organization + "] Xac minh: Day la tin gia, de nghi kiem chung nguon chinh thong.",
                    CommentStance.DEBUNK,
                    CREDIBILITY_WEIGHT,
                    now));
            post.markAsFakeWarning(this);
            return ReactionType.DEBUNKED_FAKE;
        }

        post.addInteraction(new Interaction(username, InteractionType.LIKE, now));
        post.addComment(new Comment(
                nextCommentId(post),
                username,
                getRoleName(),
                "[" + organization + "] Xac minh: Thong tin chinh xac va co can cu.",
                CommentStance.SUPPORT,
                CREDIBILITY_WEIGHT,
                now));
        post.markAsVerifiedTrue(this);
        return ReactionType.VERIFIED_TRUE;
    }

    @Override
    public String getRoleName() {
        return "FACT_CHECKER";
    }

    @Override
    public double getCredibilityWeight() {
        return CREDIBILITY_WEIGHT;
    }
}
