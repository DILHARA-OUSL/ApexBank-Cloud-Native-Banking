package com.apexbank.customer;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import com.apexbank.customer.service.CustomerService;
import com.apexbank.customer.dto.CustomerDtos.*;
import com.apexbank.customer.exception.CustomerException;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @ActiveProfiles("test")
class CustomerServiceApplicationTests {
 @Autowired CustomerService service;
 @DynamicPropertySource static void jwtProperty(DynamicPropertyRegistry registry){
  byte[] key=new byte[32];new SecureRandom().nextBytes(key);String value=Base64.getEncoder().encodeToString(key);registry.add("app.jwt.secret",()->value);
 }
 @Test void contextLoads(){}
 @Test void profileLifecycle(){
  UUID id=UUID.randomUUID();ProfileRequest r=new ProfileRequest("Demo Customer","0770000000","Demo address",new BigDecimal("85000.00"));
  assertEquals(id,service.create(id,r).userId());assertEquals("Demo Customer",service.get(id).fullName());
  assertThrows(CustomerException.class,()->service.create(id,r));
  assertEquals("Updated Customer",service.update(id,new ProfileRequest("Updated Customer",r.phone(),r.address(),r.monthlyIncome())).fullName());
  assertThrows(CustomerException.class,()->service.get(UUID.randomUUID()));
 }
}
