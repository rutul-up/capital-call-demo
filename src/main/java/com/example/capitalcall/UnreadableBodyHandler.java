package com.example.capitalcall;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Replaces the framework's message, which names Java classes, and keeps the standard error format. */
@RestControllerAdvice
class UnreadableBodyHandler {

    @ExceptionHandler(HttpMessageNotReadableException.class)
    void handle(HttpServletResponse response) throws IOException {
        response.sendError(HttpStatus.BAD_REQUEST.value(), "Request body is missing or has an invalid value");
    }
}
