package com.apexbank.payment.model;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="outbox_events")
public class OutboxEvent {
 @Id private UUID id;
 @Column(nullable=false) private String eventType;
 @Column(nullable=false,length=2000) private String payload;
 @Column(nullable=false) private Instant createdAt;
 @Column(nullable=false) private String status;
 protected OutboxEvent(){}
 public OutboxEvent(PaymentTransfer t){id=UUID.randomUUID();eventType="PAYMENT_COMPLETED";createdAt=Instant.now();status="PENDING";payload="{\"eventId\":\""+id+"\",\"transferId\":\""+t.getId()+"\",\"senderId\":\""+t.getSenderId()+"\",\"recipientId\":\""+t.getRecipientId()+"\",\"amount\":"+t.getAmount().toPlainString()+",\"currency\":\"LKR\"}";}
}
