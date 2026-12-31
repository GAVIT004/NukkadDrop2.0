
package nukkaddrop_backend.exception;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // Common error response structure
    private Map<String, Object> buildErrorResponse(
            HttpStatus status,
            String message,
            HttpServletRequest request) {

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("timestamp", Instant.now());
        response.put("status", status.value());
        response.put("error", status.getReasonPhrase());
        response.put("message", message);
        response.put("path", request.getRequestURI());

        return response;
    }

    // 400 - Request body validation errors
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(
            MethodArgumentNotValidException exception,
            HttpServletRequest request) {

        Map<String, String> validationErrors = new LinkedHashMap<>();

        exception.getBindingResult().getFieldErrors().forEach(error ->
                validationErrors.put(
                        error.getField(),
                        error.getDefaultMessage()
                )
        );

        Map<String, Object> response =
                buildErrorResponse(
                        HttpStatus.BAD_REQUEST,
                        "Request validation failed.",
                        request
                );

        response.put("validationErrors", validationErrors);

        return ResponseEntity.badRequest().body(response);
    }

    // 400 - Constraint validation errors
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConstraintViolation(
            ConstraintViolationException exception,
            HttpServletRequest request) {

        Map<String, Object> response =
                buildErrorResponse(
                        HttpStatus.BAD_REQUEST,
                        "Request contains invalid values.",
                        request
                );

        return ResponseEntity.badRequest().body(response);
    }

    // 400 - Invalid request parameter type
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(
            MethodArgumentTypeMismatchException exception,
            HttpServletRequest request) {

        Map<String, Object> response =
                buildErrorResponse(
                        HttpStatus.BAD_REQUEST,
                        "Invalid value supplied for parameter: "
                                + exception.getName(),
                        request
                );

        return ResponseEntity.badRequest().body(response);
    }

    // 400 - Malformed JSON or invalid request body
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidRequestBody(
            HttpMessageNotReadableException exception,
            HttpServletRequest request) {

        Map<String, Object> response =
                buildErrorResponse(
                        HttpStatus.BAD_REQUEST,
                        "Invalid or malformed request body.",
                        request
                );

        return ResponseEntity.badRequest().body(response);
    }

    // 404 - Entity not found
    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleEntityNotFound(
            EntityNotFoundException exception,
            HttpServletRequest request) {

        Map<String, Object> response =
                buildErrorResponse(
                        HttpStatus.NOT_FOUND,
                        "Requested resource was not found.",
                        request
                );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    // 403 - Access denied
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(
            AccessDeniedException exception,
            HttpServletRequest request) {

        Map<String, Object> response =
                buildErrorResponse(
                        HttpStatus.FORBIDDEN,
                        "You do not have permission to access this resource.",
                        request
                );

        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    // 409 - Database constraint violation
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataIntegrityViolation(
            DataIntegrityViolationException exception,
            HttpServletRequest request) {

        Map<String, Object> response =
                buildErrorResponse(
                        HttpStatus.CONFLICT,
                        "The request conflicts with existing data.",
                        request
                );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    // 500 - Unexpected server errors
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneralException(
            Exception exception,
            HttpServletRequest request) {

        Map<String, Object> response =
                buildErrorResponse(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "An unexpected server error occurred.",
                        request
                );

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(response);
    }
}
