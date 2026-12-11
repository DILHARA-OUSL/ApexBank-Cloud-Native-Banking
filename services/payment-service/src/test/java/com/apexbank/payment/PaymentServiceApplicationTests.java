package com.apexbank.payment;
import com.apexbank.payment.dto.PaymentDtos.*;
import com.apexbank.payment.service.PaymentService;
import com.apexbank.payment.exception.PaymentException;
import com.apexbank.payment.repository.OutboxRepository;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @ActiveProfiles("test")
class PaymentServiceApplicationTests {
 @Autowired PaymentService service; @Autowired OutboxRepository outbox;
 @DynamicPropertySource static void jwtProperty(DynamicPropertyRegistry r){byte[] k=new byte[32];new SecureRandom().nextBytes(k);String v=Base64.getEncoder().encodeToString(k);r.add("app.jwt.secret",()->v);}
 @Test void contextLoads(){}
 @Test void transferAndReplay(){UUID a=UUID.randomUUID(),b=UUID.randomUUID();service.create(new AccountRequest(a,new BigDecimal("1000.00")));service.create(new AccountRequest(b,new BigDecimal("100.00")));long before=outbox.count();var request=new TransferRequest(b,new BigDecimal("250.00"));var t=service.transfer(a,request,"key-1");assertEquals(t.id(),service.transfer(a,request,"key-1").id());assertEquals(new BigDecimal("750.00"),service.account(a).balance());assertEquals(new BigDecimal("350.00"),service.account(b).balance());assertEquals(before+1,outbox.count());assertThrows(PaymentException.class,()->service.transfer(a,new TransferRequest(b,new BigDecimal("251.00")),"key-1"));assertThrows(PaymentException.class,()->service.transfer(a,new TransferRequest(b,new BigDecimal("9999.00")),"key-2"));assertEquals(new BigDecimal("750.00"),service.account(a).balance());assertEquals(new BigDecimal("350.00"),service.account(b).balance());assertEquals(before+1,outbox.count());assertEquals(1,service.history(a).size());assertThrows(PaymentException.class,()->service.receipt(UUID.randomUUID(),t.id()));}
}
