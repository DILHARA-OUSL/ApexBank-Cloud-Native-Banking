package com.apexbank.loan;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import com.apexbank.loan.client.CustomerClient;
import com.apexbank.loan.service.LoanService;
import com.apexbank.loan.dto.LoanDtos.*;
import com.apexbank.loan.exception.LoanException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@SpringBootTest @ActiveProfiles("test")
class LoanServiceApplicationTests {
 @Autowired LoanService service;
 @MockitoBean CustomerClient client;
 @DynamicPropertySource static void jwtProperty(DynamicPropertyRegistry registry){byte[] key=new byte[32];new SecureRandom().nextBytes(key);String value=Base64.getEncoder().encodeToString(key);registry.add("app.jwt.secret",()->value);}
 @Test void contextLoads(){}
 @Test void decisionsAndOwnership(){UUID id=UUID.randomUUID();when(client.get(id,"test-token")).thenReturn(new CustomerProfile(id,"Demo",new BigDecimal("95000")));
  LoanResponse approved=service.apply(id,"test-token",new LoanRequest(new BigDecimal("120000.00"),12,"Demo"));assertEquals("APPROVED",approved.status());assertEquals(0,new BigDecimal("11200").compareTo(approved.monthlyInstallment()));assertEquals(12,service.schedule(id,approved.id()).size());assertThrows(LoanException.class,()->service.get(UUID.randomUUID(),approved.id()));
  LoanResponse rejected=service.apply(id,"test-token",new LoanRequest(new BigDecimal("1000000.00"),12,"Demo"));assertEquals("REJECTED",rejected.status());assertThrows(LoanException.class,()->service.schedule(id,rejected.id()));}
}
