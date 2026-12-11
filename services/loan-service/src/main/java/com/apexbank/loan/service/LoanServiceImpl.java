package com.apexbank.loan.service;
import com.apexbank.loan.client.CustomerClient;
import com.apexbank.loan.dto.LoanDtos.*;
import com.apexbank.loan.model.*;
import com.apexbank.loan.repository.*;
import com.apexbank.loan.exception.LoanException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import java.math.*;
import java.time.ZoneOffset;
import java.util.*;
@Service
public class LoanServiceImpl implements LoanService {
 private final LoanRepository loans;private final OutboxRepository outbox;private final CustomerClient customers;
 private static final BigDecimal RATE=new BigDecimal("12.00"),MAX_RATIO=new BigDecimal("0.40");
 public LoanServiceImpl(LoanRepository loans,OutboxRepository outbox,CustomerClient customers){this.loans=loans;this.outbox=outbox;this.customers=customers;}
 @Transactional public LoanResponse apply(UUID id,String token,LoanRequest r){
  CustomerProfile profile=customers.get(id,token);
  // Demo: flat annual interest, not a real underwriting model.
  BigDecimal total=r.amount().add(r.amount().multiply(RATE).multiply(BigDecimal.valueOf(r.termMonths())).divide(new BigDecimal("1200"),2,RoundingMode.HALF_UP));
  BigDecimal monthly=total.divide(BigDecimal.valueOf(r.termMonths()),2,RoundingMode.DOWN);
  BigDecimal last=total.subtract(monthly.multiply(BigDecimal.valueOf(r.termMonths()-1)));
  boolean eligible=profile.monthlyIncome().signum()>0&&last.compareTo(profile.monthlyIncome().multiply(MAX_RATIO))<=0;
  LoanResponse result=loans.save(new LoanApplication(id,r,RATE,monthly,total,eligible?"APPROVED":"REJECTED",eligible?"Demo installment-to-income rule passed":"Demo installment exceeds 40% of declared monthly income")).response();
  outbox.save(new OutboxEvent(result));return result;
 }
 @Transactional(readOnly=true) public List<LoanResponse> history(UUID id){return loans.findByUserIdOrderByCreatedAtDesc(id).stream().map(LoanApplication::response).toList();}
 @Transactional(readOnly=true) public LoanResponse get(UUID id,UUID loanId){LoanResponse r=loans.findById(loanId).orElseThrow(()->new LoanException(HttpStatus.NOT_FOUND,"Loan not found")).response();if(!id.equals(r.userId()))throw new LoanException(HttpStatus.NOT_FOUND,"Loan not found");return r;}
 @Transactional(readOnly=true) public List<Installment> schedule(UUID id,UUID loanId){LoanResponse r=get(id,loanId);if(!"APPROVED".equals(r.status()))throw new LoanException(HttpStatus.CONFLICT,"Only approved loans have a repayment schedule");List<Installment> rows=new ArrayList<>();for(int i=1;i<=r.termMonths();i++){BigDecimal amount=i==r.termMonths()?r.totalRepayment().subtract(r.monthlyInstallment().multiply(BigDecimal.valueOf(i-1))):r.monthlyInstallment();rows.add(new Installment(i,r.createdAt().atZone(ZoneOffset.UTC).toLocalDate().plusMonths(i),amount));}return rows;}
 @Transactional(readOnly=true) public List<LoanResponse> all(){return loans.findAll().stream().map(LoanApplication::response).toList();}
}
