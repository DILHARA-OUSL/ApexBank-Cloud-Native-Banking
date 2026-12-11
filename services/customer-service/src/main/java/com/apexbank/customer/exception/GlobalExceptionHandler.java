package com.apexbank.customer.exception;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestControllerAdvice
public class GlobalExceptionHandler {
 @ExceptionHandler(CustomerException.class)
 public ResponseEntity<Map<String,String>> customer(CustomerException ex){return ResponseEntity.status(ex.getStatus()).body(Map.of("message",ex.getMessage()));}
 @ExceptionHandler(MethodArgumentNotValidException.class)
 public ResponseEntity<Map<String,String>> invalid(MethodArgumentNotValidException ex){return ResponseEntity.badRequest().body(Map.of("message","Invalid profile data"));}
 @ExceptionHandler({DataIntegrityViolationException.class,OptimisticLockingFailureException.class})
 public ResponseEntity<Map<String,String>> conflict(Exception ex){return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message","Profile conflicts with an existing or updated record"));}
}
