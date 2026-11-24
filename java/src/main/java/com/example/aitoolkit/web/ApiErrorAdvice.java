package com.example.aitoolkit.web;

import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;

/**
 * Renders the failures that come from the framework, not from the package actions, the way ASP.NET
 * Core does (ADR-007, A-04, A-08): problem-details bodies for bad input and an unsupported media
 * type, and empty bodies for unknown paths and wrong methods. The actions map their own failures
 * (ADR-008).
 */
@RestControllerAdvice
class ApiErrorAdvice {

  private static final String VALIDATION_TYPE =
      "https://tools.ietf.org/html/rfc9110#section-15.5.1";
  private static final String UNSUPPORTED_MEDIA_TYPE_TYPE =
      "https://tools.ietf.org/html/rfc9110#section-15.5.16";

  record Problem(String type, String title, int status, String traceId) {}

  record ValidationProblem(
      String type, String title, int status, Map<String, List<String>> errors, String traceId) {}

  private final RandomGenerator random;

  ApiErrorAdvice(RandomGenerator random) {
    this.random = random;
  }

  /** Keys are the PascalCase property names of the .NET model; the order is by name and rule. */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<ValidationProblem> invalidFields(MethodArgumentNotValidException e) {
    Map<String, List<String>> errors =
        e.getBindingResult().getFieldErrors().stream()
            .sorted(Comparator.comparing(FieldError::getField).thenComparing(FieldError::getCode))
            .collect(
                Collectors.groupingBy(
                    error -> pascalCase(error.getField()),
                    LinkedHashMap::new,
                    Collectors.mapping(FieldError::getDefaultMessage, Collectors.toList())));
    return validationProblem(errors);
  }

  /**
   * An unreadable body adds the key {@code createDto}, as the .NET model binder does. An empty body
   * has no parser involved and is reported under the empty key; a syntax error under {@code $}; a
   * value of the wrong type under {@code $.<property>}.
   */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  ResponseEntity<ValidationProblem> unreadableBody(HttpMessageNotReadableException e) {
    Map<String, List<String>> errors = new LinkedHashMap<>();
    if (e.getCause() instanceof JacksonException parserFailure) {
      errors.put(jsonPath(parserFailure), List.of(parserFailure.getOriginalMessage()));
    } else {
      errors.put("", List.of("A non-empty request body is required."));
    }
    errors.put("createDto", List.of("The createDto field is required."));
    return validationProblem(errors);
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  ResponseEntity<ValidationProblem> invalidParameter(MethodArgumentTypeMismatchException e) {
    return validationProblem(
        Map.of(e.getName(), List.of("The value '" + e.getValue() + "' is not valid.")));
  }

  @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
  ResponseEntity<Problem> unsupportedMediaType() {
    return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(
            new Problem(
                UNSUPPORTED_MEDIA_TYPE_TYPE,
                "Unsupported Media Type",
                HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(),
                traceId()));
  }

  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  ResponseEntity<Void> methodNotAllowed(HttpRequestMethodNotSupportedException e) {
    String allowed =
        e.getSupportedHttpMethods() == null
            ? ""
            : e.getSupportedHttpMethods().stream()
                .map(HttpMethod::name)
                .sorted()
                .collect(Collectors.joining(", "));
    return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
        .header(HttpHeaders.ALLOW, allowed)
        .build();
  }

  @ExceptionHandler(NoResourceFoundException.class)
  ResponseEntity<Void> unknownPath() {
    return ResponseEntity.notFound().build();
  }

  private ResponseEntity<ValidationProblem> validationProblem(Map<String, List<String>> errors) {
    return ResponseEntity.badRequest()
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(
            new ValidationProblem(
                VALIDATION_TYPE,
                "One or more validation errors occurred.",
                HttpStatus.BAD_REQUEST.value(),
                errors,
                traceId()));
  }

  /** The W3C trace context form {@code 00-<32 hex>-<16 hex>-00}, new for every response. */
  private String traceId() {
    byte[] trace = new byte[16];
    byte[] span = new byte[8];
    random.nextBytes(trace);
    random.nextBytes(span);
    HexFormat hex = HexFormat.of();
    return "00-" + hex.formatHex(trace) + "-" + hex.formatHex(span) + "-00";
  }

  private static String jsonPath(JacksonException failure) {
    return failure.getPath().stream()
        .map(step ->
            step.getPropertyName() != null
                ? "." + step.getPropertyName()
                : "[" + step.getIndex() + "]")
        .collect(Collectors.joining("", "$", ""));
  }

  private static String pascalCase(String property) {
    return Character.toUpperCase(property.charAt(0)) + property.substring(1);
  }
}
