package enums;

/**
 * Trạng thái kiểm chứng của một bài viết, mang sẵn hệ số điều chỉnh độ nóng
 * và cờ xác định trạng thái đã được chuyên gia chốt cuối hay chưa.
 */
public enum PostStatus {
    UNVERIFIED(1.0, false),
    DISPUTED(0.75, false),
    FAKE_WARNING(0.50, true),
    VERIFIED_TRUE(1.0, true);

    private final double viralityMultiplier;
    private final boolean finalized;

    PostStatus(double viralityMultiplier, boolean finalized) {
        this.viralityMultiplier = viralityMultiplier;
        this.finalized = finalized;
    }

    /**
     * Hệ số nhân áp dụng cho độ giật gân gốc của bài viết.
     */
    public double getViralityMultiplier() {
        return viralityMultiplier;
    }

    /**
     * Cho biết trạng thái này đã được chuyên gia chốt cuối hay chưa
     * (dùng để ngăn tín hiệu đám đông ghi đè ngược trạng thái).
     */
    public boolean isFinalized() {
        return finalized;
    }
}
