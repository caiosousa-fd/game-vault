package com.gamevault.api;

import com.gamevault.api.openapi.GamesApiController;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ElementKind;
import jakarta.validation.Path;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice(assignableTypes = GamesApiController.class)
public class GamesProblemHandler {

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleInvalidParameter(MethodArgumentTypeMismatchException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid request parameter.");
        problem.setType(URI.create("urn:game-vault:http:400"));
        problem.setProperty("errors", Map.of(exception.getName(), "Invalid value."));
        return problem;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException exception) {
        Map<String, String> errors = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error ->
                errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return badRequest(errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraints(ConstraintViolationException exception) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (var violation : exception.getConstraintViolations()) {
            String parameter = parameterName(violation.getPropertyPath());
            if (parameter == null) {
                // A failed return-value constraint is a server error.
                throw exception;
            }
            errors.putIfAbsent(parameter, violation.getMessage());
        }
        return badRequest(errors);
    }

    private String parameterName(Path path) {
        for (Path.Node node : path) {
            if (node.getKind() == ElementKind.PARAMETER) {
                return node.getName();
            }
        }
        return null;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadableBody() {
        return badRequest(Map.of("body", "Invalid JSON or unsupported field value."));
    }

    private ProblemDetail badRequest(Map<String, String> errors) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "One or more fields are invalid.");
        problem.setType(URI.create("urn:game-vault:http:400"));
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail handleProblem(ResponseStatusException exception) {
        ProblemDetail problem = exception.getBody();
        problem.setType(URI.create("urn:game-vault:http:" + problem.getStatus()));
        return problem;
    }
}
