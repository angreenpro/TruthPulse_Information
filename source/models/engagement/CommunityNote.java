package models.engagement;

import interfaces.CsvExportable;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Bản ghi bất biến lưu ghi chú bổ sung ngữ cảnh từ cộng đồng (Community Note).
 */
public record CommunityNote(
        String noteId,
        String authorUsername,
        String explanation,
        int helpfulVotes,
        LocalDateTime timestamp
) implements CsvExportable {

    public static final int HELPFUL_VOTE_THRESHOLD = 3;

    public CommunityNote {
        if (noteId == null || noteId.isBlank()) {
            throw new IllegalArgumentException("NoteId khong duoc rong");
        }
        if (authorUsername == null || authorUsername.isBlank()) {
            throw new IllegalArgumentException("AuthorUsername khong duoc rong");
        }
        if (explanation == null || explanation.isBlank()) {
            throw new IllegalArgumentException("Explanation khong duoc rong");
        }
        if (helpfulVotes < 0) {
            throw new IllegalArgumentException("HelpfulVotes khong duoc am");
        }
        Objects.requireNonNull(timestamp, "Timestamp khong duoc null");
    }

    /**
     * Xác định ghi chú cộng đồng đã đạt đủ độ tin cậy để tác động vào kiểm chứng hay chưa.
     */
    public boolean isHelpful() {
        return helpfulVotes >= HELPFUL_VOTE_THRESHOLD;
    }

    @Override
    public String getCsvHeader() {
        return "noteId,timestamp,authorUsername,helpfulVotes,explanation";
    }

    @Override
    public String toCsvRow() {
        return String.join(",",
                CsvExportable.escapeCsv(noteId),
                CsvExportable.escapeCsv(timestamp.toString()),
                CsvExportable.escapeCsv(authorUsername),
                String.valueOf(helpfulVotes),
                CsvExportable.escapeCsv(explanation));
    }
}
