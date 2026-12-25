package exceptions;

/**
 * Lớp ngoại lệ cơ sở (Checked Exception) cho toàn bộ hệ thống TruthPulse,
 * chuẩn hóa mã lỗi (errorCode) và thông điệp hiển thị.
 */
public class TruthPulseException extends Exception {
    private final String errorCode;

    public TruthPulseException(String errorCode, String message) {
        super(message);
        this.errorCode = (errorCode == null || errorCode.isBlank()) ? "ERR_TRUTHPULSE" : errorCode;
    }

    public TruthPulseException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = (errorCode == null || errorCode.isBlank()) ? "ERR_TRUTHPULSE" : errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getFormattedMessage() {
        return "[" + errorCode + "] " + getMessage();
    }
}
