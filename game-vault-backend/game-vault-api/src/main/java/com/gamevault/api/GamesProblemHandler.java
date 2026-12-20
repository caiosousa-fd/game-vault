package com.gamevault.api;

import com.gamevault.api.openapi.GamesApiController;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;

@RestControllerAdvice(assignableTypes = GamesApiController.class)
public class GamesProblemHandler {

    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail handleProblem(ResponseStatusException exception) {
        ProblemDetail problem = exception.getBody();
        problem.setType(URI.create("urn:game-vault:http:" + problem.getStatus()));
        return problem;
    }
}
