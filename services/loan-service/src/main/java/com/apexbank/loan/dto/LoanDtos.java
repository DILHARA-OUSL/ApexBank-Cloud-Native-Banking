package com.apexbank.loan.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
public final class LoanDtos {
 private LoanDtos(){}
 public record LoanRequest(@NotNull @DecimalMin("1000.00") @DecimalMax("1000000.00") @Digits(integer=7,fraction=2) BigDecimal amount,@Min(6) @Max(60) int termMonths,@NotBlank @Size(max=200) String purpose){}
 public record CustomerProfile(UUID userId,String fullName,BigDecimal monthlyIncome){}
 public record LoanResponse(UUID id,UUID userId,BigDecimal amount,int termMonths,String purpose,BigDecimal annualRate,BigDecimal monthlyInstallment,BigDecimal totalRepayment,String status,String reason,Instant createdAt){}
 public record Installment(int number,LocalDate dueDate,BigDecimal amount){}
}
