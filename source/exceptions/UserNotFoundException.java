package exceptions;

/**
 * Ném ra khi tra cứu, kết nối follow hoặc đăng bài với tài khoản không tồn tại trong hệ thống.
 */
public class UserNotFoundException extends TruthPulseException {
    public static final String ERROR_CODE = "ERR_USER_NOT_FOUND";

    public UserNotFoundException(String message) {
        super(ERROR_CODE, message);
    }

    public UserNotFoundException(String message, Throwable cause) {
        super(ERROR_CODE, message, cause);
    }
}
