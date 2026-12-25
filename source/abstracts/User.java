package abstracts;

import enums.ReactionType;
import exceptions.InvalidUserDataException;
import exceptions.SelfFollowException;
import exceptions.TruthPulseException;
import interfaces.CsvExportable;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import models.Post;

/**
 * Lớp cha trừu tượng đại diện cho một tác tử tài khoản trên mạng xã hội TruthPulse.
 * Định nghĩa khung xử lý Template Method {@link #receiveAndReact(Post)} và đồ thị người theo dõi.
 */
public abstract class User implements CsvExportable {
    protected final String username;
    private final Set<User> followers;
    protected final Set<String> seenPostIds;
    private int sharedFakeNewsCount;

    protected User(String username) throws InvalidUserDataException {
        if (username == null || username.isBlank()) {
            throw new InvalidUserDataException("Username khong duoc de trong");
        }
        this.username = username.trim();
        // LinkedHashSet vừa chống follower trùng lặp vừa giữ nguyên thứ tự duyệt BFS giữa các lớp
        this.followers = new LinkedHashSet<>();
        this.seenPostIds = new HashSet<>();
        this.sharedFakeNewsCount = 0;
    }

    /**
     * Template Method điều phối quy trình tiếp nhận bài viết, đánh dấu đã xem,
     * gọi hành vi đa hình của lớp con và tự động thống kê lượt chia sẻ tin giả.
     */
    public final ReactionType receiveAndReact(Post post) throws TruthPulseException {
        Objects.requireNonNull(post, "Post khong duoc null");
        seenPostIds.add(post.getPostId());

        ReactionType reaction = evaluatePost(post);
        if (reaction == null) {
            throw new IllegalStateException("evaluatePost khong duoc tra ve null cho user: " + username);
        }

        if (reaction.countsAsShare() && post.isActuallyFake()) {
            sharedFakeNewsCount++;
        }
        return reaction;
    }

    /**
     * Hành vi đánh giá và phản ứng với bài viết do từng lớp con cài đặt đa hình.
     */
    protected abstract ReactionType evaluatePost(Post post) throws TruthPulseException;

    /**
     * Sinh mã bình luận duy nhất cho mỗi lượt phản hồi trên bài viết.
     */
    protected String nextCommentId(Post post) {
        Objects.requireNonNull(post, "Post khong duoc null");
        return "CMT_" + post.getPostId() + "_" + username + "_" + (post.getComments().size() + 1);
    }

    /**
     * Trả về tên vai trò hiển thị của tài khoản (dùng cho log và báo cáo CSV).
     */
    public abstract String getRoleName();

    /**
     * Trọng số uy tín của tài khoản khi đóng góp bình luận kiểm chứng cộng đồng.
     */
    public abstract double getCredibilityWeight();

    /**
     * Thêm một người theo dõi (follower -> this). Ngăn tự theo dõi chính mình.
     */
    public void addFollower(User follower) throws SelfFollowException {
        Objects.requireNonNull(follower, "Follower khong duoc null");
        if (this.username.equals(follower.username)) {
            throw new SelfFollowException("Tai khoan '" + username + "' khong the tu theo doi chinh minh");
        }
        this.followers.add(follower);
    }

    public Set<User> getFollowers() {
        return Collections.unmodifiableSet(followers);
    }

    public boolean hasSeen(String postId) {
        return postId != null && seenPostIds.contains(postId);
    }

    /**
     * Đặt lại trạng thái ghi nhớ bài viết và bộ đếm cho phiên mô phỏng mới.
     */
    public void resetSimulationState() {
        seenPostIds.clear();
        sharedFakeNewsCount = 0;
    }

    public String getUsername() {
        return username;
    }

    public int getSharedFakeNewsCount() {
        return sharedFakeNewsCount;
    }

    public int getFollowerCount() {
        return followers.size();
    }

    @Override
    public String getCsvHeader() {
        return "username,role,credibilityWeight,followerCount,sharedFakeNewsCount";
    }

    @Override
    public String toCsvRow() {
        return String.join(",",
                CsvExportable.escapeCsv(username),
                CsvExportable.escapeCsv(getRoleName()),
                String.valueOf(getCredibilityWeight()),
                String.valueOf(followers.size()),
                String.valueOf(sharedFakeNewsCount));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof User other)) {
            return false;
        }
        return username.equals(other.username);
    }

    @Override
    public int hashCode() {
        return Objects.hash(username);
    }

    @Override
    public String toString() {
        return getRoleName() + "[" + username + ", followers=" + followers.size()
                + ", sharedFake=" + sharedFakeNewsCount + "]";
    }
}
