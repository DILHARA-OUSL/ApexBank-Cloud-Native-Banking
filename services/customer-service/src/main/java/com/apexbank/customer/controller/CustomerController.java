package com.apexbank.customer.controller;
import com.apexbank.customer.dto.CustomerDtos.*;
import com.apexbank.customer.service.CustomerService;
import com.apexbank.customer.exception.CustomerException;
import jakarta.validation.Valid;
import java.util.UUID;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/customers")
public class CustomerController {
 private final CustomerService service;
 public CustomerController(CustomerService service){this.service=service;}
 @PostMapping @ResponseStatus(HttpStatus.CREATED)
 public ProfileResponse create(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody ProfileRequest request){return service.create(id(jwt),request);}
 @GetMapping("/me") public ProfileResponse me(@AuthenticationPrincipal Jwt jwt){return service.get(id(jwt));}
 @PutMapping("/me") public ProfileResponse update(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody ProfileRequest request){return service.update(id(jwt),request);}
 @GetMapping("/{userId}") public ProfileResponse get(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID userId){
  if(!id(jwt).equals(userId)&&!"ADMIN".equals(jwt.getClaimAsString("role")))throw new CustomerException(HttpStatus.FORBIDDEN,"Access denied");
  return service.get(userId);
 }
 @GetMapping("/admin/list") public List<ProfileResponse> list(){return service.list();}
 private UUID id(Jwt jwt){try{return UUID.fromString(jwt.getSubject());}catch(IllegalArgumentException ex){throw new CustomerException(HttpStatus.UNAUTHORIZED,"Invalid user identity");}}
}
