package models.engagement;

import enums.InteractionType;
import interfaces.CsvExportable;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Bản ghi bất biến lưu một lượt tương tác cảm xúc của người dùng lên bài viết.
 */
public record Interaction(
        String username,
        InteractionType type,
        LocalDateTime timestamp
) implements CsvExportable {

    public Interaction {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username khong duoc rong");
        }
        Objects.requireNonNull(type, "InteractionType khong duoc null");
        Objects.requireNonNull(timestamp, "Timestamp khong duoc null");
    }

    @Override
    public String getCsvHeader() {
        return "timestamp,username,interactionType,viralityDelta,suspicionDelta";
    }

    @Override
    public String toCsvRow() {
        return String.join(",",
                CsvExportable.escapeCsv(timestamp.toString()),
                CsvExportable.escapeCsv(username),
                type.name(),
                String.valueOf(type.getViralityDelta()),
                String.valueOf(type.getSuspicionDelta()));
    }
}
