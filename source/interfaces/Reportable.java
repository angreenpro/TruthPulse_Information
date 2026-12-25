package interfaces;

import java.util.List;
import models.engagement.ReportRecord;

/**
 * Giao diện cho các thực thể có thể bị người dùng báo cáo vi phạm.
 */
public interface Reportable {

    void addReport(ReportRecord report);

    List<ReportRecord> getReports();

    int getReportCount();
}
