package com.apexbank.payment.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;
@Entity @Table(name="bank_accounts")
public class BankAccount implements org.springframework.data.domain.Persistable<UUID> {
 @Transient private boolean fresh=true;
 @Override public UUID getId(){return userId;}
 @Override public boolean isNew(){return fresh;}
 @PostLoad @PostPersist void markExisting(){fresh=false;}
 @Id private UUID userId;
 @Column(nullable=false, precision=19,scale=2) private BigDecimal balance;
 protected BankAccount(){}
 public BankAccount(UUID userId,BigDecimal balance){this.userId=userId;this.balance=balance;}
 public UUID getUserId(){return userId;} public BigDecimal getBalance(){return balance;}
 public void debit(BigDecimal amount){balance=balance.subtract(amount);}
 public void credit(BigDecimal amount){balance=balance.add(amount);}
}
