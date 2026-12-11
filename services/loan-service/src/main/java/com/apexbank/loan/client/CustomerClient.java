package com.apexbank.loan.client;
import com.apexbank.loan.dto.LoanDtos.CustomerProfile;
import com.apexbank.loan.exception.LoanException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.HttpClientErrorException;
import java.util.UUID;
@Component
public class CustomerClient {
 private final RestClient rest;
 private final CircuitBreaker breaker;
 public CustomerClient(@LoadBalanced RestClient.Builder builder,CircuitBreaker customerCircuitBreaker){rest=builder.build();breaker=customerCircuitBreaker;}
 public CustomerProfile get(UUID id,String token){
  try {
   return breaker.executeSupplier(()->{
    try {
     CustomerProfile p=rest.get().uri("http://customer-service/api/customers/me").headers(h->h.setBearerAuth(token)).retrieve().body(CustomerProfile.class);
     if(p==null||!id.equals(p.userId())||p.monthlyIncome()==null)throw new IllegalStateException("Invalid profile response");
     return p;
    } catch(HttpClientErrorException.NotFound e){throw new LoanException(HttpStatus.UNPROCESSABLE_ENTITY,"Create customer profile before applying");}
    catch(HttpClientErrorException.Unauthorized e){throw new LoanException(HttpStatus.UNAUTHORIZED,"Customer authentication failed");}
    catch(HttpClientErrorException.Forbidden e){throw new LoanException(HttpStatus.FORBIDDEN,"Customer access denied");}
   });
  } catch(LoanException e){throw e;}
  catch(RuntimeException e){throw new LoanException(HttpStatus.SERVICE_UNAVAILABLE,"Customer service unavailable; no loan decision was made. Retry later.");}
 }
 public String state(){return breaker.getState().name();}
}
