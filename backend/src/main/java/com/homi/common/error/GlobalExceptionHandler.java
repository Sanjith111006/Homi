package com.homi.common.error;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Converts every exception into the Problem Details format of API.md §5.2. Stack traces, SQL and
 * class names never reach the client (NFR-SEC-07); unexpected errors are logged with the request ID.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final ProblemResponses problems;

    public GlobalExceptionHandler(ProblemResponses problems) {
        this.problems = problems;
    }

    @ExceptionHandler(HomiException.class)
    ResponseEntity<ProblemDetail> handleHomi(HomiException exception, HttpServletRequest request) {
        return problems.entity(exception, request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ProblemDetail> handleInvalidBody(MethodArgumentNotValidException exception,
                                                    HttpServletRequest request) {
        List<FieldError> fieldErrors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldError(error.getField(), ValidationCodes.fromConstraint(error),
                        error.getDefaultMessage()))
                .toList();
        return problems.entity(ErrorCode.VALIDATION_FAILED, fieldErrors, request);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ResponseEntity<ProblemDetail> handleInvalidParameters(HandlerMethodValidationException exception,
                                                          HttpServletRequest request) {
        List<FieldError> fieldErrors = exception.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> new FieldError(result.getMethodParameter().getParameterName(),
                                ValidationCodes.fromCodes(error.getCodes()), error.getDefaultMessage())))
                .toList();
        return problems.entity(ErrorCode.VALIDATION_FAILED, fieldErrors, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ProblemDetail> handleUnreadableBody(HttpMessageNotReadableException exception,
                                                       HttpServletRequest request) {
        Throwable cause = exception.getCause();
        List<FieldError> fieldErrors = List.of();
        if (cause instanceof UnrecognizedPropertyException unknown) {
            fieldErrors = List.of(new FieldError(path(unknown), "UNKNOWN_FIELD", "This field is not allowed."));
        } else if (cause instanceof InvalidFormatException invalid) {
            String code = invalid.getTargetType() != null && invalid.getTargetType().isEnum()
                    ? "INVALID_VALUE" : "INVALID_FORMAT";
            fieldErrors = List.of(new FieldError(path(invalid), code, "This value is not valid."));
        } else if (cause instanceof JsonMappingException mapping && !mapping.getPath().isEmpty()) {
            fieldErrors = List.of(new FieldError(path(mapping), "INVALID_FORMAT", "This value is not valid."));
        }
        return problems.entity(ErrorCode.VALIDATION_FAILED, fieldErrors, request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ResponseEntity<ProblemDetail> handleMissingParameter(MissingServletRequestParameterException exception,
                                                         HttpServletRequest request) {
        return problems.entity(ErrorCode.VALIDATION_FAILED,
                List.of(new FieldError(exception.getParameterName(), "REQUIRED", "This value is required.")),
                request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ProblemDetail> handleTypeMismatch(MethodArgumentTypeMismatchException exception,
                                                     HttpServletRequest request) {
        return problems.entity(ErrorCode.VALIDATION_FAILED,
                List.of(new FieldError(exception.getName(), "INVALID_FORMAT", "This value is not valid.")),
                request);
    }

    @ExceptionHandler({MissingRequestHeaderException.class, HttpMediaTypeNotSupportedException.class})
    ResponseEntity<ProblemDetail> handleBadRequest(Exception exception, HttpServletRequest request) {
        return problems.entity(ErrorCode.VALIDATION_FAILED, List.of(), request);
    }

    @ExceptionHandler({NoResourceFoundException.class, HttpRequestMethodNotSupportedException.class})
    ResponseEntity<ProblemDetail> handleUnknownEndpoint(Exception exception, HttpServletRequest request) {
        return problems.entity(ErrorCode.NOT_FOUND, List.of(), request);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ProblemDetail> handleTooLarge(MaxUploadSizeExceededException exception,
                                                 HttpServletRequest request) {
        return problems.entity(ErrorCode.FILE_TOO_LARGE, List.of(), request);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ResponseEntity<ProblemDetail> handleConcurrentUpdate(ObjectOptimisticLockingFailureException exception,
                                                         HttpServletRequest request) {
        return problems.entity(ErrorCode.STALE_VERSION, List.of(), request);
    }

    @ExceptionHandler({DataAccessResourceFailureException.class, CannotCreateTransactionException.class})
    ResponseEntity<ProblemDetail> handleDatabaseDown(Exception exception, HttpServletRequest request) {
        log.error("Database unavailable", exception);
        return problems.entity(ErrorCode.SERVICE_UNAVAILABLE, List.of(), request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> handleUnexpected(Exception exception, HttpServletRequest request) {
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), exception);
        return problems.entity(ErrorCode.INTERNAL_ERROR, List.of(), request);
    }

    private static String path(JsonMappingException exception) {
        return exception.getPath().stream()
                .map(reference -> reference.getFieldName() != null
                        ? reference.getFieldName() : "[" + reference.getIndex() + "]")
                .collect(Collectors.joining(".")).replace(".[", "[");
    }
}
