package com.apexbank.payment.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="payment_transfers",uniqueConstraints=@UniqueConstraint(columnNames={"sender_id","idempotency_key"}))
public class PaymentTransfer {
 @Id private UUID id;
 @Column(name="sender_id",nullable=false) private UUID senderId;
 @Column(nullable=false) private UUID recipientId;
 @Column(name="idempotency_key",nullable=false,length=80) private String idempotencyKey;
 @Column(nullable=false,precision=19,scale=2) private BigDecimal amount;
 @Column(nullable=false) private Instant createdAt;
 protected PaymentTransfer(){}
 public PaymentTransfer(UUID sender,UUID recipient,BigDecimal amount,String key){id=UUID.randomUUID();senderId=sender;recipientId=recipient;this.amount=amount;idempotencyKey=key;createdAt=Instant.now();}
 public UUID getId(){return id;} public UUID getSenderId(){return senderId;} public UUID getRecipientId(){return recipientId;} public BigDecimal getAmount(){return amount;} public Instant getCreatedAt(){return createdAt;}
}
