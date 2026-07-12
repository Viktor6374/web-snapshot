package com.github.viktor6374.websnapshot.snapshot.infrastructure.web;

import com.github.viktor6374.websnapshot.snapshot.application.InvalidJobStateException;
import com.github.viktor6374.websnapshot.snapshot.application.SnapshotJobNotFoundException;
import com.github.viktor6374.websnapshot.snapshot.application.SnapshotNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(SnapshotJobNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleSnapshotJobNotFound(SnapshotJobNotFoundException exception) {
        return new ErrorResponse(HttpStatus.NOT_FOUND.value(), exception.getMessage(), Instant.now());
    }

    @ExceptionHandler(SnapshotNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleSnapshotNotFound(SnapshotNotFoundException exception) {
        return new ErrorResponse(HttpStatus.NOT_FOUND.value(), exception.getMessage(), Instant.now());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleValidation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        return new ErrorResponse(HttpStatus.BAD_REQUEST.value(), message, Instant.now());
    }

    @ExceptionHandler(InvalidJobStateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse handleInvalidJobState(InvalidJobStateException exception) {
        return new ErrorResponse(HttpStatus.CONFLICT.value(), exception.getMessage(), Instant.now());
    }

    public record ErrorResponse(int status, String message, Instant timestamp) {
    }
}
