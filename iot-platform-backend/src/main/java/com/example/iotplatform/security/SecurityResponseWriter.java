package com.example.iotplatform.security;

import com.example.iotplatform.common.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Writes JSON error responses from Spring Security entry points.
 * Intentionally bypasses {@link com.example.iotplatform.common.GlobalExceptionHandler}
 * because security filters run before the dispatcher servlet reaches controllers.
 */
public final class SecurityResponseWriter {

    private SecurityResponseWriter() {
    }

    public static void writeUnauthorized(HttpServletResponse response, ObjectMapper objectMapper)
            throws IOException {
        writeError(response, objectMapper, HttpServletResponse.SC_UNAUTHORIZED, 401, "unauthorized");
    }

    public static void writeForbidden(HttpServletResponse response, ObjectMapper objectMapper)
            throws IOException {
        writeError(response, objectMapper, HttpServletResponse.SC_FORBIDDEN, 403, "forbidden");
    }

    private static void writeError(HttpServletResponse response,
                                   ObjectMapper objectMapper,
                                   int httpStatus,
                                   int code,
                                   String message) throws IOException {
        response.setStatus(httpStatus);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), ApiResponse.error(code, message));
    }
}
