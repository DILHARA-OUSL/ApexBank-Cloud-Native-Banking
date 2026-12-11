package com.apexbank.payment.repository;
import com.apexbank.payment.model.BankAccount;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface AccountRepository extends JpaRepository<BankAccount,UUID>{
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select a from BankAccount a where a.userId=:id") Optional<BankAccount> lockById(@Param("id") UUID id);
}
