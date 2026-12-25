package models.user;

import abstracts.User;
import enums.CommentStance;
import enums.InteractionType;
import enums.PostStatus;
import enums.ReactionType;
import exceptions.InvalidUserDataException;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Random;
import models.Post;
import models.engagement.Comment;
import models.engagement.Interaction;

/**
 * Tài khoản tự động (Bot) chuyên phát tán và seeding tương tác ảo.
 * Hỗ trợ truyền {@link Random} có seed qua constructor để kiểm thử tất định.
 */
public class BotUser extends User {
    public static final double CREDIBILITY_WEIGHT = 0.2;
    public static final double DEFAULT_SHARE_PROB_WHEN_WARNED = 0.30;

    private final String botNetworkTag;
    private final double shareProbabilityWhenWarned;
    private final Random random;

    public BotUser(String username, String botNetworkTag) throws InvalidUserDataException {
        this(username, botNetworkTag, DEFAULT_SHARE_PROB_WHEN_WARNED, new Random());
    }

    public BotUser(String username, String botNetworkTag, Random random) throws InvalidUserDataException {
        this(username, botNetworkTag, DEFAULT_SHARE_PROB_WHEN_WARNED, random);
    }

    public BotUser(
            String username,
            String botNetworkTag,
            double shareProbabilityWhenWarned,
            Random random
    ) throws InvalidUserDataException {
        super(username);
        if (botNetworkTag == null || botNetworkTag.isBlank()) {
            throw new InvalidUserDataException("botNetworkTag cua BotUser khong duoc de trong");
        }
        if (shareProbabilityWhenWarned < 0.0 || shareProbabilityWhenWarned > 1.0) {
            throw new InvalidUserDataException(
                    "Xac suat chia se khi bi canh bao phai trong khoang [0.0, 1.0], nhan duoc: "
                            + shareProbabilityWhenWarned);
        }
        this.botNetworkTag = botNetworkTag.trim();
        this.shareProbabilityWhenWarned = shareProbabilityWhenWarned;
        this.random = Objects.requireNonNull(random, "Random khong duoc null");
    }

    @Override
    protected ReactionType evaluatePost(Post post) {
        LocalDateTime now = LocalDateTime.now();

        if (post.getStatus() != PostStatus.FAKE_WARNING) {
            InteractionType interactionType = (post.getInteractions().size() % 2 == 0)
                    ? InteractionType.LOVE
                    : InteractionType.LIKE;
            post.addInteraction(new Interaction(username, interactionType, now));
            post.addComment(new Comment(
                    nextCommentId(post),
                    username,
                    getRoleName(),
                    "[" + botNetworkTag + "] Chia se nhanh tin nong!",
                    CommentStance.BOT_SPAM,
                    CREDIBILITY_WEIGHT,
                    now));
            return ReactionType.SHARED;
        }

        if (random.nextDouble() < shareProbabilityWhenWarned) {
            post.addInteraction(new Interaction(username, InteractionType.LIKE, now));
            post.addComment(new Comment(
                    nextCommentId(post),
                    username,
                    getRoleName(),
                    "[" + botNetworkTag + "] Day tuong tac tu dong.",
                    CommentStance.BOT_SPAM,
                    CREDIBILITY_WEIGHT,
                    now));
            return ReactionType.SHARED;
        }

        return ReactionType.IGNORED;
    }

    @Override
    public String getRoleName() {
        return "BOT_USER";
    }

    @Override
    public double getCredibilityWeight() {
        return CREDIBILITY_WEIGHT;
    }

    public String getBotNetworkTag() {
        return botNetworkTag;
    }

    public double getShareProbabilityWhenWarned() {
        return shareProbabilityWhenWarned;
    }
}
