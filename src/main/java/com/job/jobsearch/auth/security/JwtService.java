package com.job.jobsearch.auth.security;

import com.job.jobsearch.user.entity.UserEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
public class JwtService {
    private final JwtEncoder jwtEncoder;
    private final Duration lifeTime;

    public JwtService(JwtEncoder jwtEncoder, @Value("${app.jwt.access-token-minutes}") long minutes) {
        this.jwtEncoder = jwtEncoder;
        this.lifeTime = Duration.ofMinutes(minutes);
    }

    public String createAccessToken(UserEntity user){
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getId().toString())
                .claim("role", user.getRole().name())
                // public demo accounts: SecurityConfig refuses their writes when app.demo.read-only=true
                .claim("demo", user.isDemo())
                .issuedAt(now)
                .expiresAt(now.plus(lifeTime))
                .build();
        JwsHeader heder = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(heder,claims)).getTokenValue();
    }
}
