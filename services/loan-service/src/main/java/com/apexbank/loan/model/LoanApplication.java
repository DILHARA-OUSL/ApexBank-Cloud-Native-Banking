package com.apexbank.loan.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import com.apexbank.loan.dto.LoanDtos.*;
@Entity @Table(name="loan_applications")
public class LoanApplication {
 @Id private UUID id;
 @Column(nullable=false) private UUID userId;
 @Column(nullable=false,precision=15,scale=2) private BigDecimal amount;
 @Column(nullable=false) private int termMonths;
 @Column(nullable=false,length=200) private String purpose;
 @Column(nullable=false,precision=5,scale=2) private BigDecimal annualRate;
 @Column(nullable=false,precision=15,scale=2) private BigDecimal monthlyInstallment;
 @Column(nullable=false,precision=15,scale=2) private BigDecimal totalRepayment;
 @Column(nullable=false,length=24) private String status;
 @Column(nullable=false,length=200) private String reason;
 @Column(nullable=false) private Instant createdAt;
 protected LoanApplication(){}
 public LoanApplication(UUID userId,LoanRequest r,BigDecimal rate,BigDecimal monthly,BigDecimal total,String status,String reason){this.id=UUID.randomUUID();this.userId=userId;this.amount=r.amount();this.termMonths=r.termMonths();this.purpose=r.purpose();this.annualRate=rate;this.monthlyInstallment=monthly;this.totalRepayment=total;this.status=status;this.reason=reason;this.createdAt=Instant.now();}
 public LoanResponse response(){return new LoanResponse(id,userId,amount,termMonths,purpose,annualRate,monthlyInstallment,totalRepayment,status,reason,createdAt);}
}
