package com.catalogo.shared;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Corpo de erro HTTP alinhado a {@code docs/11-API-ENDPOINTS.md}.
 */
public record ErrorResponse(String code, String message) {

    /** Para filtros, que respondem antes do {@link GlobalExceptionHandler}. */
    public static void escrever(HttpServletResponse response, HttpStatus status, String code, String message)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"code\":\"" + code + "\",\"message\":\"" + message + "\"}");
    }
}
