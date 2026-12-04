package org.sid.dto;

import java.time.Instant;

import org.springframework.http.HttpStatus;

/** Format unique des erreurs renvoyées par l'API. */
public record ApiError(Instant timestamp, int status, String error, String message, String path) {

    public static ApiError of(HttpStatus status, String message, String path) {
        return new ApiError(Instant.now(), status.value(), status.getReasonPhrase(), message, path);
    }
}
