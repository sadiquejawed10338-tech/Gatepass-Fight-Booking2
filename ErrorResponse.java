package com.gatepass.exception;

import java.time.Instant;
import java.util.Map;
import org.springframework.http.HttpStatus;

/** The single JSON shape for every error the API returns. Never contains stack traces. */
public record ErrorResponse(int status, String error, String message,
                            Map<String, String> fieldErrors, Instant timestamp) {

    public static ErrorResponse of(HttpStatus status, String message, Map<String, String> fieldErrors) {
        return new ErrorResponse(status.value(), status.getReasonPhrase(), message, fieldErrors, Instant.now());
    }
}
