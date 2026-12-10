package com.homi.common.error;

import java.util.List;

/** {@code 400}: invalid input found by a service rule rather than by Bean Validation. */
public class ValidationException extends HomiException {

    private final List<FieldError> fieldErrors;

    public ValidationException(List<FieldError> fieldErrors) {
        super(ErrorCode.VALIDATION_FAILED, null);
        this.fieldErrors = List.copyOf(fieldErrors);
    }

    public ValidationException(ErrorCode code, String detail) {
        super(code, detail);
        this.fieldErrors = List.of();
    }

    public static ValidationException ofField(String field, String fieldCode, String message) {
        return new ValidationException(List.of(new FieldError(field, fieldCode, message)));
    }

    @Override
    public List<FieldError> fieldErrors() {
        return fieldErrors;
    }
}
