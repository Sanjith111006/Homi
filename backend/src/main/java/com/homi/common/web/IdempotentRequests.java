package com.homi.common.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.homi.common.error.ConflictException;
import com.homi.common.error.ErrorCode;
import com.homi.common.error.HomiException;
import com.homi.common.error.ValidationException;
import com.homi.common.security.HouseholdContext;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.servlet.HandlerMapping;

/**
 * {@code Idempotency-Key} handling for endpoints marked <b>IK</b> (API.md §2.5, ARCHITECTURE.md
 * §10.3): Cook this, cancel meal, cooked confirmation, Done shopping and Undo. A controller wraps
 * its single service call:
 *
 * <pre>{@code
 * @PostMapping("/recipes/{id}/cook")
 * ResponseEntity<?> cook(HouseholdContext context, HttpServletRequest request, ...) {
 *     return idempotentRequests.execute(context, request,
 *             () -> ResponseEntity.status(HttpStatus.CREATED).body(...));
 * }
 * }</pre>
 *
 * <ul>
 *   <li>The key is claimed first, in its own transaction, so a concurrent retry gets
 *       {@code 409 REQUEST_IN_PROGRESS}.</li>
 *   <li>The action and its stored response commit in <b>one</b> transaction; a retry then gets the
 *       stored response and the action is not repeated.</li>
 *   <li>If the action fails, it rolled back completely and the key is released, so a retry with the
 *       same key runs it again. Only successful (2xx) responses are stored.</li>
 * </ul>
 */
@Component
public class IdempotentRequests {

    public static final String HEADER = "Idempotency-Key";

    private final IdempotencyKeyStore store;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate actionTransaction;
    private final TransactionTemplate ownTransaction;
    private final Clock clock;

    IdempotentRequests(IdempotencyKeyStore store, ObjectMapper objectMapper,
                       PlatformTransactionManager transactionManager, Clock clock) {
        this.store = store;
        this.objectMapper = objectMapper;
        this.actionTransaction = new TransactionTemplate(transactionManager);
        this.ownTransaction = new TransactionTemplate(transactionManager);
        this.ownTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.clock = clock;
    }

    /** Runs {@code action} at most once per user and key, or replays its stored response. */
    public ResponseEntity<?> execute(HouseholdContext context, HttpServletRequest request,
                                     Supplier<ResponseEntity<?>> action) {
        UUID key = parseKey(request.getHeader(HEADER));
        UUID userId = context.userId();
        String endpoint = endpointOf(request);
        Instant now = clock.instant();

        IdempotencyKeyStore.Stored stored = ownTransaction.execute(status -> claim(userId, key, endpoint, now));
        if (stored != null) {
            return replay(stored);
        }
        try {
            return actionTransaction.execute(status -> runAndStore(userId, key, action));
        } catch (RuntimeException failure) {
            ownTransaction.executeWithoutResult(status -> store.release(userId, key));
            throw failure;
        }
    }

    /** @return {@code null} when this request now owns the key; the stored response to replay otherwise */
    private IdempotencyKeyStore.Stored claim(UUID userId, UUID key, String endpoint, Instant now) {
        if (store.insertClaim(userId, key, endpoint, now)) {
            return null;
        }
        IdempotencyKeyStore.Stored existing = store.find(userId, key)
                .orElseThrow(() -> new ConflictException(ErrorCode.REQUEST_IN_PROGRESS));
        switch (IdempotencyDecision.decide(existing.endpoint(), existing.status(), existing.createdAt(), endpoint,
                now)) {
            case TAKE_OVER -> {
                if (!store.takeOver(userId, key, existing.createdAt(), endpoint, now)) {
                    throw new ConflictException(ErrorCode.REQUEST_IN_PROGRESS);
                }
                return null;
            }
            case IN_PROGRESS -> throw new ConflictException(ErrorCode.REQUEST_IN_PROGRESS);
            case REUSED -> throw new HomiException(ErrorCode.IDEMPOTENCY_KEY_REUSED, null);
            case REPLAY -> {
                return existing;
            }
            default -> throw new IllegalStateException("Unknown idempotency outcome");
        }
    }

    private ResponseEntity<?> runAndStore(UUID userId, UUID key, Supplier<ResponseEntity<?>> action) {
        ResponseEntity<?> response = action.get();
        if (!response.getStatusCode().is2xxSuccessful()) {
            store.release(userId, key);
            return response;
        }
        store.complete(userId, key, response.getStatusCode().value(), toJson(response.getBody()));
        return response;
    }

    private ResponseEntity<?> replay(IdempotencyKeyStore.Stored stored) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(stored.status());
        if (stored.bodyJson() == null) {
            return builder.build();
        }
        try {
            JsonNode body = objectMapper.readTree(stored.bodyJson());
            return builder.contentType(MediaType.APPLICATION_JSON).body(body);
        } catch (JsonProcessingException corrupt) {
            throw new IllegalStateException("Stored idempotent response is not valid JSON", corrupt);
        }
    }

    private String toJson(Object body) {
        if (body == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException notSerialisable) {
            throw new IllegalStateException("Response body cannot be stored as JSON", notSerialisable);
        }
    }

    private static UUID parseKey(String header) {
        if (header == null || header.isBlank()) {
            throw new ValidationException(ErrorCode.IDEMPOTENCY_KEY_REQUIRED, null);
        }
        try {
            return UUID.fromString(header.strip());
        } catch (IllegalArgumentException invalid) {
            throw ValidationException.ofField(HEADER, "INVALID_FORMAT", "Use a UUID.");
        }
    }

    /** Method + path template (DATABASE.md §4.12), e.g. {@code POST /api/v1/recipes/{id}/cook}. */
    private static String endpointOf(HttpServletRequest request) {
        Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        String path = pattern instanceof String template ? template : request.getRequestURI();
        String endpoint = request.getMethod() + " " + path;
        return endpoint.length() <= 200 ? endpoint : endpoint.substring(0, 200);
    }
}
