package com.apexbank.auth.service;
import com.apexbank.auth.dto.AuthDtos.*;
import java.util.List;
import java.util.UUID;
public interface AuthService {
    UserResponse register(RegisterRequest request);
    LoginResponse login(LoginRequest request);
    UserResponse me(UUID id);
    List<UserResponse> listUsers();
}
