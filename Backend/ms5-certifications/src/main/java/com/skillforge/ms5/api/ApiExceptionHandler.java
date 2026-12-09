package com.skillforge.ms5.api;
import com.skillforge.ms5.api.ApiDtos.ApiError;import jakarta.persistence.EntityNotFoundException;import jakarta.servlet.http.HttpServletRequest;import org.springframework.dao.DataIntegrityViolationException;import org.springframework.http.*;import org.springframework.security.access.AccessDeniedException;import org.springframework.web.bind.MethodArgumentNotValidException;import org.springframework.web.bind.annotation.*;import org.springframework.web.server.ResponseStatusException;import java.time.Instant;import java.util.stream.Collectors;
@RestControllerAdvice public class ApiExceptionHandler{
 @ExceptionHandler(EntityNotFoundException.class) ResponseEntity<ApiError> missing(Exception e,HttpServletRequest r){return error(404,"Not Found",e.getMessage(),r);}
 @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<ApiError> invalid(MethodArgumentNotValidException e,HttpServletRequest r){String m=e.getBindingResult().getFieldErrors().stream().map(x->x.getField()+": "+x.getDefaultMessage()).collect(Collectors.joining("; "));return error(400,"Bad Request",m,r);}
 @ExceptionHandler(DataIntegrityViolationException.class) ResponseEntity<ApiError> conflict(Exception e,HttpServletRequest r){return error(409,"Conflict","Contrainte d'unicité ou d'intégrité violée",r);}
 @ExceptionHandler(AccessDeniedException.class) ResponseEntity<ApiError> forbidden(Exception e,HttpServletRequest r){return error(403,"Forbidden",e.getMessage(),r);}
 @ExceptionHandler(ResponseStatusException.class) ResponseEntity<ApiError> status(ResponseStatusException e,HttpServletRequest r){return error(e.getStatusCode().value(),HttpStatus.valueOf(e.getStatusCode().value()).getReasonPhrase(),e.getReason(),r);}
 @ExceptionHandler(IllegalArgumentException.class) ResponseEntity<ApiError> bad(Exception e,HttpServletRequest r){return error(400,"Bad Request",e.getMessage(),r);}
 private ResponseEntity<ApiError> error(int status,String title,String message,HttpServletRequest r){return ResponseEntity.status(status).body(new ApiError(Instant.now(),status,title,message,r.getRequestURI()));}
}
