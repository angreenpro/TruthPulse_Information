package models.user;

import abstracts.User;
import enums.CommentStance;
import enums.InteractionType;
import enums.PostStatus;
import enums.ReactionType;
import enums.ReportReason;
import exceptions.InvalidUserDataException;
import java.time.LocalDateTime;
import models.Post;
import models.engagement.Comment;
import models.engagement.Interaction;
import models.engagement.ReportRecord;

/**
 * Tài khoản người dùng thông thường, quyết định chia sẻ hoặc cảnh giác dựa trên ngưỡng {@code alertness}.
 */
public class NormalUser extends User {
    public static final double CREDIBILITY_WEIGHT = 1.0;
    public static final int HIGH_ALERTNESS_REPORT_THRESHOLD = 70;

    private final int alertness;

    public NormalUser(String username, int alertness) throws InvalidUserDataException {
        super(username);
        if (alertness < 0 || alertness > 100) {
            throw new InvalidUserDataException(
                    "Do canh giac (alertness) cua NormalUser phai trong khoang [0, 100], nhan duoc: " + alertness);
        }
        this.alertness = alertness;
    }

    @Override
    protected ReactionType evaluatePost(Post post) {
        int effectiveVirality = post.getEffectiveVirality();
        PostStatus status = post.getStatus();
        LocalDateTime now = LocalDateTime.now();

        if (status != PostStatus.FAKE_WARNING && effectiveVirality > alertness) {
            InteractionType interactionType = (effectiveVirality - alertness >= 20)
                    ? InteractionType.WOW
                    : InteractionType.LIKE;
            post.addInteraction(new Interaction(username, interactionType, now));
            post.addComment(new Comment(
                    nextCommentId(post),
                    username,
                    getRoleName(),
                    "Thong tin dang chu y, chia se de moi nguoi cung biet.",
                    CommentStance.SUPPORT,
                    CREDIBILITY_WEIGHT,
                    now));
            return ReactionType.SHARED;
        }

        InteractionType interactionType = (status == PostStatus.FAKE_WARNING
                || status == PostStatus.DISPUTED
                || alertness - effectiveVirality >= 5)
                ? InteractionType.ANGRY
                : InteractionType.HAHA;
        post.addInteraction(new Interaction(username, interactionType, now));
        post.addComment(new Comment(
                nextCommentId(post),
                username,
                getRoleName(),
                "Thong tin chua duoc kiem chung ro rang, can kiem tra nguon.",
                CommentStance.SKEPTICAL,
                CREDIBILITY_WEIGHT,
                now));

        if (alertness >= HIGH_ALERTNESS_REPORT_THRESHOLD || status == PostStatus.DISPUTED) {
            post.addReport(new ReportRecord(now, username, post.getPostId(), ReportReason.MISINFORMATION));
        }
        return ReactionType.IGNORED;
    }

    @Override
    public String getRoleName() {
        return "NORMAL_USER";
    }

    @Override
    public double getCredibilityWeight() {
        return CREDIBILITY_WEIGHT;
    }

    public int getAlertness() {
        return alertness;
    }
}
