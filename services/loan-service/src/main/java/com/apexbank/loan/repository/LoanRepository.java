package com.apexbank.loan.repository;
import com.apexbank.loan.model.LoanApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface LoanRepository extends JpaRepository<LoanApplication,UUID> {
 List<LoanApplication> findByUserIdOrderByCreatedAtDesc(UUID userId);
}
