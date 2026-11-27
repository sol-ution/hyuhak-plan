package com.hmm.landing.exception;

import com.hmm.landing.dto.ApiError;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> onValidation(MethodArgumentNotValidException e) {
        List<String> details = e.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .toList();
        return ResponseEntity.badRequest()
                .body(new ApiError("VALIDATION_FAILED", "입력값을 확인해주세요.", details));
    }

    @ExceptionHandler(ConsentRequiredException.class)
    public ResponseEntity<ApiError> onConsent(ConsentRequiredException e) {
        return ResponseEntity.badRequest().body(ApiError.of("CONSENT_REQUIRED", e.getMessage()));
    }

    @ExceptionHandler(TooManySubmitsException.class)
    public ResponseEntity<ApiError> onRateLimit(TooManySubmitsException e) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(ApiError.of("TOO_MANY_SUBMITS", e.getMessage()));
    }

    @ExceptionHandler(SheetsWriteException.class)
    public ResponseEntity<ApiError> onSheets(SheetsWriteException e) {
        log.error("시트 쓰기 실패", e);
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(ApiError.of("STORAGE_UNAVAILABLE", "잠시 후 다시 시도해주세요."));
    }

    /**
     * 없는 경로. 아래 catch-all 보다 먼저 잡아야 404 가 500 으로 둔갑하지 않는다.
     * 이 서버는 화면이 없어서 루트("/") 도 여기로 온다.
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> onNotFound(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiError.of("NOT_FOUND", "해당 경로가 없습니다."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> onOther(Exception e) {
        log.error("처리되지 않은 예외", e);
        return ResponseEntity.internalServerError()
                .body(ApiError.of("INTERNAL_ERROR", "오류가 발생했습니다."));
    }
}