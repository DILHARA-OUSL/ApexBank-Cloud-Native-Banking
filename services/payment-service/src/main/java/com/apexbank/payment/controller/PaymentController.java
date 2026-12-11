package com.apexbank.payment.controller;
import com.apexbank.payment.dto.PaymentDtos.*;
import com.apexbank.payment.service.PaymentService;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/payments")
public class PaymentController {
 private final PaymentService service; public PaymentController(PaymentService service){this.service=service;}
 private UUID id(Jwt jwt){return UUID.fromString(jwt.getSubject());}
 @PostMapping("/admin/accounts") @ResponseStatus(HttpStatus.CREATED) public AccountResponse create(@Valid @RequestBody AccountRequest r){return service.create(r);}
 @GetMapping("/me/account") public AccountResponse account(@AuthenticationPrincipal Jwt jwt){return service.account(id(jwt));}
 @PostMapping("/transfers") public TransferResponse transfer(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody TransferRequest r,@RequestHeader("Idempotency-Key") String key){return service.transfer(id(jwt),r,key);}
 @GetMapping("/transactions") public List<TransferResponse> history(@AuthenticationPrincipal Jwt jwt){return service.history(id(jwt));}
 @GetMapping("/transactions/{transferId}") public TransferResponse receipt(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID transferId){return service.receipt(id(jwt),transferId);}
}
