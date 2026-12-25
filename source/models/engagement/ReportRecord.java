package models.engagement;

import enums.ReportReason;
import interfaces.CsvExportable;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Bản ghi bất biến lưu thông tin báo cáo vi phạm của người dùng đối với bài viết.
 */
public record ReportRecord(
        LocalDateTime timestamp,
        String reporterUsername,
        String targetId,
        ReportReason reason
) implements CsvExportable {

    public ReportRecord {
        Objects.requireNonNull(timestamp, "Timestamp khong duoc null");
        if (reporterUsername == null || reporterUsername.isBlank()) {
            throw new IllegalArgumentException("ReporterUsername khong duoc rong");
        }
        if (targetId == null || targetId.isBlank()) {
            throw new IllegalArgumentException("TargetId khong duoc rong");
        }
        Objects.requireNonNull(reason, "ReportReason khong duoc null");
    }

    @Override
    public String getCsvHeader() {
        return "timestamp,reporterUsername,targetId,reason";
    }

    @Override
    public String toCsvRow() {
        return String.join(",",
                CsvExportable.escapeCsv(timestamp.toString()),
                CsvExportable.escapeCsv(reporterUsername),
                CsvExportable.escapeCsv(targetId),
                reason.name());
    }
}
