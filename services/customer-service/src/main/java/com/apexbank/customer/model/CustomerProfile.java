package com.apexbank.customer.model;
import jakarta.persistence.*;
import java.util.UUID;
import java.math.BigDecimal;
@Entity @Table(name="customer_profiles")
public class CustomerProfile {
 @Id private UUID userId;
 @Version private Long version;
 @Column(nullable=false,length=100) private String fullName;
 @Column(nullable=false,length=25) private String phone;
 @Column(nullable=false,length=250) private String address;
 @Column(nullable=false,precision=15,scale=2) private BigDecimal monthlyIncome;
 protected CustomerProfile() {}
 public CustomerProfile(UUID userId,String fullName,String phone,String address,BigDecimal monthlyIncome) {
  this.userId=userId; update(fullName,phone,address,monthlyIncome);
 }
 public void update(String fullName,String phone,String address,BigDecimal monthlyIncome) {
  this.fullName=fullName; this.phone=phone; this.address=address; this.monthlyIncome=monthlyIncome;
 }
 public UUID getUserId(){return userId;}
 public String getFullName(){return fullName;}
 public String getPhone(){return phone;}
 public String getAddress(){return address;}
 public BigDecimal getMonthlyIncome(){return monthlyIncome;}
}
