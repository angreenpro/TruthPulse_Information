package exceptions;

/**
 * Ném ra khi chỉ số viralityScore của bài viết nằm ngoài khoảng hợp lệ [1, 100]
 * hoặc giá trị bonus khuếch đại không hợp lệ (<= 0).
 */
public class InvalidPostScoreException extends TruthPulseException {
    public static final String ERROR_CODE = "ERR_INVALID_POST_SCORE";

    public InvalidPostScoreException(String message) {
        super(ERROR_CODE, message);
    }

    public InvalidPostScoreException(String message, Throwable cause) {
        super(ERROR_CODE, message, cause);
    }
}
