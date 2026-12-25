package exceptions;

/**
 * Ném ra khi đối tượng không phải FactVerifier hợp lệ cố tình gắn nhãn kiểm chứng cho bài viết.
 */
public class UnauthorizedFactCheckException extends TruthPulseException {
    public static final String ERROR_CODE = "ERR_UNAUTHORIZED_FACT_CHECK";

    public UnauthorizedFactCheckException(String message) {
        super(ERROR_CODE, message);
    }

    public UnauthorizedFactCheckException(String message, Throwable cause) {
        super(ERROR_CODE, message, cause);
    }
}
