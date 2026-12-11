package com.apexbank.payment.service;
import com.apexbank.payment.dto.PaymentDtos.*;
import java.util.*;
public interface PaymentService {
 AccountResponse create(AccountRequest r); AccountResponse account(UUID id);
 TransferResponse transfer(UUID sender,TransferRequest r,String key);
 List<TransferResponse> history(UUID id); TransferResponse receipt(UUID user,UUID transferId);
}
