package com.apexbank.loan.controller;
import com.apexbank.loan.client.CustomerClient;
import com.apexbank.loan.dto.LoanDtos.*;
import com.apexbank.loan.service.LoanService;
import com.apexbank.loan.exception.LoanException;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/loans")
public class LoanController {
 private final LoanService service;private final CustomerClient client;
 public LoanController(LoanService service,CustomerClient client){this.service=service;this.client=client;}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public LoanResponse apply(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody LoanRequest r){return service.apply(id(jwt),jwt.getTokenValue(),r);}
 @GetMapping("/me") public List<LoanResponse> history(@AuthenticationPrincipal Jwt jwt){return service.history(id(jwt));}
 @GetMapping("/{loanId}") public LoanResponse get(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID loanId){return service.get(id(jwt),loanId);}
 @GetMapping("/{loanId}/schedule") public List<Installment> schedule(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID loanId){return service.schedule(id(jwt),loanId);}
 @GetMapping("/admin/list") public List<LoanResponse> all(){return service.all();}
 @GetMapping("/admin/circuit") public Map<String,String> circuit(){return Map.of("customerService",client.state());}
 private UUID id(Jwt jwt){try{return UUID.fromString(jwt.getSubject());}catch(IllegalArgumentException e){throw new LoanException(HttpStatus.UNAUTHORIZED,"Invalid user identity");}}
}
