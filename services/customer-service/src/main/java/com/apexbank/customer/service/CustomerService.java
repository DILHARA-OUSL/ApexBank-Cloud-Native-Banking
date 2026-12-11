package com.apexbank.customer.service;
import com.apexbank.customer.dto.CustomerDtos.*;
import java.util.List;
import java.util.UUID;
public interface CustomerService {
 ProfileResponse create(UUID userId,ProfileRequest request);
 ProfileResponse get(UUID userId);
 ProfileResponse update(UUID userId,ProfileRequest request);
 List<ProfileResponse> list();
}
