package com.demoworkflow.orchestrator.api;

import com.demoworkflow.orchestrator.domain.RequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(RequestException.class)
    public ResponseEntity<ApiError> request(RequestException exception) {
        return ResponseEntity.status(status(exception.kind()))
                .body(new ApiError(exception.kind().name(), exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> invalid(MethodArgumentNotValidException exception) {
        var message = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + " is required")
                .findFirst()
                .orElse("The request is invalid");
        return ResponseEntity.badRequest().body(new ApiError("INVALID_REQUEST", message));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> missing(MissingServletRequestParameterException exception) {
        return ResponseEntity.badRequest().body(new ApiError(
                "INVALID_REQUEST",
                exception.getParameterName() + " is required"
        ));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException exception) {
        return ResponseEntity.badRequest().body(new ApiError("INVALID_REQUEST", "The request body is not valid JSON."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unexpected(Exception exception) {
        log.error("Unhandled error", exception);
        return ResponseEntity.internalServerError().body(new ApiError("INTERNAL", "Internal engine error."));
    }

    private static int status(RequestException.Kind kind) {
        return switch (kind) {
            case UNKNOWN_FLOW, DRAFT_NOT_FOUND, UNKNOWN_STEP -> 404;
            case INVALID_REQUEST -> 400;
            case STEP_NOT_REACHED, STEP_NOT_CURRENT, DRAFT_CLOSED, DRAFT_NOT_PENDING -> 409;
        };
    }
}
