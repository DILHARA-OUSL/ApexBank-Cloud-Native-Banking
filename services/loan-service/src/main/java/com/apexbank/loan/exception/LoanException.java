package com.apexbank.loan.exception;
import org.springframework.http.HttpStatus;
public class LoanException extends RuntimeException {
 private final HttpStatus status;
 public LoanException(HttpStatus status,String message){super(message);this.status=status;}
 public HttpStatus getStatus(){return status;}
}
