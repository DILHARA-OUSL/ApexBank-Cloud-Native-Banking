package com.apexbank.loan.service;
import com.apexbank.loan.dto.LoanDtos.*;
import java.util.*;
public interface LoanService {
 LoanResponse apply(UUID id,String token,LoanRequest request);
 List<LoanResponse> history(UUID id);
 LoanResponse get(UUID id,UUID loanId);
 List<Installment> schedule(UUID id,UUID loanId);
 List<LoanResponse> all();
}
