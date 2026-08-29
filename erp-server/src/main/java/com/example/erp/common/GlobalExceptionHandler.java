package com.example.erp.common;

import com.example.erp.audit.AuditContext;
import com.example.erp.common.validation.ActiveStatus;
import com.example.erp.common.json.NonNegativeIntegerDeserializer;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLException;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Set<Integer> CONFLICT_ERROR_CODES = Set.of(1062, 1451, 1452);
    private static final Set<String> CONFLICT_SQL_STATES = Set.of("23503", "23505");

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleValidation(MethodArgumentNotValidException exception) {
        AuditContext.setFailure("validation", 400);
        String message = exception.getBindingResult().getFieldErrors().stream().map(error -> error.getField() + "：" + error.getDefaultMessage()).collect(Collectors.joining("；"));
        return Result.error(400, message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleNotReadable(HttpMessageNotReadableException exception) {
        AuditContext.setFailure("malformed_request", 400);
        InvalidFormatException invalidFormat = findCause(exception, InvalidFormatException.class);
        if (invalidFormat != null && invalidFormat.getTargetType() == ActiveStatus.class) {
            return Result.error(400, "状态值无效，允许值：ACTIVE, DISABLED");
        }
        if (invalidFormat != null && invalidFormat.getOriginalMessage().contains(NonNegativeIntegerDeserializer.MESSAGE)) {
            return Result.error(400, NonNegativeIntegerDeserializer.MESSAGE);
        }
        return Result.error(400, "请求体格式错误");
    }

    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleConstraint(ConstraintViolationException exception) {
        AuditContext.setFailure("constraint_violation", 400);
        return Result.error(400, exception.getMessage());
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> handleBusiness(BusinessException exception) {
        AuditContext.setFailure("business", exception.status());
        return ResponseEntity.status(exception.status()).body(Result.error(exception.status(), exception.getMessage()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Result<Void>> handleDataIntegrityViolation(DataIntegrityViolationException exception) {
        SQLException sqlException = findSqlException(exception);
        String sqlState = sqlException == null ? null : sqlException.getSQLState();
        int errorCode = sqlException == null ? 0 : sqlException.getErrorCode();
        if (CONFLICT_ERROR_CODES.contains(errorCode) || sqlState != null && CONFLICT_SQL_STATES.contains(sqlState)) {
            AuditContext.setFailure("data_integrity", 409);
            log.warn("Database uniqueness or reference conflict (sqlState={}, errorCode={})", sqlState, errorCode);
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Result.error(HttpStatus.CONFLICT.value(), "数据冲突，请检查唯一字段或关联数据"));
        }
        AuditContext.setFailure("data_integrity", 500);
        log.error("Unexpected database integrity failure (sqlState={}, errorCode={})", sqlState, errorCode);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(Result.error(HttpStatus.INTERNAL_SERVER_ERROR.value(), "服务器内部错误"));
    }

    private SQLException findSqlException(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof SQLException sqlException) return sqlException;
            current = current.getCause();
        }
        return null;
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Result<Void> handleForbidden(AccessDeniedException exception) {
        AuditContext.setFailure("access_denied", 403);
        return Result.error(403, "无权执行当前操作");
    }

    @ExceptionHandler(AuthenticationException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Result<Void> handleAuthentication(AuthenticationException exception) {
        AuditContext.setFailure("authentication", 401);
        return Result.error(401, "用户名或密码错误");
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Void> handleException(Exception exception) {
        AuditContext.setFailure("server_error", 500);
        log.error("Unhandled server error", exception);
        return Result.error(500, "服务器内部错误");
    }

    private <T extends Throwable> T findCause(Throwable exception, Class<T> type) {
        Throwable current = exception;
        while (current != null) {
            if (type.isInstance(current)) return type.cast(current);
            current = current.getCause();
        }
        return null;
    }
}
