package com.apexbank.loan.model;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import com.apexbank.loan.dto.LoanDtos.LoanResponse;
@Entity @Table(name="outbox_events")
public class OutboxEvent {
 @Id private UUID id;
 @Column(nullable=false) private String eventType;
 @Column(nullable=false,length=2000) private String payload;
 @Column(nullable=false) private Instant createdAt;
 @Column(nullable=false) private String status;
 protected OutboxEvent(){}
 public OutboxEvent(LoanResponse r){id=UUID.randomUUID();eventType="LOAN_"+r.status();createdAt=Instant.now();status="PENDING";payload="{\"eventId\":\""+id+"\",\"loanId\":\""+r.id()+"\",\"userId\":\""+r.userId()+"\",\"amount\":"+r.amount().toPlainString()+",\"status\":\""+r.status()+"\",\"currency\":\"LKR\"}";}
}
