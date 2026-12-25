package exceptions;

/**
 * Ném ra khi dữ liệu khởi tạo tài khoản User không hợp lệ
 * (username rỗng, sai định dạng, hoặc alertness ngoài khoảng [0, 100]).
 */
public class InvalidUserDataException extends TruthPulseException {
    public static final String ERROR_CODE = "ERR_INVALID_USER_DATA";

    public InvalidUserDataException(String message) {
        super(ERROR_CODE, message);
    }

    public InvalidUserDataException(String message, Throwable cause) {
        super(ERROR_CODE, message, cause);
    }
}
