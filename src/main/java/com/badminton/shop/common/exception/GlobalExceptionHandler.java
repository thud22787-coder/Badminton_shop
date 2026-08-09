package com.badminton.shop.common.exception;

import com.badminton.shop.common.dto.ApiResponse;
import com.badminton.shop.common.dto.ErrorBody;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

/**
 * Bọc mọi lỗi thành envelope thống nhất (docs/API.md).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ApiResponse<Object>> handleApp(AppException ex) {
        return build(ex.getErrorCode(), ex.getMessage(), null);
    }

    /** Lỗi validate @Valid trên DTO -> 400 với chi tiết từng field. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Object>> handleValidation(MethodArgumentNotValidException ex) {
        List<ErrorBody.FieldError> details = ex.getBindingResult().getFieldErrors().stream()
                .map(this::toFieldError)
                .toList();
        return build(ErrorCode.VALIDATION_ERROR, "Dữ liệu không hợp lệ", details);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Object>> handleAuth(AuthenticationException ex) {
        return build(ErrorCode.UNAUTHENTICATED, "Chưa xác thực hoặc token không hợp lệ", null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Object>> handleDenied(AccessDeniedException ex) {
        return build(ErrorCode.FORBIDDEN, "Không đủ quyền truy cập", null);
    }

    /**
     * Vi phạm ràng buộc DB lọt qua tầng service (VD: 2 request cùng tạo 1 slug/SKU trong tích
     * tắc — service check trước nhưng vẫn có khe hở race). Trả 409 thay vì 500.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Object>> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Vi phạm ràng buộc dữ liệu", ex);
        return build(ErrorCode.CONFLICT, "Dữ liệu bị trùng hoặc vi phạm ràng buộc", null);
    }

    /** Body JSON sai cú pháp / sai kiểu -> 400, không phải 500. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Object>> handleUnreadable(HttpMessageNotReadableException ex) {
        return build(ErrorCode.VALIDATION_ERROR, "Body request không đọc được hoặc sai định dạng JSON", null);
    }

    /** Query/path param sai kiểu (VD: ?page=abc, /{id} không phải số) -> 400. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return build(ErrorCode.VALIDATION_ERROR,
                "Giá trị không hợp lệ cho tham số \"" + ex.getName() + "\"", null);
    }

    /** URL không tồn tại -> 404 đúng envelope, thay vì rơi xuống handler Exception và thành 500. */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handleNoResource(NoResourceFoundException ex) {
        return build(ErrorCode.NOT_FOUND, "Không tìm thấy đường dẫn: " + ex.getResourcePath(), null);
    }

    /** Lưới an toàn cuối cùng — không lộ stacktrace ra client, nhưng PHẢI log để debug được. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Object>> handleOther(Exception ex) {
        log.error("Lỗi hệ thống chưa được xử lý riêng", ex);
        return build(ErrorCode.INTERNAL_ERROR, "Đã xảy ra lỗi hệ thống", null);
    }

    private ErrorBody.FieldError toFieldError(FieldError fe) {
        return new ErrorBody.FieldError(fe.getField(), fe.getDefaultMessage());
    }

    private ResponseEntity<ApiResponse<Object>> build(ErrorCode code, String message,
                                                      List<ErrorBody.FieldError> details) {
        ErrorBody body = ErrorBody.of(code.name(), message, details);
        return ResponseEntity.status(code.status()).body(ApiResponse.error(body));
    }
}
