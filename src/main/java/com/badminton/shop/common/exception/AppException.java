package com.badminton.shop.common.exception;

/**
 * Exception nghiệp vụ dùng chung. Ném ở tầng service:
 *   throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy sản phẩm");
 */
public class AppException extends RuntimeException {

    private final ErrorCode errorCode;

    public AppException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    // Helper cho các trường hợp hay dùng
    public static AppException notFound(String message) {
        return new AppException(ErrorCode.NOT_FOUND, message);
    }

    public static AppException conflict(String message) {
        return new AppException(ErrorCode.CONFLICT, message);
    }

    public static AppException businessRule(String message) {
        return new AppException(ErrorCode.BUSINESS_RULE, message);
    }
}
