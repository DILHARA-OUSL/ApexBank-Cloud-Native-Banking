package com.apexbank.payment.repository;
import com.apexbank.payment.model.PaymentTransfer;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TransferRepository extends JpaRepository<PaymentTransfer,UUID>{
 Optional<PaymentTransfer> findBySenderIdAndIdempotencyKey(UUID senderId,String idempotencyKey);
 List<PaymentTransfer> findTop100BySenderIdOrRecipientIdOrderByCreatedAtDesc(UUID senderId,UUID recipientId);
}
