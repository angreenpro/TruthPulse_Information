package enums;

/**
 * Phản ứng hành vi của tài khoản khi tiếp nhận bài viết trong luồng lan truyền BFS.
 */
public enum ReactionType {
    SHARED(true, true),
    IGNORED(false, false),
    BOOSTED_BY_KOL(true, true),
    DEBUNKED_FAKE(false, false),
    VERIFIED_TRUE(false, false);

    private final boolean propagate;
    private final boolean countAsShare;

    ReactionType(boolean propagate, boolean countAsShare) {
        this.propagate = propagate;
        this.countAsShare = countAsShare;
    }

    /**
     * Xác định bài viết có tiếp tục đẩy xuống các follower lớp kế tiếp hay không.
     */
    public boolean shouldPropagate() {
        return propagate;
    }

    /**
     * Xác định phản ứng này có tính là một lượt chia sẻ bài viết hay không.
     */
    public boolean countsAsShare() {
        return countAsShare;
    }
}
