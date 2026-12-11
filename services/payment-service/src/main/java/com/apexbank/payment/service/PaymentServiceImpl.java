package com.apexbank.payment.service;
import com.apexbank.payment.dto.PaymentDtos.*;
import com.apexbank.payment.model.*;
import com.apexbank.payment.repository.*;
import com.apexbank.payment.exception.PaymentException;
import java.math.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class PaymentServiceImpl implements PaymentService {
 private final AccountRepository accounts; private final TransferRepository transfers; private final OutboxRepository outbox;
 public PaymentServiceImpl(AccountRepository a,TransferRepository t,OutboxRepository o){accounts=a;transfers=t;outbox=o;}
 private PaymentException error(HttpStatus s,String m){return new PaymentException(s,m);}
 private AccountResponse view(BankAccount a){return new AccountResponse(a.getUserId(),a.getBalance(),"LKR");}
 private TransferResponse view(PaymentTransfer t){return new TransferResponse(t.getId(),t.getSenderId(),t.getRecipientId(),t.getAmount(),"LKR","COMPLETED",t.getCreatedAt());}
 private BigDecimal money(BigDecimal a,boolean zeroAllowed){
  if(a==null || a.signum()<0 || (!zeroAllowed && a.signum()==0) || a.scale()>2 || a.compareTo(new BigDecimal("999999999999.99"))>0) throw error(HttpStatus.BAD_REQUEST,"Invalid amount");
  return a.setScale(2,RoundingMode.UNNECESSARY);
 }
 @Transactional public AccountResponse create(AccountRequest r){
  if(accounts.existsById(r.userId()))throw error(HttpStatus.CONFLICT,"Account already exists");
  return view(accounts.saveAndFlush(new BankAccount(r.userId(),money(r.initialBalance(),true))));
 }
 @Transactional(readOnly=true) public AccountResponse account(UUID id){return view(accounts.findById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Account not found")));}
 @Transactional public TransferResponse transfer(UUID sender,TransferRequest r,String key){
  UUID recipient=r.recipientId(); BigDecimal amount=money(r.amount(),false);
  if(sender.equals(recipient))throw error(HttpStatus.BAD_REQUEST,"Cannot transfer to own account");
  if(key==null || !key.matches("[A-Za-z0-9_-]{1,80}"))throw error(HttpStatus.BAD_REQUEST,"Invalid Idempotency-Key");
  // All transfers acquire account locks in a common order to avoid circular waits.
  UUID first=sender.compareTo(recipient)<0?sender:recipient,second=first.equals(sender)?recipient:sender;
  BankAccount a=accounts.lockById(first).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Account not found"));
  BankAccount b=accounts.lockById(second).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Account not found"));
  BankAccount debit=first.equals(sender)?a:b, credit=first.equals(sender)?b:a;
  var previous=transfers.findBySenderIdAndIdempotencyKey(sender,key);
  if(previous.isPresent()){
   PaymentTransfer t=previous.get();
   if(!t.getRecipientId().equals(recipient)||t.getAmount().compareTo(amount)!=0)throw error(HttpStatus.CONFLICT,"Idempotency key already used with different details");
   return view(t);
  }
  if(debit.getBalance().compareTo(amount)<0)throw error(HttpStatus.CONFLICT,"Insufficient funds");
  if(credit.getBalance().add(amount).compareTo(new BigDecimal("99999999999999999.99"))>0)throw error(HttpStatus.CONFLICT,"Balance limit exceeded");
  debit.debit(amount);credit.credit(amount);
  PaymentTransfer t=transfers.save(new PaymentTransfer(sender,recipient,amount,key));
  outbox.save(new OutboxEvent(t)); // commit with both balances and transfer record
  return view(t);
 }
 @Transactional(readOnly=true) public List<TransferResponse> history(UUID id){return transfers.findTop100BySenderIdOrRecipientIdOrderByCreatedAtDesc(id,id).stream().map(this::view).toList();}
 @Transactional(readOnly=true) public TransferResponse receipt(UUID user,UUID transferId){PaymentTransfer t=transfers.findById(transferId).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Transfer not found"));if(!user.equals(t.getSenderId())&&!user.equals(t.getRecipientId()))throw error(HttpStatus.NOT_FOUND,"Transfer not found");return view(t);}
}
