package com.apexbank.auth.security;
import com.apexbank.auth.model.UserAccount;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    public static final String ISSUER = "apexbank-auth";
    public static final String AUDIENCE = "apexbank-api";
    public static final long EXPIRY_SECONDS = 900;
    private final JwtEncoder encoder;
    public JwtService(JwtEncoder encoder) { this.encoder = encoder; }
    public String issue(UserAccount user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer(ISSUER).subject(user.getId().toString()).audience(List.of(AUDIENCE))
            .issuedAt(now).expiresAt(now.plusSeconds(EXPIRY_SECONDS)).id(UUID.randomUUID().toString())
            .claim("role", user.getRole().name()).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}
