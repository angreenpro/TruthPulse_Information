package models.engagement;

import enums.ReactionType;
import interfaces.CsvExportable;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Bản ghi bất biến lưu vết một lượt tiếp nhận và phản ứng của tài khoản với bài viết trong BFS.
 */
public record ReactionRecord(
        LocalDateTime timestamp,
        String username,
        String userRole,
        String postId,
        ReactionType action,
        int postViralityAtThatTime
) implements CsvExportable {

    public ReactionRecord {
        Objects.requireNonNull(timestamp, "Timestamp khong duoc null");
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username khong duoc rong");
        }
        if (userRole == null || userRole.isBlank()) {
            throw new IllegalArgumentException("UserRole khong duoc rong");
        }
        if (postId == null || postId.isBlank()) {
            throw new IllegalArgumentException("PostId khong duoc rong");
        }
        Objects.requireNonNull(action, "ReactionType khong duoc null");
        if (postViralityAtThatTime < 0) {
            throw new IllegalArgumentException("PostViralityAtThatTime khong duoc am");
        }
    }

    @Override
    public String getCsvHeader() {
        return "timestamp,username,userRole,postId,action,postViralityAtThatTime";
    }

    @Override
    public String toCsvRow() {
        return String.join(",",
                CsvExportable.escapeCsv(timestamp.toString()),
                CsvExportable.escapeCsv(username),
                CsvExportable.escapeCsv(userRole),
                CsvExportable.escapeCsv(postId),
                action.name(),
                String.valueOf(postViralityAtThatTime));
    }
}
