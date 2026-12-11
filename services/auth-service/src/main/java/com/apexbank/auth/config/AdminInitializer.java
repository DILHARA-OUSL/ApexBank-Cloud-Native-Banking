package com.apexbank.auth.config;
import com.apexbank.auth.model.Role;
import com.apexbank.auth.model.*;
import com.apexbank.auth.repository.UserAccountRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminInitializer {
    @Bean ApplicationRunner seedAdmin(UserAccountRepository users, PasswordEncoder encoder,
           @Value("${app.admin.email:}") String email, @Value("${app.admin.password:}") String password) {
        return args -> {
            if (email.isBlank() && password.isBlank()) return;
            if (email.isBlank() || password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72)
                throw new IllegalArgumentException("Invalid demo admin configuration");
            String normalized = email.trim().toLowerCase(Locale.ROOT);
            if (!users.existsByEmail(normalized)) users.saveAndFlush(new UserAccount(normalized, encoder.encode(password), Role.ADMIN));
        };
    }
}
