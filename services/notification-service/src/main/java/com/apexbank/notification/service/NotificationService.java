package com.apexbank.notification.service;
import java.math.BigDecimal;
import java.util.*;
import com.apexbank.notification.model.Notification;
import com.apexbank.notification.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class NotificationService {
 private final NotificationRepository repo;
 public NotificationService(NotificationRepository repo){this.repo=repo;}
 public record Event(UUID eventId,UUID transferId,UUID senderId,UUID recipientId,UUID loanId,UUID userId,BigDecimal amount,String currency,String status){}
 @Transactional public void process(String type,Event e){
  Objects.requireNonNull(e.eventId());Objects.requireNonNull(e.amount());
  if(e.amount().signum()<=0||!"LKR".equals(e.currency()))throw new IllegalArgumentException("Invalid event amount/currency");
  switch(type){
   case "PAYMENT_COMPLETED" -> {Objects.requireNonNull(e.transferId());Objects.requireNonNull(e.senderId());Objects.requireNonNull(e.recipientId());if(e.senderId().equals(e.recipientId()))throw new IllegalArgumentException("Invalid parties"); save(e.eventId(),e.senderId(),type,"Payment sent: LKR "+e.amount());save(e.eventId(),e.recipientId(),type,"Payment received: LKR "+e.amount());}
   case "LOAN_APPROVED", "LOAN_REJECTED" -> {Objects.requireNonNull(e.loanId());Objects.requireNonNull(e.userId());if(!type.equals("LOAN_"+e.status()))throw new IllegalArgumentException("Invalid loan status");save(e.eventId(),e.userId(),type,"Loan application "+e.status().toLowerCase(Locale.ROOT)+": LKR "+e.amount());}
   default -> throw new IllegalArgumentException("Unknown event type");
  }
 }
 private void save(UUID event,UUID user,String type,String text){if(!repo.existsByEventIdAndUserId(event,user))repo.save(new Notification(event,user,type,text));}
 @Transactional(readOnly=true) public List<Notification> history(UUID user){return repo.findTop100ByUserIdOrderByCreatedAtDesc(user);}
 @Transactional(readOnly=true) public List<Notification> all(){return repo.findTop100ByOrderByCreatedAtDesc();}
}
