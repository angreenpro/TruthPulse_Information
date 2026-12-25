package enums;

/**
 * Lập trường của bình luận đối với tính xác thực của bài viết.
 */
public enum CommentStance {
    SUPPORT(-2.0),
    NEUTRAL(0.0),
    SKEPTICAL(3.0),
    DEBUNK(5.0),
    BOT_SPAM(4.0);

    private final double suspicionWeight;

    CommentStance(double suspicionWeight) {
        this.suspicionWeight = suspicionWeight;
    }

    public double getSuspicionWeight() {
        return suspicionWeight;
    }
}
