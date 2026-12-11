package com.apexbank.customer.dto;
import jakarta.validation.constraints.*;
import java.util.UUID;
import java.math.BigDecimal;
public final class CustomerDtos {
 private CustomerDtos(){}
 public record ProfileRequest(@NotBlank @Size(max=100) String fullName,
  @NotBlank @Pattern(regexp="[+0-9 ()-]{7,25}") String phone,
  @NotBlank @Size(max=250) String address,
  @NotNull @DecimalMin("0.00") @Digits(integer=13,fraction=2) BigDecimal monthlyIncome){}
 public record ProfileResponse(UUID userId,String fullName,String phone,String address,BigDecimal monthlyIncome){}
}
