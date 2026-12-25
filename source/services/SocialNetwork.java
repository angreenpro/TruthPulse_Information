package services;

import abstracts.User;
import enums.CommentStance;
import enums.PostStatus;
import enums.ReactionType;
import exceptions.DuplicateUserException;
import exceptions.SelfFollowException;
import exceptions.TruthPulseException;
import exceptions.UserNotFoundException;
import interfaces.FactVerifier;
import interfaces.FeedObserver;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.stream.Collectors;
import models.Post;
import models.engagement.Comment;
import models.engagement.Interaction;
import models.engagement.ReactionRecord;
import models.engagement.VerificationResult;

/**
 * Trung tâm quản lý đồ thị mạng xã hội, thuật toán lan truyền theo chiều rộng (BFS Queue),
 * phát sự kiện {@link FeedObserver}, tìm kiếm quá tải (Overloading) và thống kê bằng Stream API.
 */
public class SocialNetwork {
    private final Map<String, User> users;
    private final List<Post> posts;
    private final List<ReactionRecord> reactionHistory;
    private final List<FeedObserver> observers;
    private final VerificationService verificationService;

    public SocialNetwork() {
        this(new VerificationService());
    }

    public SocialNetwork(VerificationService verificationService) {
        this.users = new LinkedHashMap<>();
        this.posts = new ArrayList<>();
        this.reactionHistory = new ArrayList<>();
        this.observers = new ArrayList<>();
        this.verificationService = Objects.requireNonNull(
                verificationService, "VerificationService khong duoc null");
    }

    public void addUser(User user) throws DuplicateUserException {
        Objects.requireNonNull(user, "User khong duoc null");
        if (users.containsKey(user.getUsername())) {
            throw new DuplicateUserException("Tai khoan '" + user.getUsername() + "' da ton tai trong mang");
        }
        users.put(user.getUsername(), user);
    }

    public User getUser(String username) throws UserNotFoundException {
        if (username == null || username.isBlank() || !users.containsKey(username.trim())) {
            throw new UserNotFoundException("Khong tim thay tai khoan: " + username);
        }
        return users.get(username.trim());
    }

    /**
     * Thiết lập cung có hướng {@code authorUsername -> followerUsername} (follower theo dõi author).
     */
    public void addFollow(String authorUsername, String followerUsername)
            throws UserNotFoundException, SelfFollowException {
        User author = getUser(authorUsername);
        User follower = getUser(followerUsername);
        author.addFollower(follower);
    }

    public void addObserver(FeedObserver observer) {
        Objects.requireNonNull(observer, "FeedObserver khong duoc null");
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void removeObserver(FeedObserver observer) {
        observers.remove(observer);
    }

    public List<ReactionRecord> broadcastPost(Post post) throws TruthPulseException {
        Objects.requireNonNull(post, "Post khong duoc null");
        return broadcastPost(post.getAuthorUsername(), post);
    }

    /**
     * Phát tán bài viết theo hàng đợi BFS (Layer 1 -> Layer 2 -> ...),
     * đánh giá tín hiệu đám đông ngay sau mỗi phản ứng và thông báo cho các {@link FeedObserver}.
     */
    public List<ReactionRecord> broadcastPost(String authorUsername, Post post) throws TruthPulseException {
        Objects.requireNonNull(post, "Post khong duoc null");
        User author = getUser(authorUsername);
        posts.add(post);
        notifyPostPublished(post, author);

        // Chặn trước tác giả để tránh vòng lặp quay ngược lại khi có quan hệ follow chéo A <-> B
        Set<String> enqueuedUsers = new HashSet<>();
        enqueuedUsers.add(author.getUsername());

        Queue<User> queue = new ArrayDeque<>();
        enqueueFollowers(author, post.getPostId(), enqueuedUsers, queue);

        List<ReactionRecord> sessionRecords = new ArrayList<>();
        while (!queue.isEmpty()) {
            User currentUser = queue.poll();
            if (currentUser.hasSeen(post.getPostId())) {
                continue;
            }

            int prevInteractionCount = post.getInteractions().size();
            int prevCommentCount = post.getComments().size();
            PostStatus statusBeforeReact = post.getStatus();

            ReactionType reaction = currentUser.receiveAndReact(post);

            Interaction newInteraction = (post.getInteractions().size() > prevInteractionCount)
                    ? post.getInteractions().get(post.getInteractions().size() - 1)
                    : null;
            Comment newComment = (post.getComments().size() > prevCommentCount)
                    ? post.getComments().get(post.getComments().size() - 1)
                    : null;

            ReactionRecord record = new ReactionRecord(
                    LocalDateTime.now(),
                    currentUser.getUsername(),
                    currentUser.getRoleName(),
                    post.getPostId(),
                    reaction,
                    post.getEffectiveVirality());
            reactionHistory.add(record);
            sessionRecords.add(record);
            notifyUserReacted(record, newInteraction, newComment);

            if (currentUser instanceof FactVerifier verifier
                    && !statusBeforeReact.isFinalized()
                    && post.getStatus().isFinalized()) {
                notifyPostVerified(post, verifier);
            }

            PostStatus beforeCrowdEval = post.getStatus();
            VerificationResult crowdResult = verificationService.evaluateCrowdSignals(post);
            if (beforeCrowdEval == PostStatus.UNVERIFIED && post.getStatus() == PostStatus.DISPUTED) {
                notifyPostDisputed(post, crowdResult);
            }

            if (reaction.shouldPropagate()) {
                post.incrementShareCount();
                enqueueFollowers(currentUser, post.getPostId(), enqueuedUsers, queue);
            }
        }
        return Collections.unmodifiableList(sessionRecords);
    }

    private void enqueueFollowers(
            User source,
            String postId,
            Set<String> enqueuedUsers,
            Queue<User> queue
    ) {
        for (User follower : source.getFollowers()) {
            if (!follower.hasSeen(postId) && enqueuedUsers.add(follower.getUsername())) {
                queue.offer(follower);
            }
        }
    }

    /**
     * Xóa lịch sử bài viết/tương tác và đặt lại trạng thái từng tài khoản cho kịch bản mới.
     */
    public void resetSimulationHistory() {
        posts.clear();
        reactionHistory.clear();
        users.values().forEach(User::resetSimulationState);
    }

    /**
     * Tìm kiếm bài viết theo trạng thái kiểm chứng (Method Overloading).
     */
    public List<Post> findPosts(PostStatus status) {
        Objects.requireNonNull(status, "PostStatus khong duoc null");
        return posts.stream()
                .filter(post -> post.getStatus() == status)
                .toList();
    }

    /**
     * Tìm kiếm bài viết theo ngưỡng độ nóng hiệu dụng và tính chất thật/giả (Method Overloading).
     */
    public List<Post> findPosts(int minEffectiveVirality, boolean isActuallyFake) {
        return posts.stream()
                .filter(post -> post.getEffectiveVirality() >= minEffectiveVirality
                        && post.isActuallyFake() == isActuallyFake)
                .toList();
    }

    /**
     * Thống kê Top tài khoản chia sẻ tin giả nhiều nhất bằng Java Stream API.
     */
    public List<User> getTopGullibleUsers(int limit) {
        if (limit <= 0) {
            return Collections.emptyList();
        }
        return users.values().stream()
                .filter(user -> user.getSharedFakeNewsCount() > 0)
                .sorted(Comparator.comparingInt(User::getSharedFakeNewsCount).reversed()
                        .thenComparing(User::getUsername))
                .limit(limit)
                .toList();
    }

    /**
     * Tính tỷ lệ phần trăm tài khoản miễn dịch (chưa từng chia sẻ tin giả) trên toàn mạng.
     */
    public double calculateNetworkImmunityRate() {
        if (users.isEmpty()) {
            return 100.0;
        }
        long immuneCount = users.values().stream()
                .filter(user -> user.getSharedFakeNewsCount() == 0)
                .count();
        return (immuneCount * 100.0) / users.size();
    }

    /**
     * Thống kê số lượng bình luận theo từng lập trường {@link CommentStance} của một bài viết.
     */
    public Map<CommentStance, Long> getCommentStanceStats(Post post) {
        Objects.requireNonNull(post, "Post khong duoc null");
        EnumMap<CommentStance, Long> stats = post.getComments().stream()
                .collect(Collectors.groupingBy(
                        Comment::stance,
                        () -> new EnumMap<>(CommentStance.class),
                        Collectors.counting()));
        return Collections.unmodifiableMap(stats);
    }

    public VerificationService getVerificationService() {
        return verificationService;
    }

    public Collection<User> getUsers() {
        return Collections.unmodifiableCollection(users.values());
    }

    public Map<String, User> getUsersMap() {
        return Collections.unmodifiableMap(users);
    }

    public List<Post> getPosts() {
        return Collections.unmodifiableList(posts);
    }

    public List<ReactionRecord> getReactionHistory() {
        return Collections.unmodifiableList(reactionHistory);
    }

    private void notifyPostPublished(Post post, User author) {
        for (FeedObserver observer : observers) {
            observer.onPostPublished(post, author);
        }
    }

    private void notifyUserReacted(ReactionRecord record, Interaction interaction, Comment comment) {
        for (FeedObserver observer : observers) {
            observer.onUserReacted(record, interaction, comment);
        }
    }

    private void notifyPostDisputed(Post post, VerificationResult result) {
        for (FeedObserver observer : observers) {
            observer.onPostDisputed(post, result);
        }
    }

    private void notifyPostVerified(Post post, FactVerifier verifier) {
        for (FeedObserver observer : observers) {
            observer.onPostVerified(post, verifier);
        }
    }
}
