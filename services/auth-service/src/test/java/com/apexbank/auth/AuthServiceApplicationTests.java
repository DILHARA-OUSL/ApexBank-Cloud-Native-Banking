package com.apexbank.auth;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import com.apexbank.auth.service.AuthService;
import com.apexbank.auth.dto.AuthDtos.*;
import com.apexbank.auth.exception.AuthException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class AuthServiceApplicationTests {
    @Autowired AuthService auth;
    @Autowired JwtDecoder decoder;
    @DynamicPropertySource static void jwtProperty(DynamicPropertyRegistry registry) {
        byte[] bytes = new byte[32]; new SecureRandom().nextBytes(bytes);
        String key = Base64.getEncoder().encodeToString(bytes);
        registry.add("app.jwt.secret", () -> key);
    }
    @Test void contextLoads() {}
    @Test void registrationAndLogin() {
        String email = UUID.randomUUID() + "@example.test";
        String password = UUID.randomUUID().toString();
        UserResponse user = auth.register(new RegisterRequest(email, password));
        assertEquals("CUSTOMER", user.role());
        LoginResponse login = auth.login(new LoginRequest(email, password));
        assertEquals(user.id().toString(), decoder.decode(login.accessToken()).getSubject());
        assertThrows(AuthException.class, () -> auth.login(new LoginRequest(email, UUID.randomUUID().toString())));
        assertThrows(AuthException.class, () -> auth.register(new RegisterRequest(email, password)));
    }
}
