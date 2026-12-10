package com.homi.common.error;

import java.util.Arrays;
import java.util.Objects;
import org.springframework.validation.FieldError;

/** Maps Bean Validation constraint names to the field error codes of API.md §5.3. */
final class ValidationCodes {

    private ValidationCodes() {
    }

    static String fromConstraint(FieldError error) {
        String constraint = error.getCode();
        if ("Size".equals(constraint)) {
            return sizeCode(error);
        }
        return fromConstraintName(constraint);
    }

    static String fromCodes(String[] codes) {
        if (codes == null || codes.length == 0) {
            return "INVALID_VALUE";
        }
        // The last code is the bare constraint name, e.g. "NotBlank"
        return fromConstraintName(codes[codes.length - 1]);
    }

    private static String fromConstraintName(String constraint) {
        return switch (Objects.requireNonNullElse(constraint, "")) {
            case "NotNull", "NotBlank", "NotEmpty" -> "REQUIRED";
            case "Size" -> "TOO_LONG";
            case "Pattern", "Email" -> "INVALID_FORMAT";
            case "Min", "Max", "Positive", "PositiveOrZero", "DecimalMin", "DecimalMax", "Digits" -> "OUT_OF_RANGE";
            case "Future", "FutureOrPresent" -> "MUST_BE_FUTURE";
            default -> "INVALID_VALUE";
        };
    }

    private static String sizeCode(FieldError error) {
        Object rejected = error.getRejectedValue();
        Object[] arguments = error.getArguments();
        if (rejected instanceof CharSequence text && arguments != null && arguments.length >= 3) {
            // Size arguments are [field, max, min]
            Integer min = Arrays.stream(arguments).skip(2).findFirst()
                    .filter(Integer.class::isInstance).map(Integer.class::cast).orElse(0);
            return text.length() < min ? "TOO_SHORT" : "TOO_LONG";
        }
        return "OUT_OF_RANGE";
    }
}
