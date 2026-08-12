package dev.wangyunfei.pulseticket.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final JwtEncoder encoder;
    private final String demoPassword;

    public AuthController(JwtEncoder encoder, @Value("${app.demo-password}") String demoPassword) {
        this.encoder = encoder;
        this.demoPassword = demoPassword;
    }

    @PostMapping("/login")
    public TokenResponse login(@RequestBody LoginRequest request) {
        if (!demoPassword.equals(request.password()) || request.username() == null || request.username().isBlank()) {
            throw new IllegalArgumentException("invalid credentials");
        }
        Instant now = Instant.now();
        String scope = "admin".equals(request.username()) ? "admin user" : "user";
        var claims = JwtClaimsSet.builder().issuer("pulseticket").issuedAt(now).expiresAt(now.plusSeconds(3600))
                .subject(request.username()).claim("scope", scope).build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", 3600);
    }

    public record LoginRequest(String username, String password) {}
    public record TokenResponse(String accessToken, String tokenType, long expiresIn) {}
}
