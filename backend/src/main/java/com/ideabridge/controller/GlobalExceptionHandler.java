package com.ideabridge.controller;

import com.ideabridge.dto.ErrorResponse;
import com.ideabridge.service.AccountBlockedException;
import com.ideabridge.service.DuplicateEmailException;
import com.ideabridge.service.DuplicateEvaluationException;
import com.ideabridge.service.IdeaAccessDeniedException;
import com.ideabridge.service.IdeaDeletionBlockedException;
import com.ideabridge.service.IdeaNotFoundException;
import com.ideabridge.service.InvalidCategoryException;
import com.ideabridge.service.ModerationConflictException;
import com.ideabridge.service.ModerationOperationForbiddenException;
import com.ideabridge.service.PasswordMismatchException;
import com.ideabridge.service.ResourceNotFoundException;
import com.ideabridge.service.SelfEvaluationException;
import com.ideabridge.service.SelfRatingException;
import com.ideabridge.service.StarRatingsUnavailableException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return ResponseEntity.badRequest()
                .body(new ErrorResponse("Please correct the highlighted fields.", fieldErrors));
    }

    @ExceptionHandler(PasswordMismatchException.class)
    public ResponseEntity<ErrorResponse> handlePasswordMismatch(PasswordMismatchException ex) {
        return ResponseEntity.badRequest()
                .body(new ErrorResponse(ex.getMessage(), Map.of("confirmPassword", ex.getMessage())));
    }

    @ExceptionHandler(DuplicateEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateEmail(DuplicateEmailException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(ex.getMessage(), Map.of("email", ex.getMessage())));
    }

    @ExceptionHandler(SelfEvaluationException.class)
    public ResponseEntity<ErrorResponse> handleSelfEvaluation(SelfEvaluationException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ErrorResponse.of(ex.getMessage()));
    }

    @ExceptionHandler(SelfRatingException.class)
    public ResponseEntity<ErrorResponse> handleSelfRating(SelfRatingException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ErrorResponse.of(ex.getMessage()));
    }

    @ExceptionHandler(StarRatingsUnavailableException.class)
    public ResponseEntity<ErrorResponse> handleStarRatingsUnavailable(StarRatingsUnavailableException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ErrorResponse.of(ex.getMessage()));
    }

    @ExceptionHandler(DuplicateEvaluationException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateEvaluation(DuplicateEvaluationException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorResponse.of(ex.getMessage()));
    }

    @ExceptionHandler(IdeaDeletionBlockedException.class)
    public ResponseEntity<ErrorResponse> handleIdeaDeletionBlocked(IdeaDeletionBlockedException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorResponse.of(ex.getMessage()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        String causeText = extractLowerCaseCauseMessage(ex);
        if (causeText.contains("uk_evaluations_idea_evaluator")) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(ErrorResponse.of("You have already evaluated this idea."));
        }
        if (causeText.contains("fk_evaluations_idea_id")) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(ErrorResponse.of("This idea cannot be deleted because it already has evaluations."));
        }
        if (causeText.contains("uk_users_email")) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ErrorResponse(
                            "An account with this email address already exists.",
                            Map.of("email", "An account with this email address already exists.")
                    ));
        }
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorResponse.of("Request could not be completed due to a data conflict."));
    }

    @ExceptionHandler({AccountBlockedException.class, LockedException.class})
    public ResponseEntity<ErrorResponse> handleAccountBlocked(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ErrorResponse.of("Your account has been restricted by an administrator."));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthenticationFailure(AuthenticationException ex) {
        // Generic message so login never reveals whether an email exists.
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ErrorResponse.of("Invalid email or password."));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErrorResponse.of(ex.getMessage()));
    }

    @ExceptionHandler(ModerationConflictException.class)
    public ResponseEntity<ErrorResponse> handleModerationConflict(ModerationConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorResponse.of(ex.getMessage()));
    }

    @ExceptionHandler(ModerationOperationForbiddenException.class)
    public ResponseEntity<ErrorResponse> handleModerationForbidden(ModerationOperationForbiddenException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ErrorResponse.of(ex.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of("Invalid request payload."));
    }

    @ExceptionHandler(InvalidCategoryException.class)
    public ResponseEntity<ErrorResponse> handleInvalidCategory(InvalidCategoryException ex) {
        return ResponseEntity.badRequest()
                .body(new ErrorResponse(ex.getMessage(), Map.of("category", ex.getMessage())));
    }

    @ExceptionHandler(IdeaNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleIdeaNotFound(IdeaNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErrorResponse.of(ex.getMessage()));
    }

    @ExceptionHandler(IdeaAccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleIdeaAccessDenied(IdeaAccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ErrorResponse.of(ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of("Invalid parameter value."));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of(ex.getMessage()));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex) {
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of("Missing required parameter: " + ex.getParameterName() + "."));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(ErrorResponse.of("HTTP method not supported for this endpoint."));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(NoResourceFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErrorResponse.of("Requested resource was not found."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedException(Exception ex) {
        log.error("Unhandled server exception", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of("An unexpected server error occurred. Please try again later."));
    }

    private String extractLowerCaseCauseMessage(Throwable ex) {
        StringBuilder sb = new StringBuilder();
        Throwable current = ex;
        while (current != null) {
            if (current.getMessage() != null) {
                sb.append(current.getMessage().toLowerCase(Locale.ROOT)).append(' ');
            }
            current = current.getCause();
        }
        return sb.toString();
    }
}
