package com.apexbank.notification;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.*;
import com.apexbank.notification.service.NotificationService;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @ActiveProfiles("test")
class NotificationServiceApplicationTests {
 @Autowired NotificationService service;
 @DynamicPropertySource static void jwt(DynamicPropertyRegistry registry){byte[] key=new byte[32];new SecureRandom().nextBytes(key);String v=Base64.getEncoder().encodeToString(key);registry.add("app.jwt.secret",()->v);}
 @Test void paymentDeduplication(){UUID event=UUID.randomUUID(),sender=UUID.randomUUID(),recipient=UUID.randomUUID();var e=new NotificationService.Event(event,UUID.randomUUID(),sender,recipient,null,null,new BigDecimal("2500"),"LKR",null);service.process("PAYMENT_COMPLETED",e);service.process("PAYMENT_COMPLETED",e);assertEquals(1,service.history(sender).size());assertEquals(1,service.history(recipient).size());assertTrue(service.history(sender).get(0).getMessage().contains("sent"));}
 @Test void loanEvent(){UUID user=UUID.randomUUID();var e=new NotificationService.Event(UUID.randomUUID(),null,null,null,UUID.randomUUID(),user,new BigDecimal("120000"),"LKR","APPROVED");service.process("LOAN_APPROVED",e);assertEquals(1,service.history(user).size());}
}
