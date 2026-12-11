package com.apexbank.auth.dto;
import jakarta.validation.constraints.*;
import java.util.UUID;

public final class AuthDtos {
    private AuthDtos() {}
    public record RegisterRequest(@NotBlank @Email @Size(max=254) String email,
                                  @NotBlank @Size(min=12,max=72) String password) {}
    public record LoginRequest(@NotBlank @Email @Size(max=254) String email,
                               @NotBlank @Size(max=72) String password) {}
    public record UserResponse(UUID id, String email, String role) {}
    public record LoginResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {}
}
