package interfaces;

/**
 * Giao diện thể hiện năng lực xuất dữ liệu ra định dạng CSV (quan hệ Can-Do).
 */
public interface CsvExportable {

    /**
     * Trả về dòng tiêu đề các cột CSV tương ứng với thực thể.
     */
    String getCsvHeader();

    /**
     * Chuyển đổi trạng thái hiện tại của đối tượng thành một dòng dữ liệu CSV.
     */
    String toCsvRow();

    /**
     * Chuẩn hóa giá trị chuỗi theo quy tắc CSV (RFC 4180).
     */
    static String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",")
                || value.contains("\"")
                || value.contains("\n")
                || value.contains("\r");
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
