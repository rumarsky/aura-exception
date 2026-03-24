package mlakir.aura.exception;

import java.net.*;
import java.time.*;
import java.util.*;

import jakarta.servlet.http.*;
import jakarta.validation.*;
import lombok.*;
import lombok.NonNull;
import lombok.extern.slf4j.*;
import org.springframework.http.*;
import org.springframework.http.converter.*;
import org.springframework.lang.*;
import org.springframework.web.*;
import org.springframework.web.bind.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.*;
import org.springframework.web.method.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.*;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class AuraExceptionHandler extends ResponseEntityExceptionHandler {

    private final AuraExceptionMapper mapper;

    private final AuraProblemDetailFactory problemDetailFactory;

    @ExceptionHandler(AuraException.class)
    public ProblemDetail handleAuraException(AuraException ex, HttpServletRequest request) {
        log.error("Application exception: {}", ex.getMessage(), ex);
        return enrich(ex.getBody(), request);
    }

    @Override
    protected @NonNull ResponseEntity<Object> handleErrorResponseException(
        @NonNull ErrorResponseException ex,
        @NonNull HttpHeaders headers,
        @NonNull HttpStatusCode status,
        @NonNull WebRequest request
    ) {
        if (ex instanceof AuraException auraException) {
            return ResponseEntity
                .status(status)
                .headers(headers)
                .body(withRequest(auraException.getBody(), request));
        }

        log.warn("Framework error response: {}", ex.getMessage(), ex);
        return ResponseEntity
            .status(status)
            .headers(headers)
            .body(withRequest(ex.getBody(), request));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleRuntimeException(
        IllegalArgumentException ex,
        HttpServletRequest request
    ) {
        AuraException mappedException = mapper.map(ex);
        return ResponseEntity.status(mappedException.getStatusCode())
            .body(handleAuraException(mappedException, request));
    }

    @Override
    protected @NonNull ResponseEntity<Object> handleMethodArgumentNotValid(
        @NonNull MethodArgumentNotValidException ex,
        @NonNull HttpHeaders headers,
        @NonNull HttpStatusCode status,
        @NonNull WebRequest request
    ) {
        return ResponseEntity.status(status).body(problemDetailFactory.buildValidationError(ex));
    }

    @Nullable
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
        @NonNull HandlerMethodValidationException ex,
        @NonNull HttpHeaders headers,
        @NonNull HttpStatusCode status,
        @NonNull WebRequest request
    ) {
        log.error("Method validation exception: {}", ex.getMessage(), ex);
        ProblemDetail problemDetail = problemDetailFactory.buildMethodValidationError(ex, status);

        return handleExceptionInternal(
            ex,
            withRequest(problemDetail, request),
            headers,
            status,
            request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolation(
        ConstraintViolationException ex,
        HttpServletRequest request
    ) {
        log.error("Constraint violation exception: {}", ex.getMessage(), ex);
        ProblemDetail problemDetail = problemDetailFactory.buildConstraintViolationError(ex);
        return ResponseEntity.badRequest().body(enrich(problemDetail, request));
    }

    @Nullable
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
        @NonNull org.springframework.beans.TypeMismatchException ex,
        @NonNull HttpHeaders headers,
        @NonNull HttpStatusCode status,
        @NonNull WebRequest request
    ) {
        log.error("Method argument type mismatch: {}", ex.getMessage(), ex);
        ProblemDetail problemDetail = problemDetailFactory.buildTypeMismatchError(ex, status);

        return handleExceptionInternal(
            ex,
            withRequest(problemDetail, request),
            headers,
            status,
            request);
    }

    @Nullable
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
        @NonNull HttpMessageNotReadableException ex,
        @NonNull HttpHeaders headers,
        @NonNull HttpStatusCode status,
        @NonNull WebRequest request
    ) {
        log.error("Request body is not readable: {}", ex.getMessage(), ex);
        ProblemDetail problemDetail = problemDetailFactory.buildMalformedRequestError(status);

        return handleExceptionInternal(
            ex,
            withRequest(problemDetail, request),
            headers,
            status,
            request);
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ProblemDetail handleMissingRequestHeader(
        MissingRequestHeaderException ex,
        HttpServletRequest request
    ) {
        return enrich(problemDetailFactory.buildMissingRequestHeaderError(ex), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(
        Exception ex,
        HttpServletRequest request
    ) {

        String errorId = UUID.randomUUID().toString();
        log.error("Unhandled exception [{}]: {}", errorId, ex.getClass(), ex);
        ProblemDetail problemDetail = problemDetailFactory.buildUnexpectedError(ex);
        problemDetail.setProperty("errorId", errorId);

        return ResponseEntity
            .status(problemDetail.getStatus())
            .body(enrich(problemDetail, request));
    }

    private ProblemDetail enrich(ProblemDetail problemDetail, HttpServletRequest request) {
        if (problemDetail.getInstance() == null && request != null) {
            problemDetail.setInstance(URI.create(request.getRequestURI()));
        }
        if (problemDetail.getProperties() == null || !problemDetail.getProperties()
            .containsKey("timestamp")) {
            problemDetail.setProperty("timestamp", Instant.now());
        }
        return problemDetail;
    }

    private ProblemDetail withRequest(ProblemDetail problemDetail, WebRequest request) {
        if (request instanceof ServletWebRequest servletWebRequest) {
            return enrich(problemDetail, servletWebRequest.getRequest());
        }
        return problemDetail;
    }

}
