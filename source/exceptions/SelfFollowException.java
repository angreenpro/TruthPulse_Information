package exceptions;

/**
 * Ném ra khi một tài khoản cố tình theo dõi (follow) chính bản thân mình.
 */
public class SelfFollowException extends TruthPulseException {
    public static final String ERROR_CODE = "ERR_SELF_FOLLOW";

    public SelfFollowException(String message) {
        super(ERROR_CODE, message);
    }

    public SelfFollowException(String message, Throwable cause) {
        super(ERROR_CODE, message, cause);
    }
}
