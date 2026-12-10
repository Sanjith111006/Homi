package com.homi.common.error;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.homi.common.web.RequestIds;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

/**
 * Builds the RFC 9457 Problem Details body of API.md §5.2, used by the global exception handler
 * and by security filters that answer before a controller runs.
 */
@Component
public class ProblemResponses {

    private final ObjectMapper objectMapper;

    public ProblemResponses(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public ResponseEntity<ProblemDetail> entity(HomiException exception, HttpServletRequest request) {
        return entity(exception.code(), exception.detail(), exception.fieldErrors(),
                exception.retryAfterSeconds(), exception.current(), request);
    }

    public ResponseEntity<ProblemDetail> entity(ErrorCode code, List<FieldError> fieldErrors, HttpServletRequest request) {
        return entity(code, code.defaultDetail(), fieldErrors, null, null, request);
    }

    /** Writes a problem directly to the servlet response, for filters outside Spring MVC. */
    public void write(ErrorCode code, Long retryAfterSeconds, HttpServletRequest request,
                      HttpServletResponse response) throws IOException {
        ProblemDetail body = body(code, code.defaultDetail(), List.of(), retryAfterSeconds, null, request);
        response.setStatus(code.status().value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        if (retryAfterSeconds != null) {
            response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds));
        }
        objectMapper.writeValue(response.getOutputStream(), body);
    }

    private ResponseEntity<ProblemDetail> entity(ErrorCode code, String detail, List<FieldError> fieldErrors,
                                                 Long retryAfterSeconds, Object current,
                                                 HttpServletRequest request) {
        ProblemDetail body = body(code, detail, fieldErrors, retryAfterSeconds, current, request);
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(code.status())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON);
        if (retryAfterSeconds != null) {
            builder.header(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds));
        }
        return builder.body(body);
    }

    private ProblemDetail body(ErrorCode code, String detail, List<FieldError> fieldErrors,
                               Long retryAfterSeconds, Object current, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(code.status(), detail);
        problem.setType(URI.create(code.typeUri()));
        problem.setTitle(code.status().getReasonPhrase());
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("code", code.name());
        problem.setProperty("requestId", RequestIds.current());
        if (!fieldErrors.isEmpty()) {
            problem.setProperty("fieldErrors", fieldErrors);
        }
        if (retryAfterSeconds != null) {
            problem.setProperty("retryAfterSeconds", retryAfterSeconds);
        }
        if (current != null) {
            problem.setProperty("current", current);
        }
        return problem;
    }
}
