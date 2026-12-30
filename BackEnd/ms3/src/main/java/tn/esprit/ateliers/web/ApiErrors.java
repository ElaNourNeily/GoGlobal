package tn.esprit.ateliers.web;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler({DataIntegrityViolationException.class, OptimisticLockingFailureException.class})
    public ProblemDetail conflict(Exception ignored) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,"Conflit de donnees; recharger la ressource et reessayer");
    }
}
