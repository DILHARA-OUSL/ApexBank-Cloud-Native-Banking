package com.apexbank.customer.service;
import com.apexbank.customer.dto.CustomerDtos.*;
import com.apexbank.customer.model.CustomerProfile;
import com.apexbank.customer.repository.CustomerRepository;
import com.apexbank.customer.exception.CustomerException;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class CustomerServiceImpl implements CustomerService {
 private final CustomerRepository repo;
 public CustomerServiceImpl(CustomerRepository repo){this.repo=repo;}
 @Override @Transactional public ProfileResponse create(UUID id,ProfileRequest r){
  if(repo.existsById(id))throw new CustomerException(HttpStatus.CONFLICT,"Profile already exists");
  return view(repo.saveAndFlush(new CustomerProfile(id,r.fullName(),r.phone(),r.address(),r.monthlyIncome())));
 }
 @Override @Transactional(readOnly=true) public ProfileResponse get(UUID id){return view(find(id));}
 @Override @Transactional public ProfileResponse update(UUID id,ProfileRequest r){
  CustomerProfile p=find(id); p.update(r.fullName(),r.phone(),r.address(),r.monthlyIncome()); return view(repo.saveAndFlush(p));
 }
 @Override @Transactional(readOnly=true) public List<ProfileResponse> list(){return repo.findAll().stream().map(CustomerServiceImpl::view).toList();}
 private CustomerProfile find(UUID id){return repo.findById(id).orElseThrow(()->new CustomerException(HttpStatus.NOT_FOUND,"Profile not found"));}
 private static ProfileResponse view(CustomerProfile p){return new ProfileResponse(p.getUserId(),p.getFullName(),p.getPhone(),p.getAddress(),p.getMonthlyIncome());}
}
