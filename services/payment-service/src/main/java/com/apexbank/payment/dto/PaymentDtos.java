package com.apexbank.payment.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
public class PaymentDtos {
 public record AccountRequest(@NotNull UUID userId,@NotNull @DecimalMin("0.00") @Digits(integer=12,fraction=2) BigDecimal initialBalance){}
 public record TransferRequest(@NotNull UUID recipientId,@NotNull @DecimalMin("0.01") @Digits(integer=12,fraction=2) BigDecimal amount){}
 public record AccountResponse(UUID userId,BigDecimal balance,String currency){}
 public record TransferResponse(UUID id,UUID senderId,UUID recipientId,BigDecimal amount,String currency,String status,Instant createdAt){}
}
