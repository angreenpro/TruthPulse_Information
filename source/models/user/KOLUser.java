package models.user;

import abstracts.User;
import enums.CommentStance;
import enums.InteractionType;
import enums.PostStatus;
import enums.ReactionType;
import exceptions.InvalidUserDataException;
import exceptions.TruthPulseException;
import interfaces.ContentAmplifier;
import java.time.LocalDateTime;
import models.Post;
import models.engagement.Comment;
import models.engagement.Interaction;

/**
 * Người có sức ảnh hưởng (KOL), có năng lực khuếch đại độ nóng bài viết qua {@link ContentAmplifier}
 * nhưng từ chối chia sẻ khi bài viết bị nghi vấn hoặc cảnh báo tin giả để bảo vệ uy tín.
 */
public class KOLUser extends User implements ContentAmplifier {
    public static final double CREDIBILITY_WEIGHT = 1.5;
    public static final int DEFAULT_INFLUENCE_BONUS = 15;

    private final int alertness;
    private final int influenceBonus;

    public KOLUser(String username, int alertness) throws InvalidUserDataException {
        this(username, alertness, DEFAULT_INFLUENCE_BONUS);
    }

    public KOLUser(String username, int alertness, int influenceBonus) throws InvalidUserDataException {
        super(username);
        if (alertness < 0 || alertness > 100) {
            throw new InvalidUserDataException(
                    "Do canh giac (alertness) cua KOLUser phai trong khoang [0, 100], nhan duoc: " + alertness);
        }
        if (influenceBonus <= 0) {
            throw new InvalidUserDataException(
                    "Chi so khuech dai (influenceBonus) cua KOLUser phai lon hon 0, nhan duoc: " + influenceBonus);
        }
        this.alertness = alertness;
        this.influenceBonus = influenceBonus;
    }

    @Override
    public int getInfluenceBonus() {
        return influenceBonus;
    }

    @Override
    public boolean canAmplify(Post post) {
        return post != null
                && post.getStatus() != PostStatus.FAKE_WARNING
                && post.getStatus() != PostStatus.DISPUTED
                && post.getEffectiveVirality() > alertness;
    }

    @Override
    protected ReactionType evaluatePost(Post post) throws TruthPulseException {
        LocalDateTime now = LocalDateTime.now();

        if (canAmplify(post)) {
            post.boostVirality(this);
            post.addInteraction(new Interaction(username, InteractionType.WOW, now));
            post.addComment(new Comment(
                    nextCommentId(post),
                    username,
                    getRoleName(),
                    "Tin qua nong, moi nguoi cung theo doi!",
                    CommentStance.SUPPORT,
                    CREDIBILITY_WEIGHT,
                    now));
            return ReactionType.BOOSTED_BY_KOL;
        }

        PostStatus status = post.getStatus();
        InteractionType interactionType = (status == PostStatus.FAKE_WARNING || status == PostStatus.DISPUTED)
                ? InteractionType.ANGRY
                : InteractionType.HAHA;
        post.addInteraction(new Interaction(username, interactionType, now));
        post.addComment(new Comment(
                nextCommentId(post),
                username,
                getRoleName(),
                "Thong tin co dau hieu gay tranh cai, toi khong chia se.",
                CommentStance.SKEPTICAL,
                CREDIBILITY_WEIGHT,
                now));
        return ReactionType.IGNORED;
    }

    @Override
    public String getRoleName() {
        return "KOL_USER";
    }

    @Override
    public double getCredibilityWeight() {
        return CREDIBILITY_WEIGHT;
    }

    public int getAlertness() {
        return alertness;
    }
}
