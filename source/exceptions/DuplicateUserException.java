package exceptions;

/**
 * Ném ra khi thêm một tài khoản có username đã tồn tại vào {@code SocialNetwork}.
 */
public class DuplicateUserException extends TruthPulseException {
    public static final String ERROR_CODE = "ERR_DUPLICATE_USER";

    public DuplicateUserException(String message) {
        super(ERROR_CODE, message);
    }

    public DuplicateUserException(String message, Throwable cause) {
        super(ERROR_CODE, message, cause);
    }
}
