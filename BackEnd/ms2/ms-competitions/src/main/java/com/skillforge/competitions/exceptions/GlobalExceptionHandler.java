package com.skillforge.competitions.exceptions;

import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ProblemDetail> handleBusiness(
            BusinessException ex) {

        return error(ex.getStatus(), ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(
            MethodArgumentNotValidException ex) {

        Map<String, String> errors = new LinkedHashMap<>();

        ex.getBindingResult().getFieldErrors().forEach(e ->
                errors.put(e.getField(), e.getDefaultMessage())
        );

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Les donnees saisies sont invalides."
        );

        problem.setProperty("errors", errors);
        problem.setProperty("timestamp", LocalDateTime.now());

        return ResponseEntity.badRequest().body(problem);
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            ConstraintViolationException.class
    })
    public ResponseEntity<ProblemDetail> handleBadRequest(Exception ex) {

        return error(
                HttpStatus.BAD_REQUEST,
                "Parametre, format ou valeur invalide."
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleDatabase(
            DataIntegrityViolationException ex) {

        return error(
                HttpStatus.CONFLICT,
                "Operation incompatible avec les contraintes de la base."
        );
    }

    @ExceptionHandler(ConcurrencyFailureException.class)
    public ResponseEntity<ProblemDetail> handleConcurrency(
            ConcurrencyFailureException ex) {

        return error(
                HttpStatus.CONFLICT,
                "Modification concurrente. Veuillez reessayer."
        );
    }

    private ResponseEntity<ProblemDetail> error(
            HttpStatus status,
            String message) {

        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(status, message);

        problem.setProperty("timestamp", LocalDateTime.now());

        return ResponseEntity.status(status).body(problem);
    }
}