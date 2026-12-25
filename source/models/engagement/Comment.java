package models.engagement;

import enums.CommentStance;
import interfaces.CsvExportable;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Bản ghi bất biến lưu bình luận của người dùng kèm lập trường và trọng số uy tín.
 */
public record Comment(
        String commentId,
        String authorUsername,
        String authorRole,
        String content,
        CommentStance stance,
        double credibilityWeight,
        LocalDateTime timestamp
) implements CsvExportable {

    public Comment {
        if (commentId == null || commentId.isBlank()) {
            throw new IllegalArgumentException("CommentId khong duoc rong");
        }
        if (authorUsername == null || authorUsername.isBlank()) {
            throw new IllegalArgumentException("AuthorUsername khong duoc rong");
        }
        if (authorRole == null || authorRole.isBlank()) {
            throw new IllegalArgumentException("AuthorRole khong duoc rong");
        }
        Objects.requireNonNull(content, "Noi dung comment khong duoc null");
        Objects.requireNonNull(stance, "CommentStance khong duoc null");
        if (credibilityWeight < 0.0) {
            throw new IllegalArgumentException("CredibilityWeight khong duoc am");
        }
        Objects.requireNonNull(timestamp, "Timestamp khong duoc null");
    }

    @Override
    public String getCsvHeader() {
        return "commentId,timestamp,authorUsername,authorRole,stance,credibilityWeight,content";
    }

    @Override
    public String toCsvRow() {
        return String.join(",",
                CsvExportable.escapeCsv(commentId),
                CsvExportable.escapeCsv(timestamp.toString()),
                CsvExportable.escapeCsv(authorUsername),
                CsvExportable.escapeCsv(authorRole),
                stance.name(),
                String.valueOf(credibilityWeight),
                CsvExportable.escapeCsv(content));
    }
}
