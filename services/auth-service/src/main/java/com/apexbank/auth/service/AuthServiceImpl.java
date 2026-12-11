package com.apexbank.auth.service;
import com.apexbank.auth.dto.AuthDtos.*;
import com.apexbank.auth.exception.AuthException;
import com.apexbank.auth.model.*;
import com.apexbank.auth.repository.UserAccountRepository;
import com.apexbank.auth.security.JwtService;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {
    private final UserAccountRepository users;
    private final PasswordEncoder passwords;
    private final JwtService tokens;
    public AuthServiceImpl(UserAccountRepository users, PasswordEncoder passwords, JwtService tokens) {
        this.users = users; this.passwords = passwords; this.tokens = tokens;
    }
    @Override @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72)
            throw new AuthException(HttpStatus.BAD_REQUEST, "Password exceeds BCrypt byte limit");
        if (users.existsByEmail(email)) throw new AuthException(HttpStatus.CONFLICT, "Email already registered");
        return view(users.saveAndFlush(new UserAccount(email, passwords.encode(request.password()), Role.CUSTOMER)));
    }
    @Override @Transactional(readOnly=true)
    public LoginResponse login(LoginRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) throw invalid();
        UserAccount user = users.findByEmail(normalize(request.email())).orElseThrow(AuthServiceImpl::invalid);
        if (!passwords.matches(request.password(), user.getPasswordHash())) throw invalid();
        return new LoginResponse(tokens.issue(user), "Bearer", JwtService.EXPIRY_SECONDS, view(user));
    }
    @Override @Transactional(readOnly=true)
    public UserResponse me(UUID id) {
        return view(users.findById(id).orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "Account not found")));
    }
    @Override @Transactional(readOnly=true)
    public List<UserResponse> listUsers() { return users.findAll().stream().map(AuthServiceImpl::view).toList(); }
    private static String normalize(String email) { return email.trim().toLowerCase(Locale.ROOT); }
    private static AuthException invalid() { return new AuthException(HttpStatus.UNAUTHORIZED, "Invalid credentials"); }
    private static UserResponse view(UserAccount user) { return new UserResponse(user.getId(), user.getEmail(), user.getRole().name()); }
}
