package enums;

/**
 * Loại cảm xúc tương tác trên bài viết, gắn kèm mức độ đóng góp vào độ lan tỏa
 * và điểm nghi vấn tin giả.
 */
public enum InteractionType {
    LIKE(1, -1),
    LOVE(2, -2),
    WOW(3, 1),
    SAD(2, 0),
    HAHA(1, 2),
    ANGRY(3, 4);

    private final int viralityDelta;
    private final int suspicionDelta;

    InteractionType(int viralityDelta, int suspicionDelta) {
        this.viralityDelta = viralityDelta;
        this.suspicionDelta = suspicionDelta;
    }

    public int getViralityDelta() {
        return viralityDelta;
    }

    public int getSuspicionDelta() {
        return suspicionDelta;
    }
}
